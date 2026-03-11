package com.stocktrading.service;

import com.stocktrading.config.SimulationConfig;
import com.stocktrading.model.TradeRequest;
import com.stocktrading.model.TradeResult;
import com.stocktrading.processor.TradeProcessor;
import com.stocktrading.repository.StockRepository;
import com.stocktrading.repository.TradeRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * RESPONSIBILITIES:
 *   1. Generate trade requests.
 *   2. Pre-validate requests (filter invalid symbols before thread pool sees them).
 *   3. Manage ExecutorService — create, submit, shutdown, await.
 *   4. Collect Future<TradeResult> results after all tasks finish.
 *   5. Persist results to TradeRepository.
 **/
public class TradeService {

    private final StockRepository stockRepository;
    private final TradeRepository tradeRepository;

    public TradeService(StockRepository stockRepository, TradeRepository tradeRepository) {
        this.stockRepository = stockRepository;
        this.tradeRepository = tradeRepository;
    }

    /**
     * Generates all trade requests.
     * Uses a fixed Random seed for reproducible simulation runs.
     */
    public List<TradeRequest> generateRequests() {
        String[] users   = {"Alice", "Bob", "Charlie", "Diana",
                "Eve", "Frank", "Grace", "Hank"};
        String[] symbols = {"AAPL", "TCS", "RELIANCE", "INFY", "MSFT",
                "INVALID_XYZ"}; // intentional invalid symbol

        Random rng     = new Random(SimulationConfig.RANDOM_SEED);
        int    counter = 0;

        // Pre-size to avoid internal array resizing during add()
        List<TradeRequest> requests = new ArrayList<>(SimulationConfig.TOTAL_TRADE_REQUESTS);

        // OPTIMIZATION: StringBuilder for request ID avoids creating a temporary
        // format String object on every iteration.
        // String.format("REQ-%03d", n) allocates: format string + result string = 2 objects
        // StringBuilder reuses the same buffer: 0 extra allocations per iteration
        StringBuilder idBuilder = new StringBuilder("REQ-000");

        for (int i = 0; i < SimulationConfig.TOTAL_TRADE_REQUESTS; i++) {
            String                 user   = users[rng.nextInt(users.length)];
            String                 symbol = symbols[rng.nextInt(symbols.length)];
            int                    qty    = SimulationConfig.MIN_TRADE_QTY
                    + rng.nextInt(SimulationConfig.TRADE_QTY_RANGE);
            TradeRequest.TradeType type   = rng.nextDouble() < SimulationConfig.BUY_PROBABILITY
                    ? TradeRequest.TradeType.BUY
                    : TradeRequest.TradeType.SELL;

            // Reuse buffer: overwrite just the numeric suffix in-place
            int id = ++counter;
            idBuilder.replace(4, 7, String.format("%03d", id));

            requests.add(new TradeRequest(idBuilder.toString(), user, symbol, type, qty));
        }

        return requests;
    }

    /**
     * Core method: pre-validates, submits to thread pool, collects results.
     *
     * Returns elapsed nanoseconds (measured via System.nanoTime()) so the caller
     * (SimulationRunner) can report execution time without this method printing it.
     * Keeping measurement and reporting separate = easier to test.
     */
    public long processAll(List<TradeRequest> requests)
            throws InterruptedException, ExecutionException {

        // OPTIMIZATION: Single-pass partition using Collectors.partitioningBy
        // BEFORE: Two separate stream passes — one to find valid, one to find invalid.
        //         Each pass iterates the entire list = 2 × N iterations.
        // AFTER:  One stream pass splits into two groups simultaneously = N iterations.
        // partitioningBy always returns a Map with exactly two keys: true and false.
        Map<Boolean, List<TradeRequest>> partitioned = requests.stream()
                .collect(Collectors.partitioningBy(
                        r -> stockRepository.symbolExists(r.getStockSymbol())
                ));

        List<TradeRequest> valid   = partitioned.get(true);
        List<TradeRequest> invalid = partitioned.get(false);

        if (!invalid.isEmpty()) {
            System.out.println("Rejected before submission (unknown symbols):");
            invalid.forEach(r -> System.out.printf(
                    "   REJECTED: %s — '%s' not in catalog%n",
                    r.getRequestId(), r.getStockSymbol()));
            System.out.println();
        }

        System.out.printf("%d valid requests ready | %d rejected%n",
                valid.size(), invalid.size());

        // THREAD COUNT DECISION:
        // Never create more threads than tasks — a thread with nothing to do
        // just wastes ~1MB of stack memory and adds scheduler overhead.
        // min() ensures: if 4 tasks and 8 threads configured → use 4 threads.
        // If 40 tasks and 4 threads configured → use 4 threads (queue handles the rest).
        int actualThreads = Math.max(1, Math.min(SimulationConfig.THREAD_POOL_SIZE, valid.size()));

        System.out.printf("Thread pool: %d threads " +
                        "(configured=%d, tasks=%d, cores=%d)%n%n",
                actualThreads,
                SimulationConfig.THREAD_POOL_SIZE,
                valid.size(),
                Runtime.getRuntime().availableProcessors());

        // ── THREAD POOL SETUP ─────────────────────────────────────────────
        ExecutorService executor = Executors.newFixedThreadPool(actualThreads);

        // ── TIMING START ──────────────────────────────────────────────────
        long startNano = System.nanoTime();

        // ── TASK SUBMISSION ───────────────────────────────────────────────
        // submit(Callable) returns Future<TradeResult> immediately — non-blocking.
        // The Future is a "promise" — the result isn't here yet, but will be.
        // We store all futures in a plain ArrayList (main thread only at this point).
        List<Future<TradeResult>> futures = new ArrayList<>();

        System.out.println("Submitting tasks to thread pool...\n");

        for (TradeRequest request : valid) {
            Future<TradeResult> future = executor.submit(
                    new TradeProcessor(request, stockRepository));
            futures.add(future);
        }

        // ── GRACEFUL SHUTDOWN ─────────────────────────────────────────────
        // shutdown()          → stop accepting new tasks; queued tasks still run
        // awaitTermination()  → block MAIN THREAD until all tasks finish or timeout
        // Without awaitTermination(), main would proceed to analytics while
        // threads are still trading → incomplete/wrong report.
        executor.shutdown();

        boolean allDone = executor.awaitTermination(
                SimulationConfig.EXECUTOR_TIMEOUT_SECONDS, TimeUnit.SECONDS);

        if (!allDone) {
            System.err.println("Timeout reached. Forcing remaining tasks to stop.");
            executor.shutdownNow();
        }

        long elapsedNs = System.nanoTime() - startNano;

        // ── COLLECT RESULTS ───────────────────────────────────────────────
        // awaitTermination() has returned → every Future is guaranteed resolved.
        // future.get() is instant here — task already finished.
        // If a task threw an uncaught exception, get() re-throws as ExecutionException
        // giving full visibility into task-level failures.
        for (Future<TradeResult> future : futures) {
            tradeRepository.save(future.get());
        }

        return elapsedNs;
    }
}
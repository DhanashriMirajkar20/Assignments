package com.stocktrading.processor;

import com.stocktrading.config.SimulationConfig;
import com.stocktrading.model.Stock;
import com.stocktrading.model.TradeRequest;
import com.stocktrading.model.TradeResult;
import com.stocktrading.repository.StockRepository;

import java.util.concurrent.Callable;

/**
 * PROCESSOR: The unit of concurrent work submitted to the ExecutorService.
 **/
public class TradeProcessor implements Callable<TradeResult> {

    private final TradeRequest    request;
    private final StockRepository stockRepository;

    public TradeProcessor(TradeRequest request, StockRepository stockRepository) {
        this.request         = request;
        this.stockRepository = stockRepository;
    }

    @Override
    public TradeResult call() {

        // Simulate network/DB latency — forces thread interleaving so concurrency
        // collisions are visible. Remove in production.
        try {
            long latency = (long) (Math.random() * SimulationConfig.MAX_TASK_LATENCY_MS);
            Thread.sleep(latency);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // restore interrupt flag
            return new TradeResult(request, false, "Task interrupted before execution");
        }

        // Repository lookup — ConcurrentHashMap.get() is thread-safe
        // Note: invalid symbols are filtered OUT before submission by TradeService,
        // so this Optional should always be present. The orElse is a safety net.
        Stock stock = stockRepository
                .findBySymbol(request.getStockSymbol())
                .orElse(null);

        if (stock == null) {
            // Should not reach here in normal flow (pre-validated by TradeService)
            return new TradeResult(request, false,
                    "Stock not found: " + request.getStockSymbol());
        }

        boolean success;
        String  message;

        if (request.getTradeType() == TradeRequest.TradeType.BUY) {
            // stock.buy() acquires per-stock ReentrantLock internally.
            // Only ONE thread can be inside buy() for THIS stock at a time.
            // TCS lock and AAPL lock are completely independent — max parallelism.
            success = stock.buy(request.getQuantity());
            message = success
                    ? String.format("Bought %d shares of %s",
                    request.getQuantity(), request.getStockSymbol())
                    : String.format("Insufficient stock — needed %d, available %d",
                    request.getQuantity(), stock.getAvailableQuantity());
        } else {
            success = stock.sell(request.getQuantity());
            message = String.format("Sold %d shares of %s",
                    request.getQuantity(), request.getStockSymbol());
        }

        System.out.printf("  [%-22s] %s → %s%n",
                Thread.currentThread().getName(),
                request,
                success ? "SUCCESS" : "FAILED");

        return new TradeResult(request, success, message);
    }
}
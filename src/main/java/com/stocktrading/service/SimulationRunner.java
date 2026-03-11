package com.stocktrading.service;

import com.stocktrading.model.TradeRequest;
import com.stocktrading.repository.StockRepository;
import com.stocktrading.repository.TradeRepository;

import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * RESPONSIBILITY:
 *   - Wire the services together in the correct order.
 *   - Define the four phases of the simulation.
 *   - Pass outputs of one phase as inputs to the next.
 */
public class SimulationRunner {

    public void run() throws InterruptedException, ExecutionException {

        // ── Build repositories (data layer) ───────────────────────────────
        StockRepository stockRepository = new StockRepository();
        TradeRepository tradeRepository = new TradeRepository();

        // ── Build services (logic layer) ──────────────────────────────────
        StockService     stockService     = new StockService(stockRepository);
        TradeService     tradeService     = new TradeService(stockRepository, tradeRepository);
        AnalyticsService analyticsService = new AnalyticsService(tradeRepository, stockRepository);

        // ── PHASE 1: Initialize stock catalog ─────────────────────────────
        stockService.initializeStocks();

        // ── PHASE 2: Generate trade requests ──────────────────────────────
        List<TradeRequest> requests = tradeService.generateRequests();
        System.out.printf("Generated %d trade requests%n%n", requests.size());

        // ── PHASE 3: Execute trades concurrently ──────────────────────────
        // processAll() returns elapsed nanoseconds — measured inside the method
        // using System.nanoTime() around the executor lifecycle.
        long elapsedNs = tradeService.processAll(requests);

        System.out.printf("%nAll trades processed.%n");
        System.out.printf("Execution time: %d ms (%,d ns)%n",
                java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(elapsedNs),
                elapsedNs);

        // ── PHASE 4: Generate analytics report ────────────────────────────
        // Runs single-threaded. All data is stable — no synchronization needed.
        analyticsService.printReport(elapsedNs);
    }
}
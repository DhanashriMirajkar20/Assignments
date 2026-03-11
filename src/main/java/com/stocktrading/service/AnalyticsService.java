package com.stocktrading.service;

import com.stocktrading.model.Stock;
import com.stocktrading.model.TradeRequest;
import com.stocktrading.model.TradeResult;
import com.stocktrading.repository.StockRepository;
import com.stocktrading.repository.TradeRepository;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * SERVICE: Computes and prints all analytical reports.

 * RESPONSIBILITY:
 *   - Read completed trade results from TradeRepository.
 *   - Compute summaries using Java Streams.
 *   - Print the final report.
 */
public class AnalyticsService {

    private final TradeRepository tradeRepository;
    private final StockRepository stockRepository;

    public AnalyticsService(TradeRepository tradeRepository,
                            StockRepository stockRepository) {
        this.tradeRepository = tradeRepository;
        this.stockRepository = stockRepository;
    }

    // ── Individual Metrics ─────────────────────────────────────────────────

    public long getTotalSuccessful(List<TradeResult> results) {
        return results.stream()
                .filter(TradeResult::isSuccess)
                .count();
    }

    public long getTotalFailed(List<TradeResult> results) {
        return results.stream()
                .filter(r -> !r.isSuccess())
                .count();
    }

    /**
     * Total quantity of shares BOUGHT (successful BUY trades only) per stock.
     * Collectors.groupingBy groups by symbol; summingInt aggregates quantity.
     * SQL equivalent: SELECT symbol, SUM(qty) FROM trades WHERE type=BUY AND success=true GROUP BY symbol
     */
    public Map<String, Integer> getQuantityBoughtPerStock(List<TradeResult> results) {
        return results.stream()
                .filter(TradeResult::isSuccess)
                .filter(r -> r.getRequest().getTradeType() == TradeRequest.TradeType.BUY)
                .collect(Collectors.groupingBy(
                        r -> r.getRequest().getStockSymbol(),
                        Collectors.summingInt(r -> r.getRequest().getQuantity())
                ));
    }

    /**
     * Same as above but sorted by volume descending.
     * LinkedHashMap preserves the sort order on iteration.
     */
    public Map<String, Integer> getMostTradedStocks(List<TradeResult> results) {
        return getQuantityBoughtPerStock(results)
                .entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));
    }

    /**
     * Total trade attempts (success + failure) per user.
     * SQL equivalent: SELECT user_id, COUNT(*) FROM trades GROUP BY user_id
     */
    public Map<String, Long> getTradesPerUser(List<TradeResult> results) {
        return results.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getRequest().getUserId(),
                        Collectors.counting()
                ));
    }

    /**
     * Success rate string per user: "7/10 (70.0%)"
     */
    public Map<String, String> getSuccessRatePerUser(List<TradeResult> results) {
        Map<String, Long> total = getTradesPerUser(results);

        Map<String, Long> successful = results.stream()
                .filter(TradeResult::isSuccess)
                .collect(Collectors.groupingBy(
                        r -> r.getRequest().getUserId(),
                        Collectors.counting()
                ));

        return total.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> {
                            long succ = successful.getOrDefault(e.getKey(), 0L);
                            double rate = (double) succ / e.getValue() * 100;
                            return String.format("%d/%d (%.1f%%)", succ, e.getValue(), rate);
                        }
                ));
    }

    /**
     * How many tasks each thread handled — confirms pool work distribution.
     */
    public Map<String, Long> getTradesPerThread(List<TradeResult> results) {
        return results.stream()
                .collect(Collectors.groupingBy(
                        TradeResult::getProcessingThread,
                        Collectors.counting()
                ));
    }

    // ── Full Report ────────────────────────────────────────────────────────

    /**
     * Prints the complete post-simulation report.
     * elapsedNs is passed in from TradeService (measured at the execution layer).
     */
    public void printReport(long elapsedNs) {
        // Drain repository once into a stable list for all stream operations
        List<TradeResult> results = tradeRepository.findAll();

        // getActiveStocks() = only stocks that were actually traded (lazy-initialized).
        // Untraded symbols have no Stock object → correctly absent from inventory.
        Collection<Stock> activeStocks = stockRepository.getActiveStocks();

        System.out.println("\n" + "═".repeat(68));
        System.out.println("               STOCK TRADING SIMULATION — FINAL REPORT");
        System.out.println("═".repeat(68));

        // ── Summary ──────────────────────────────────────────────────────
        System.out.printf("%n  SUMMARY%n");
        System.out.printf("    Total Requests Processed  : %d%n",   results.size());
        System.out.printf("    Successful Trades      : %d%n",   getTotalSuccessful(results));
        System.out.printf("    Failed Trades          : %d%n",   getTotalFailed(results));
        System.out.printf("    Execution Time         : %d ms  (%,d ns)%n",
                TimeUnit.NANOSECONDS.toMillis(elapsedNs), elapsedNs);

        // ── Quantity bought per stock ─────────────────────────────────────
        System.out.printf("%n  QUANTITY BOUGHT PER STOCK%n");
        getQuantityBoughtPerStock(results).forEach((sym, qty) ->
                System.out.printf("    %-10s → %,d shares%n", sym, qty));

        // ── Most traded (ranked) ──────────────────────────────────────────
        System.out.printf("%n  MOST TRADED STOCKS (by buy volume)%n");
        int[] rank = {1};
        getMostTradedStocks(results).forEach((sym, qty) ->
                System.out.printf("    %d. %-10s → %,d shares%n", rank[0]++, sym, qty));

        // ── Trades per user ───────────────────────────────────────────────
        System.out.printf("%n  TRADES PER USER%n");
        getTradesPerUser(results).entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> System.out.printf("    %-12s → %d trades%n",
                        e.getKey(), e.getValue()));

        // ── Success rate per user ─────────────────────────────────────────
        System.out.printf("%n  SUCCESS RATE PER USER%n");
        getSuccessRatePerUser(results).forEach((user, rate) ->
                System.out.printf("    %-12s → %s%n", user, rate));

        // ── Thread load distribution ──────────────────────────────────────
        System.out.printf("%n  THREAD POOL DISTRIBUTION%n");
        getTradesPerThread(results).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> System.out.printf("    %-28s → %d tasks%n",
                        e.getKey(), e.getValue()));

        // ── Final stock inventory ─────────────────────────────────────────
        System.out.printf("%n  FINAL STOCK INVENTORY (traded symbols only)%n");
        activeStocks.forEach(s -> System.out.printf(
                "    %-10s %-22s → %,d shares remaining%n",
                s.getSymbol(), "(" + s.getName() + ")", s.getAvailableQuantity()));

        System.out.println("\n" + "═".repeat(68));
    }
}
package com.stocktrading.repository;

import com.stocktrading.model.Stock;
import com.stocktrading.model.StockDefinition;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * REPOSITORY: Owns and manages the in-memory stock data store.
 * LAZY INITIALIZATION PATTERN:
 *
 *   Two maps with distinct purposes:
 *
 *   definitions  — loaded at startup for ALL registered stocks.
 *                  Holds StockDefinition objects (just data, no lock).
 *                  Never changes after initialization.
 *                  Tells us: "this symbol is valid."
 *
 *   activeStocks — starts EMPTY.
 *                  A full Stock object (with ReentrantLock) is created
 *                  the FIRST TIME that symbol is requested via findBySymbol().
 *                  Every subsequent call returns the same object.
 *                  Tells us: "this symbol has been traded."
 **/
public class StockRepository {

    // All registered symbols → cheap definition objects (no lock, no mutable state)
    // Written only during single-threaded initialization, then read-only forever.
    private final Map<String, StockDefinition> definitions = new ConcurrentHashMap<>();

    // Symbols that have been traded → full Stock objects with ReentrantLock
    // Starts empty. Populated lazily on first access via computeIfAbsent().
    private final Map<String, Stock> activeStocks = new ConcurrentHashMap<>();

    // ── Write (called during initialization, single-threaded) ────────────

    /**
     * Register a stock definition.
     * Cheap: stores only strings and numbers. No Stock object created.
     */
    public void registerDefinition(StockDefinition definition) {
        definitions.put(definition.getSymbol(), definition);
    }

    // ── Read (called by multiple threads concurrently during simulation) ──

    /**
     * Returns the live Stock object for the given symbol, creating it lazily
     * on first access.
     *
     * Thread-safe guarantee: computeIfAbsent() ensures exactly one Stock object
     * is ever created per symbol, even under concurrent first-access.
     *
     * Returns Optional.empty() if the symbol was never registered at all.
     */
    public Optional<Stock> findBySymbol(String symbol) {
        StockDefinition def = definitions.get(symbol);
        if (def == null) {
            return Optional.empty(); // completely unknown symbol
        }

        // computeIfAbsent: if key absent → run lambda once → store and return result
        //                  if key present → return existing value immediately
        //                  if two threads race on first access → only ONE lambda runs
        Stock stock = activeStocks.computeIfAbsent(
                symbol,
                key -> new Stock(               // lambda runs ONLY when key is absent
                        def.getSymbol(),
                        def.getName(),
                        def.getPrice(),
                        def.getInitialQuantity()
                )
        );

        return Optional.of(stock);
    }

    /**
     * Checks if a symbol is registered (in definitions).
     * Used by TradeService to pre-validate requests before submission.
     * Does NOT create a Stock object — just a map key lookup.
     */
    public boolean symbolExists(String symbol) {
        return definitions.containsKey(symbol);
    }

    /**
     * All registered definitions — used by StockService to display the catalog.
     * Returns definitions (not Stock objects) since Stock objects may not exist yet.
     */
    public Collection<StockDefinition> getAllDefinitions() {
        return definitions.values();
    }

    /**
     * Only stocks that were actually accessed (traded).
     * Used by AnalyticsService for the final inventory report.
     * Untraded stocks correctly do not appear here.
     */
    public Collection<Stock> getActiveStocks() {
        return activeStocks.values();
    }
}
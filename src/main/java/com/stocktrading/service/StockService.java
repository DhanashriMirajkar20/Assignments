package com.stocktrading.service;

import com.stocktrading.model.StockDefinition;
import com.stocktrading.repository.StockRepository;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * SERVICE: Business logic related to stock management.

 * CHANGE: Now registers StockDefinition objects instead of Stock objects.
 */
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    /**
     * Registers all stock definitions into the repository.
     * No Stock objects are created here — only lightweight StockDefinition entries.
     * Could register 5 or 500 symbols; the memory cost per entry is near-identical.
     */
    public void initializeStocks() {
        List<StockDefinition> catalog = Arrays.asList(
                new StockDefinition("AAPL",     "Apple Inc.",           178.50,  500),
                new StockDefinition("TCS",      "Tata Consultancy",    3500.00,  300),
                new StockDefinition("RELIANCE", "Reliance Industries", 2800.00,  400),
                new StockDefinition("INFY",     "Infosys Ltd.",        1500.00,  350),
                new StockDefinition("MSFT",     "Microsoft Corp.",      340.00,  250)
        );

        catalog.forEach(stockRepository::registerDefinition);

        System.out.println("Registered " + catalog.size()
                + " stock definitions (no Stock objects created yet):");
        catalog.forEach(d -> System.out.printf("   %s%n", d));
        System.out.println();
    }

    /**
     * All registered definitions — for displaying the full catalog.
     * Note: returns StockDefinition (not Stock) because Stock objects
     * may not exist yet for untraded symbols.
     */
    public Collection<StockDefinition> getAllDefinitions() {
        return stockRepository.getAllDefinitions();
    }

    /** Check if a symbol is registered — used by TradeService for pre-validation. */
    public boolean isValidSymbol(String symbol) {
        return stockRepository.symbolExists(symbol);
    }
}
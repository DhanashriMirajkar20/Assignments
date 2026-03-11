package com.stocktrading.model;

/**
 * MODEL: Lightweight catalog entry for a stock.
 * PURPOSE:
 *   Holds the raw definition of a stock — symbol, name, price, initial quantity.
 *   No ReentrantLock. No mutable state. Just data.
 **/
public class StockDefinition {

    private final String symbol;
    private final String name;
    private final double price;
    private final int    initialQuantity;

    public StockDefinition(String symbol, String name,
                           double price, int initialQuantity) {
        this.symbol          = symbol;
        this.name            = name;
        this.price           = price;
        this.initialQuantity = initialQuantity;
    }

    public String getSymbol()          { return symbol;          }
    public String getName()            { return name;            }
    public double getPrice()           { return price;           }
    public int    getInitialQuantity() { return initialQuantity; }

    @Override
    public String toString() {
        return String.format("StockDefinition{%s | %-20s | Price=%8.2f | InitialQty=%d}",
                symbol, name, price, initialQuantity);
    }
}
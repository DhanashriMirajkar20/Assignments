package com.stocktrading.model;

import java.util.concurrent.locks.ReentrantLock;

public class Stock {

    private final String symbol;
    private final String name;
    private final double price;
    private int availableQuantity;

    // One lock per Stock instance
    // AAPL lock and TCS lock are completely independent —
    // threads on different stocks never block each other.
    private final ReentrantLock lock = new ReentrantLock(false);

    public Stock(String symbol, String name, double price, int availableQuantity) {
        this.symbol            = symbol;
        this.name              = name;
        this.price             = price;
        this.availableQuantity = availableQuantity;
    }

    /**
     * Atomically checks quantity and deducts if sufficient.
     * Lock + try/finally guarantees unlock even on RuntimeException.
     */
    public boolean buy(int quantity) {
        lock.lock();
        try {
            if (availableQuantity >= quantity) {
                availableQuantity -= quantity;
                return true;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Atomically adds quantity back (sells always succeed).
     */
    public boolean sell(int quantity) {
        lock.lock();
        try {
            availableQuantity += quantity;
            return true;
        } finally {
            lock.unlock();
        }
    }

    // ── Getters ───────────────────────────────────────────────────────────

    public String getSymbol() { return symbol; }
    public String getName()   { return name; }
    public double getPrice()  { return price; }

    // Quantity read inside lock: guarantees caller sees consistent value
    // (not a partially-written state from a concurrent buy/sell)
    public int getAvailableQuantity() {
        lock.lock();
        try {
            return availableQuantity;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public String toString() {
        return String.format("Stock{%s | %-20s | Price=%8.2f | Qty=%d}",
                symbol, name, price, availableQuantity);
    }
}

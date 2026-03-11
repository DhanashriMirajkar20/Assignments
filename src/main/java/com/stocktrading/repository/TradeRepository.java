package com.stocktrading.repository;

import com.stocktrading.model.TradeResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.Queue;

/**
 * REPOSITORY: Owns and manages the in-memory trade result store.

 * RESPONSIBILITY: Accept concurrent writes during simulation; provide a stable
 *                 list for analytics after simulation ends. Nothing else.
 **/
public class TradeRepository {

    private final Queue<TradeResult> store = new ConcurrentLinkedQueue<>();

    /** Thread-safe O(1) write — called by multiple pool threads concurrently. */
    public void save(TradeResult result) {
        store.add(result);
    }

    /**
     * Returns a stable snapshot as a List for stream analytics.
     * Called ONCE after awaitTermination() — single-threaded, no sync needed.
     * Returns a new ArrayList so AnalyticsService can sort/filter freely.
     */
    public List<TradeResult> findAll() {
        return new ArrayList<>(store);
    }

    /** Total count — used for progress display. */
    public int count() {
        return store.size();
    }
}
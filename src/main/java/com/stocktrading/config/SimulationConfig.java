package com.stocktrading.config;

/**
    Central configuration for the simulation.
 **/
public final class SimulationConfig {

    private SimulationConfig() {} // Utility class — not instantiable

    // ── Thread Pool ────────────────────────────────────────────────────────
    //
    // CHOOSING THE RIGHT THREAD COUNT:
    //
    // The correct formula for I/O-bound tasks is:
    //   optimal = availableProcessors × (1 + waitTime / cpuTime)

    public static final int THREAD_POOL_SIZE =
            Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
    //  Math.max(1, ...) → guarantees at least 1 thread on single-core machines

    // Maximum time (seconds) to wait for all tasks to complete before force-shutdown
    public static final long EXECUTOR_TIMEOUT_SECONDS = 30;

    // ── Trade Generation ───────────────────────────────────────────────────
    public static final int TOTAL_TRADE_REQUESTS = 40;

    // Probability that a generated request is a BUY (vs SELL)
    public static final double BUY_PROBABILITY = 0.70;

    // Share quantity range per trade: MIN to (MIN + RANGE - 1)
    public static final int MIN_TRADE_QTY  = 10;
    public static final int TRADE_QTY_RANGE = 91; // 10–100 shares

    // Fixed seed = reproducible run every time (set to -1 to use random seed)
    public static final long RANDOM_SEED = 42L;

    // ── Simulated Latency ──────────────────────────────────────────────────
    // Simulates real-world network/DB latency to force thread interleaving.
    // Higher value = more concurrency collisions visible in output.
    public static final int MAX_TASK_LATENCY_MS = 50;
}
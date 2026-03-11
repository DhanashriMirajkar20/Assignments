package com.stocktrading.model;

/**
 * MODEL: Immutable record of a completed trade attempt.
 *
 * Created by TradeProcessor after processing a TradeRequest.
 * Stores both successes and failures — gives a complete audit trail.
 *
 * WHY store the thread name?
 * - Useful for debugging: confirms the executor distributed work across threads.
 * - AnalyticsService uses it to report "trades per thread" load distribution.
 */
public class TradeResult {

    private final TradeRequest request;
    private final boolean      success;
    private final String       message;
    private final long         processedAt;    // epoch ms
    private final String       processingThread;

    public TradeResult(TradeRequest request, boolean success, String message) {
        this.request          = request;
        this.success          = success;
        this.message          = message;
        this.processedAt      = System.currentTimeMillis();
        this.processingThread = Thread.currentThread().getName();
    }

    public TradeRequest getRequest()          { return request;          }
    public boolean      isSuccess()           { return success;          }
    public String       getMessage()          { return message;          }
    public long         getProcessedAt()      { return processedAt;      }
    public String       getProcessingThread() { return processingThread; }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | Thread: %s",
                request,
                success ? "✓ SUCCESS" : "✗ FAILED ",
                message,
                processingThread);
    }
}
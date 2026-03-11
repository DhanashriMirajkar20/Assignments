package com.stocktrading.model;

public class TradeRequest {

    public enum TradeType { BUY, SELL }

    private final String    requestId;
    private final String    userId;
    private final String    stockSymbol;
    private final TradeType tradeType;
    private final int       quantity;
    private final long      timestamp; // epoch ms — when the request was created

    public TradeRequest(String requestId, String userId, String stockSymbol,
                        TradeType tradeType, int quantity) {
        this.requestId   = requestId;
        this.userId      = userId;
        this.stockSymbol = stockSymbol;
        this.tradeType   = tradeType;
        this.quantity    = quantity;
        this.timestamp   = System.currentTimeMillis();
    }

    public String    getRequestId()   { return requestId;   }
    public String    getUserId()      { return userId;      }
    public String    getStockSymbol() { return stockSymbol; }
    public TradeType getTradeType()   { return tradeType;   }
    public int       getQuantity()    { return quantity;    }
    public long      getTimestamp()   { return timestamp;   }

    @Override
    public String toString() {
        return String.format("[%s] User=%-8s %s %3d × %s",
                requestId, userId, tradeType, quantity, stockSymbol);
    }
}
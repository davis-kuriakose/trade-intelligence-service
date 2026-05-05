package com.tradeintelligence.application;

public class TradeAnalysisException extends RuntimeException {
    public TradeAnalysisException(String message) { super(message); }
    public TradeAnalysisException(String message, Throwable cause) { super(message, cause); }
}

package com.tradeintelligence.domain.model;

import java.io.Serializable;

// Serializable required: LangGraph4j clones AgentState map via Java object serialization
public record TradeRequest(
        String symbol,
        TradeDirection direction,
        int quantity,
        double price
) implements Serializable {}

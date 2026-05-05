package com.tradeintelligence.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.io.Serializable;

// Serializable required: LangGraph4j clones AgentState map via Java object serialization
@Schema(description = "Incoming trade analysis request")
public record TradeRequest(
        @NotBlank @Schema(description = "Ticker symbol, e.g. AAPL") String symbol,
        @NotNull  @Schema(description = "Trade direction: BUY or SELL") TradeDirection direction,
        @Positive @Schema(description = "Number of shares/units, must be > 0") int quantity,
        @Positive @Schema(description = "Requested execution price, must be > 0") double price
) implements Serializable {}

package com.tradeintelligence.domain.port;

import com.tradeintelligence.domain.model.TradeRequest;

import java.util.Optional;

public interface PriceOptimizationPort {
    Optional<Double> optimize(TradeRequest request, String marketSummary);
}

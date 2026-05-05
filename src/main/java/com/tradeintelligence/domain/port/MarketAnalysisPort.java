package com.tradeintelligence.domain.port;

import com.tradeintelligence.domain.model.TradeRequest;

import java.util.Optional;

public interface MarketAnalysisPort {
    Optional<String> analyze(TradeRequest request);
}

package com.tradeintelligence.domain.port;

import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeRequest;

import java.util.Optional;

public interface RiskAssessmentPort {
    Optional<RiskLevel> assess(TradeRequest request, String marketSummary);
}

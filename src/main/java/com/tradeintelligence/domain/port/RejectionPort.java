package com.tradeintelligence.domain.port;

import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeRequest;

import java.util.Optional;

public interface RejectionPort {
    Optional<String> generateReason(TradeRequest request, RiskLevel riskLevel, String marketSummary);
}

package com.tradeintelligence.domain.model;

public record TradeDecision(
        boolean approved,
        RiskLevel riskLevel,
        String marketSummary,
        double suggestedPrice,
        String rejectionReason
) {}

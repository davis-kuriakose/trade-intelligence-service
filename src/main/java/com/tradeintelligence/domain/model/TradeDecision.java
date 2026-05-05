package com.tradeintelligence.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Result of the AI trade analysis pipeline")
public record TradeDecision(
        @Schema(description = "Whether the trade was approved") boolean approved,
        @Schema(description = "Assessed risk level") RiskLevel riskLevel,
        @Schema(description = "Brief market summary produced by the pipeline") String marketSummary,
        @Schema(description = "AI-optimised execution price (0 when rejected)") double suggestedPrice,
        @Schema(description = "Reason for rejection; null when approved") String rejectionReason
) {}

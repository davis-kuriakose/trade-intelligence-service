package com.tradeintelligence.domain.model;

public record TradeState(
        TradeRequest request,
        String marketSummary,
        RiskLevel riskLevel,
        double suggestedPrice,
        String rejectionReason,
        boolean approved
) {
    public static TradeState initial(TradeRequest request) {
        return new TradeState(request, null, null, 0.0, null, false);
    }

    public TradeState withMarketSummary(String summary) {
        return new TradeState(request, summary, riskLevel, suggestedPrice, rejectionReason, approved);
    }

    public TradeState withRiskLevel(RiskLevel level) {
        return new TradeState(request, marketSummary, level, suggestedPrice, rejectionReason, approved);
    }

    public TradeState withSuggestedPrice(double price) {
        return new TradeState(request, marketSummary, riskLevel, price, rejectionReason, approved);
    }

    public TradeState withRejectionReason(String reason) {
        return new TradeState(request, marketSummary, riskLevel, suggestedPrice, reason, approved);
    }

    public TradeState withApproved(boolean isApproved) {
        return new TradeState(request, marketSummary, riskLevel, suggestedPrice, rejectionReason, isApproved);
    }
}

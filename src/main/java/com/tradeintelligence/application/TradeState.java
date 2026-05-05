package com.tradeintelligence.application;

import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeRequest;
import org.bsc.langgraph4j.state.AgentState;

import java.util.Map;

public class TradeState extends AgentState {

    public TradeState(Map<String, Object> initData) {
        super(initData);
    }

    public static Map<String, Object> of(TradeRequest request) {
        return new java.util.HashMap<>(Map.of("request", request));
    }

    public TradeRequest request() {
        return this.<TradeRequest>value("request").orElseThrow();
    }

    public String marketSummary() {
        return this.<String>value("marketSummary").orElse(null);
    }

    public RiskLevel riskLevel() {
        return this.<RiskLevel>value("riskLevel").orElse(null);
    }

    public double suggestedPrice() {
        return this.<Double>value("suggestedPrice").orElse(0.0);
    }

    public String rejectionReason() {
        return this.<String>value("rejectionReason").orElse(null);
    }

    public boolean approved() {
        return this.<Boolean>value("approved").orElse(false);
    }

    public TradeDecision toDecision() {
        return new TradeDecision(approved(), riskLevel(), marketSummary(), suggestedPrice(), rejectionReason());
    }
}

package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.port.RiskAssessmentPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RiskAssessorNode implements NodeAction<TradeState> {

    private final RiskAssessmentPort riskPort;

    public RiskAssessorNode(RiskAssessmentPort riskPort) {
        this.riskPort = riskPort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            RiskLevel risk = riskPort.assess(state.request(), state.marketSummary())
                    .orElse(RiskLevel.HIGH);
            return Map.of("riskLevel", risk);
        } catch (Exception e) {
            return Map.of("riskLevel", RiskLevel.HIGH);
        }
    }
}

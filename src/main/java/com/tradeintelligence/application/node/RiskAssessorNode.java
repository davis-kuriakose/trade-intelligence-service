package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.port.RiskAssessmentPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RiskAssessorNode implements NodeAction<TradeState> {

    private static final Logger log = LoggerFactory.getLogger(RiskAssessorNode.class);

    private final RiskAssessmentPort riskPort;

    public RiskAssessorNode(RiskAssessmentPort riskPort) {
        this.riskPort = riskPort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            log.debug("Calling port for symbol={}", state.request().symbol());
            var result = riskPort.assess(state.request(), state.marketSummary());
            if (result.isEmpty()) {
                log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            }
            RiskLevel risk = result.orElse(RiskLevel.HIGH);
            return Map.of("riskLevel", risk);
        } catch (Exception e) {
            log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            return Map.of("riskLevel", RiskLevel.HIGH);
        }
    }
}

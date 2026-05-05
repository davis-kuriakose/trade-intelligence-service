package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.port.RejectionPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RejectionNode implements NodeAction<TradeState> {

    private final RejectionPort rejectionPort;

    public RejectionNode(RejectionPort rejectionPort) {
        this.rejectionPort = rejectionPort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            String reason = rejectionPort.generateReason(
                    state.request(), state.riskLevel(), state.marketSummary())
                    .orElse("Trade rejected due to high risk assessment");
            return Map.of("rejectionReason", reason, "approved", false);
        } catch (Exception e) {
            return Map.of("rejectionReason", "Trade rejected due to high risk assessment", "approved", false);
        }
    }
}

package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.port.RejectionPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RejectionNode implements NodeAction<TradeState> {

    private static final Logger log = LoggerFactory.getLogger(RejectionNode.class);

    private final RejectionPort rejectionPort;

    public RejectionNode(RejectionPort rejectionPort) {
        this.rejectionPort = rejectionPort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            log.debug("Calling port for symbol={}", state.request().symbol());
            var result = rejectionPort.generateReason(
                    state.request(), state.riskLevel(), state.marketSummary());
            if (result.isEmpty()) {
                log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            }
            String reason = result.orElse("Trade rejected due to high risk assessment");
            return Map.of("rejectionReason", reason, "approved", false);
        } catch (Exception e) {
            log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            return Map.of("rejectionReason", "Trade rejected due to high risk assessment", "approved", false);
        }
    }
}

package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.port.PriceOptimizationPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PriceOptimizerNode implements NodeAction<TradeState> {

    private static final Logger log = LoggerFactory.getLogger(PriceOptimizerNode.class);

    private final PriceOptimizationPort pricePort;

    public PriceOptimizerNode(PriceOptimizationPort pricePort) {
        this.pricePort = pricePort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            log.debug("Calling port for symbol={}", state.request().symbol());
            var result = pricePort.optimize(state.request(), state.marketSummary());
            if (result.isEmpty()) {
                log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            }
            double price = result.orElse(state.request().price());
            return Map.of("suggestedPrice", price, "approved", true);
        } catch (Exception e) {
            log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            return Map.of("suggestedPrice", state.request().price(), "approved", true);
        }
    }
}

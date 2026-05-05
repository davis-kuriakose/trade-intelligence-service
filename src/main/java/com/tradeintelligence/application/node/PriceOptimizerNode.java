package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.port.PriceOptimizationPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PriceOptimizerNode implements NodeAction<TradeState> {

    private final PriceOptimizationPort pricePort;

    public PriceOptimizerNode(PriceOptimizationPort pricePort) {
        this.pricePort = pricePort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            double price = pricePort.optimize(state.request(), state.marketSummary())
                    .orElse(state.request().price());
            return Map.of("suggestedPrice", price, "approved", true);
        } catch (Exception e) {
            return Map.of("suggestedPrice", state.request().price(), "approved", true);
        }
    }
}

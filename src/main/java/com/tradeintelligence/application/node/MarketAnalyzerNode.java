package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.port.MarketAnalysisPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class MarketAnalyzerNode implements NodeAction<TradeState> {

    private final MarketAnalysisPort marketPort;

    public MarketAnalyzerNode(MarketAnalysisPort marketPort) {
        this.marketPort = marketPort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            String summary = marketPort.analyze(state.request())
                    .orElse("Market analysis unavailable");
            return Map.of("marketSummary", summary);
        } catch (Exception e) {
            return Map.of("marketSummary", "Market analysis unavailable");
        }
    }
}

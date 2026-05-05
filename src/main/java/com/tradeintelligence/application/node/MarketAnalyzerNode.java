package com.tradeintelligence.application.node;

import com.tradeintelligence.application.TradeState;
import com.tradeintelligence.domain.port.MarketAnalysisPort;
import org.bsc.langgraph4j.action.NodeAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class MarketAnalyzerNode implements NodeAction<TradeState> {

    private static final Logger log = LoggerFactory.getLogger(MarketAnalyzerNode.class);

    private final MarketAnalysisPort marketPort;

    public MarketAnalyzerNode(MarketAnalysisPort marketPort) {
        this.marketPort = marketPort;
    }

    @Override
    public Map<String, Object> apply(TradeState state) throws Exception {
        try {
            log.debug("Calling port for symbol={}", state.request().symbol());
            var result = marketPort.analyze(state.request());
            if (result.isEmpty()) {
                log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            }
            String summary = result.orElse("Market analysis unavailable");
            return Map.of("marketSummary", summary);
        } catch (Exception e) {
            log.warn("Port returned empty for symbol={}, applying fail-safe", state.request().symbol());
            return Map.of("marketSummary", "Market analysis unavailable");
        }
    }
}

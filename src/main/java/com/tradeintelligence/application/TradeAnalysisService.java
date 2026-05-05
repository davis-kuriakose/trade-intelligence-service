package com.tradeintelligence.application;

import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeRequest;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.RunnableConfig;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TradeAnalysisService {

    private final CompiledGraph<TradeState> tradeGraph;

    public TradeAnalysisService(CompiledGraph<TradeState> tradeGraph) {
        this.tradeGraph = tradeGraph;
    }

    @SuppressWarnings("unchecked")
    public TradeDecision analyze(TradeRequest request) {
        try {
            Optional<?> result = tradeGraph.invoke(
                    TradeState.of(request),
                    RunnableConfig.builder().build()
            );
            TradeState finalState = (TradeState) result.orElseThrow(() ->
                    new IllegalStateException("Pipeline returned no result for: " + request.symbol()));
            return finalState.toDecision();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Trade analysis pipeline failed: " + e.getMessage(), e);
        }
    }
}

package com.tradeintelligence.application;

import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeRequest;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.RunnableConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TradeAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(TradeAnalysisService.class);

    private final CompiledGraph<TradeState> tradeGraph;

    public TradeAnalysisService(CompiledGraph<TradeState> tradeGraph) {
        this.tradeGraph = tradeGraph;
    }

    @SuppressWarnings("unchecked")
    public TradeDecision analyze(TradeRequest request) {
        log.info("Starting trade analysis: symbol={}, direction={}", request.symbol(), request.direction());
        try {
            Optional<?> result = tradeGraph.invoke(
                    TradeState.of(request),
                    RunnableConfig.builder().build()
            );
            if (result.isEmpty()) {
                log.warn("Pipeline returned empty result for symbol={}", request.symbol());
                throw new TradeAnalysisException("Pipeline returned no result for: " + request.symbol());
            }
            TradeState finalState = (TradeState) result.get();
            log.info("Analysis complete: symbol={}, approved={}, riskLevel={}",
                    request.symbol(), finalState.approved(), finalState.riskLevel());
            return finalState.toDecision();
        } catch (TradeAnalysisException e) {
            throw e;
        } catch (Exception e) {
            throw new TradeAnalysisException("Trade analysis pipeline failed: " + e.getMessage(), e);
        }
    }
}

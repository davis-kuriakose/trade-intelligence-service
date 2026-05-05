package com.tradeintelligence.application;

import com.tradeintelligence.application.node.MarketAnalyzerNode;
import com.tradeintelligence.application.node.PriceOptimizerNode;
import com.tradeintelligence.application.node.RejectionNode;
import com.tradeintelligence.application.node.RiskAssessorNode;
import com.tradeintelligence.domain.model.RiskLevel;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.action.AsyncEdgeAction;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;

@Configuration
public class TradeGraphConfig {

    @Bean
    public CompiledGraph<TradeState> tradeGraph(
            MarketAnalyzerNode market,
            RiskAssessorNode risk,
            PriceOptimizerNode price,
            RejectionNode rejection) {

        try {
            return new StateGraph<>(TradeState::new)
                    .addNode("marketAnalyzer", AsyncNodeAction.node_async(market))
                    .addNode("riskAssessor",   AsyncNodeAction.node_async(risk))
                    .addNode("priceOptimizer", AsyncNodeAction.node_async(price))
                    .addNode("rejection",      AsyncNodeAction.node_async(rejection))
                    .addEdge(START, "marketAnalyzer")
                    .addEdge("marketAnalyzer", "riskAssessor")
                    .addConditionalEdges(
                            "riskAssessor",
                            AsyncEdgeAction.edge_async(state ->
                                    state.riskLevel() == RiskLevel.HIGH ? "high" : "low"),
                            Map.of("high", "rejection", "low", "priceOptimizer")
                    )
                    .addEdge("priceOptimizer", END)
                    .addEdge("rejection", END)
                    .compile();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compile trade graph", e);
        }
    }
}

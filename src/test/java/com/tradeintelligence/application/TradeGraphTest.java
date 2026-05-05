package com.tradeintelligence.application;

import com.tradeintelligence.application.node.MarketAnalyzerNode;
import com.tradeintelligence.application.node.PriceOptimizerNode;
import com.tradeintelligence.application.node.RejectionNode;
import com.tradeintelligence.application.node.RiskAssessorNode;
import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeDirection;
import com.tradeintelligence.domain.model.TradeRequest;
import com.tradeintelligence.domain.port.MarketAnalysisPort;
import com.tradeintelligence.domain.port.PriceOptimizationPort;
import com.tradeintelligence.domain.port.RejectionPort;
import com.tradeintelligence.domain.port.RiskAssessmentPort;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.action.AsyncEdgeAction;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.junit.jupiter.api.Assertions.*;

class TradeGraphTest {

    private static final TradeRequest SAMPLE_REQUEST =
            new TradeRequest("AAPL", TradeDirection.BUY, 100, 145.0);

    private CompiledGraph<TradeState> buildGraph(
            MarketAnalysisPort marketPort,
            RiskAssessmentPort riskPort,
            PriceOptimizationPort pricePort,
            RejectionPort rejectionPort) throws Exception {

        return new StateGraph<>(TradeState::new)
                .addNode("marketAnalyzer", AsyncNodeAction.node_async(new MarketAnalyzerNode(marketPort)))
                .addNode("riskAssessor",   AsyncNodeAction.node_async(new RiskAssessorNode(riskPort)))
                .addNode("priceOptimizer", AsyncNodeAction.node_async(new PriceOptimizerNode(pricePort)))
                .addNode("rejection",      AsyncNodeAction.node_async(new RejectionNode(rejectionPort)))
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
    }

    @SuppressWarnings("unchecked")
    private TradeState execute(CompiledGraph<TradeState> graph, TradeRequest request) throws Exception {
        Optional<?> result = graph.invoke(TradeState.of(request), RunnableConfig.builder().build());
        return (TradeState) result.orElseThrow();
    }

    @Test
    void should_approveTradeWithOptimisedPrice_when_riskIsLow() throws Exception {
        var graph = buildGraph(
                req -> Optional.of("Stable market conditions for AAPL"),
                (req, summary) -> Optional.of(RiskLevel.LOW),
                (req, summary) -> Optional.of(148.50),
                (req, risk, summary) -> Optional.of("should not be called")
        );

        TradeState state = execute(graph, SAMPLE_REQUEST);

        assertTrue(state.approved());
        assertEquals(RiskLevel.LOW, state.riskLevel());
        assertEquals(148.50, state.suggestedPrice());
        assertNotNull(state.marketSummary());
        assertNull(state.rejectionReason());
    }

    @Test
    void should_approveTrade_when_riskIsMedium() throws Exception {
        var graph = buildGraph(
                req -> Optional.of("Mixed signals detected"),
                (req, summary) -> Optional.of(RiskLevel.MEDIUM),
                (req, summary) -> Optional.of(144.0),
                (req, risk, summary) -> Optional.of("should not be called")
        );

        TradeRequest request = new TradeRequest("GOOGL", TradeDirection.SELL, 50, 145.0);
        TradeState state = execute(graph, request);

        assertTrue(state.approved());
        assertEquals(RiskLevel.MEDIUM, state.riskLevel());
        assertEquals(144.0, state.suggestedPrice());
    }

    @Test
    void should_rejectTradeWithReason_when_riskIsHigh() throws Exception {
        var graph = buildGraph(
                req -> Optional.of("High volatility environment"),
                (req, summary) -> Optional.of(RiskLevel.HIGH),
                (req, summary) -> Optional.of(999.0),
                (req, risk, summary) -> Optional.of("Excessive volatility — trade rejected")
        );

        TradeRequest request = new TradeRequest("TSLA", TradeDirection.BUY, 1000, 300.0);
        TradeState state = execute(graph, request);

        assertFalse(state.approved());
        assertEquals(RiskLevel.HIGH, state.riskLevel());
        assertEquals("Excessive volatility — trade rejected", state.rejectionReason());
        assertEquals(0.0, state.suggestedPrice());
    }

    @Test
    void should_rejectTrade_when_allPortsReturnEmpty() throws Exception {
        var graph = buildGraph(
                req -> Optional.empty(),
                (req, summary) -> Optional.empty(),
                (req, summary) -> Optional.empty(),
                (req, risk, summary) -> Optional.empty()
        );

        TradeState state = execute(graph, SAMPLE_REQUEST);

        assertFalse(state.approved());
        assertEquals(RiskLevel.HIGH, state.riskLevel());
        assertEquals("Trade rejected due to high risk assessment", state.rejectionReason());
    }
}

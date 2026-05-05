package com.tradeintelligence.application;

import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeDirection;
import com.tradeintelligence.domain.model.TradeRequest;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.RunnableConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TradeAnalysisServiceTest {

    @Mock
    CompiledGraph<TradeState> tradeGraph;

    @InjectMocks
    TradeAnalysisService tradeAnalysisService;

    private static final TradeRequest SAMPLE_REQUEST =
            new TradeRequest("AAPL", TradeDirection.BUY, 100, 145.0);

    @Test
    void should_returnDecision_when_graphReturnsValidState() throws Exception {
        TradeState stubbedState = new TradeState(Map.of(
                "request", SAMPLE_REQUEST,
                "approved", true,
                "riskLevel", RiskLevel.LOW,
                "suggestedPrice", 148.5
        ));
        when(tradeGraph.invoke(any(), any())).thenReturn(Optional.of(stubbedState));

        TradeDecision decision = tradeAnalysisService.analyze(SAMPLE_REQUEST);

        assertTrue(decision.approved());
        assertEquals(RiskLevel.LOW, decision.riskLevel());
        assertEquals(148.5, decision.suggestedPrice());
    }

    @Test
    void should_throwTradeAnalysisException_when_graphReturnsEmpty() throws Exception {
        when(tradeGraph.invoke(any(), any())).thenReturn(Optional.empty());

        TradeAnalysisException ex = assertThrows(TradeAnalysisException.class,
                () -> tradeAnalysisService.analyze(SAMPLE_REQUEST));

        assertTrue(ex.getMessage().contains(SAMPLE_REQUEST.symbol()));
    }

    @Test
    void should_throwTradeAnalysisException_when_graphThrows() throws Exception {
        RuntimeException cause = new RuntimeException("connection refused");
        when(tradeGraph.invoke(any(), any())).thenThrow(cause);

        TradeAnalysisException ex = assertThrows(TradeAnalysisException.class,
                () -> tradeAnalysisService.analyze(SAMPLE_REQUEST));

        assertSame(cause, ex.getCause());
    }
}

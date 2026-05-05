package com.tradeintelligence.application;

import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeDirection;
import com.tradeintelligence.domain.model.TradeRequest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TradeStateTest {

    private static final TradeRequest SAMPLE_REQUEST =
            new TradeRequest("AAPL", TradeDirection.BUY, 100, 145.0);

    @Test
    void should_returnRequest_when_initialised() {
        TradeState state = new TradeState(TradeState.of(SAMPLE_REQUEST));

        assertEquals(SAMPLE_REQUEST, state.request());
    }

    @Test
    void should_defaultToFalse_when_approvedNotSet() {
        TradeState state = new TradeState(TradeState.of(SAMPLE_REQUEST));

        assertFalse(state.approved());
    }

    @Test
    void should_defaultToNull_when_riskLevelNotSet() {
        TradeState state = new TradeState(TradeState.of(SAMPLE_REQUEST));

        assertNull(state.riskLevel());
    }

    @Test
    void should_buildCorrectDecision_when_toDecisionCalled() {
        TradeState state = new TradeState(Map.of(
                "request", SAMPLE_REQUEST,
                "approved", true,
                "riskLevel", RiskLevel.LOW,
                "marketSummary", "Stable conditions",
                "suggestedPrice", 148.5,
                "rejectionReason", "none"
        ));

        TradeDecision decision = state.toDecision();

        assertTrue(decision.approved());
        assertEquals(RiskLevel.LOW, decision.riskLevel());
        assertEquals("Stable conditions", decision.marketSummary());
        assertEquals(148.5, decision.suggestedPrice());
        assertEquals("none", decision.rejectionReason());
    }

    @Test
    void should_returnMutableMap_when_ofCalled() {
        Map<String, Object> map = TradeState.of(SAMPLE_REQUEST);

        assertDoesNotThrow(() -> map.put("test", "value"));
    }
}

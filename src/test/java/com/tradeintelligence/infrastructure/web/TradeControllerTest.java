package com.tradeintelligence.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradeintelligence.application.TradeAnalysisService;
import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeDirection;
import com.tradeintelligence.domain.model.TradeRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TradeController.class)
class TradeControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    TradeAnalysisService tradeAnalysisService;

    @Test
    void postAnalyze_approvedTrade_returns200WithDecision() throws Exception {
        TradeDecision approved = new TradeDecision(true, RiskLevel.LOW, "Stable market", 148.5, null);
        when(tradeAnalysisService.analyze(any())).thenReturn(approved);

        TradeRequest request = new TradeRequest("AAPL", TradeDirection.BUY, 100, 145.0);

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(true))
                .andExpect(jsonPath("$.riskLevel").value("LOW"))
                .andExpect(jsonPath("$.suggestedPrice").value(148.5))
                .andExpect(jsonPath("$.marketSummary").value("Stable market"));
    }

    @Test
    void postAnalyze_rejectedTrade_returns200WithRejectionReason() throws Exception {
        TradeDecision rejected = new TradeDecision(false, RiskLevel.HIGH, "Volatile market", 0.0,
                "Excessive volatility detected");
        when(tradeAnalysisService.analyze(any())).thenReturn(rejected);

        TradeRequest request = new TradeRequest("TSLA", TradeDirection.BUY, 1000, 300.0);

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(false))
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.rejectionReason").value("Excessive volatility detected"));
    }

    @Test
    void postAnalyze_invalidDirection_returns400() throws Exception {
        String badJson = """
                {"symbol":"AAPL","direction":"INVALID","quantity":100,"price":145.0}
                """;

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    void postAnalyze_serviceThrows_returns500() throws Exception {
        when(tradeAnalysisService.analyze(any()))
                .thenThrow(new RuntimeException("Pipeline failure"));

        TradeRequest request = new TradeRequest("AAPL", TradeDirection.BUY, 100, 145.0);

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }
}

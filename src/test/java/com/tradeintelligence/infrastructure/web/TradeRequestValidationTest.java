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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TradeController.class)
class TradeRequestValidationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockitoBean
    TradeAnalysisService tradeAnalysisService;

    @Test
    void should_return400_when_symbolIsBlank() throws Exception {
        String body = """
                {"symbol":"","direction":"BUY","quantity":100,"price":145.0}
                """;

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        org.hamcrest.Matchers.containsStringIgnoringCase("symbol")));
    }

    @Test
    @SuppressWarnings("null")
    void should_return400_when_quantityIsNegative() throws Exception {
        String body = """
                {"symbol":"AAPL","direction":"BUY","quantity":-1,"price":145.0}
                """;

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    @SuppressWarnings("null")
    void should_return400_when_priceIsZero() throws Exception {
        String body = """
                {"symbol":"AAPL","direction":"BUY","quantity":100,"price":0}
                """;

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    @SuppressWarnings("null")
    void should_return400_when_directionIsNull() throws Exception {
        String body = """
                {"symbol":"AAPL","direction":null,"quantity":100,"price":145.0}
                """;

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    @SuppressWarnings("null")
    void should_return400_when_invalidDirectionEnum() throws Exception {
        String body = """
                {"symbol":"AAPL","direction":"SIDEWAYS","quantity":100,"price":145.0}
                """;

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    @SuppressWarnings("null")
    void should_return200_when_allFieldsValid() throws Exception {
        TradeDecision decision = new TradeDecision(true, RiskLevel.LOW, "Stable market", 148.5, null);
        when(tradeAnalysisService.analyze(any())).thenReturn(decision);

        TradeRequest request = new TradeRequest("AAPL", TradeDirection.BUY, 100, 145.0);

        mockMvc.perform(post("/trades/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(true));
    }
}

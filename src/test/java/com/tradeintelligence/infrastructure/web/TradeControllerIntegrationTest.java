package com.tradeintelligence.infrastructure.web;

import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeDirection;
import com.tradeintelligence.domain.model.TradeRequest;
import com.tradeintelligence.infrastructure.web.dto.ErrorResponse;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("default")
@TestPropertySource(properties = {
        "spring.ai.anthropic.api-key=sk-ant-test-not-used-in-default-profile",
        "spring.ai.ollama.base-url=${OLLAMA_BASE_URL:http://localhost:11434}"
})
@Tag("integration")
class TradeControllerIntegrationTest {

    @Autowired
    TestRestTemplate restTemplate;

    @Test
    void postAnalyze_withValidRequest_returnsDecision() {
        TradeRequest request = new TradeRequest("AAPL", TradeDirection.BUY, 100, 145.0);

        ResponseEntity<TradeDecision> response = restTemplate.postForEntity(
                "/trades/analyze", request, TradeDecision.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().riskLevel());
    }

    @Test
    void postAnalyze_approvedTrade_hasSuggestedPrice() {
        TradeRequest request = new TradeRequest("MSFT", TradeDirection.BUY, 50, 300.0);

        ResponseEntity<TradeDecision> response = restTemplate.postForEntity(
                "/trades/analyze", request, TradeDecision.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        TradeDecision decision = response.getBody();
        assertNotNull(decision);
        if (decision.approved()) {
            assertTrue(decision.suggestedPrice() > 0, "Approved trade must have a suggested price");
            assertNotNull(decision.marketSummary());
        } else {
            assertNotNull(decision.rejectionReason(), "Rejected trade must have a rejection reason");
        }
    }

    @Test
    void postAnalyze_withInvalidDirection_returnsBadRequest() {
        String badJson = """
                {"symbol":"AAPL","direction":"SIDEWAYS","quantity":100,"price":145.0}
                """;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                "/trades/analyze",
                new HttpEntity<>(badJson, headers),
                ErrorResponse.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().error().isBlank());
    }
}

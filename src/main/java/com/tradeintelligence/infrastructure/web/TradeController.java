package com.tradeintelligence.infrastructure.web;

import com.tradeintelligence.application.TradeAnalysisService;
import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/trades")
@Tag(name = "Trade Analysis", description = "AI-powered trade analysis pipeline")
public class TradeController {

    private final TradeAnalysisService tradeAnalysisService;

    public TradeController(TradeAnalysisService tradeAnalysisService) {
        this.tradeAnalysisService = tradeAnalysisService;
    }

    @PostMapping("/analyze")
    @Operation(summary = "Analyze a trade request",
               description = "Runs the LangGraph4j AI pipeline to assess risk, optimize price, or reject the trade.")
    @ApiResponse(responseCode = "200", description = "Analysis complete")
    @ApiResponse(responseCode = "400", description = "Invalid request body or validation failure")
    @ApiResponse(responseCode = "503", description = "AI pipeline unavailable")
    public ResponseEntity<TradeDecision> analyze(@Valid @RequestBody TradeRequest request) {
        return ResponseEntity.ok(tradeAnalysisService.analyze(request));
    }
}

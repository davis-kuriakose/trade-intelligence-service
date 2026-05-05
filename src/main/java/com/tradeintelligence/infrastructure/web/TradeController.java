package com.tradeintelligence.infrastructure.web;

import com.tradeintelligence.application.TradeAnalysisService;
import com.tradeintelligence.domain.model.TradeDecision;
import com.tradeintelligence.domain.model.TradeRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/trades")
public class TradeController {

    private final TradeAnalysisService tradeAnalysisService;

    public TradeController(TradeAnalysisService tradeAnalysisService) {
        this.tradeAnalysisService = tradeAnalysisService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<TradeDecision> analyze(@RequestBody TradeRequest request) {
        return ResponseEntity.ok(tradeAnalysisService.analyze(request));
    }
}

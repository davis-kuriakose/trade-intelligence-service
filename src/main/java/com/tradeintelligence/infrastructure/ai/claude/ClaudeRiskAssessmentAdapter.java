package com.tradeintelligence.infrastructure.ai.claude;

import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeRequest;
import com.tradeintelligence.domain.port.RiskAssessmentPort;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

@Component
@Profile("claude")
public class ClaudeRiskAssessmentAdapter implements RiskAssessmentPort {

    private final ChatClient chatClient;
    private final String template;

    public ClaudeRiskAssessmentAdapter(AnthropicChatModel chatModel) throws IOException {
        this.chatClient = ChatClient.create(chatModel);
        this.template = new ClassPathResource("prompts/risk-assessor.txt")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public Optional<RiskLevel> assess(TradeRequest request, String marketSummary) {
        try {
            String prompt = new PromptTemplate(template).render(Map.of(
                    "symbol", request.symbol(),
                    "direction", request.direction().name(),
                    "quantity", String.valueOf(request.quantity()),
                    "price", String.valueOf(request.price()),
                    "marketSummary", marketSummary != null ? marketSummary : ""
            ));
            String content = chatClient.prompt().user(prompt).call().content();
            return parseRiskLevel(content);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Optional<RiskLevel> parseRiskLevel(String content) {
        if (content == null) return Optional.empty();
        String upper = content.trim().toUpperCase();
        return Arrays.stream(RiskLevel.values())
                .filter(level -> upper.contains(level.name()))
                .findFirst();
    }
}

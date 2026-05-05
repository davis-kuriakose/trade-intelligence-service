package com.tradeintelligence.infrastructure.ai.claude;

import com.tradeintelligence.domain.model.RiskLevel;
import com.tradeintelligence.domain.model.TradeRequest;
import com.tradeintelligence.domain.port.RejectionPort;
import com.tradeintelligence.infrastructure.ai.PromptRenderer;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@Component
@Profile("claude")
public class ClaudeRejectionAdapter implements RejectionPort {

    private final ChatClient chatClient;
    private final String template;

    public ClaudeRejectionAdapter(AnthropicChatModel chatModel) throws IOException {
        this.chatClient = ChatClient.create(chatModel);
        this.template = PromptRenderer.loadTemplate("prompts/rejection.txt");
    }

    @Override
    public Optional<String> generateReason(TradeRequest request, RiskLevel riskLevel, String marketSummary) {
        try {
            String prompt = PromptRenderer.render(template, Map.of(
                    "symbol", request.symbol(),
                    "direction", request.direction().name(),
                    "quantity", String.valueOf(request.quantity()),
                    "price", String.valueOf(request.price()),
                    "marketSummary", marketSummary != null ? marketSummary : ""
            ));
            String content = chatClient.prompt().user(prompt).call().content();
            return Optional.ofNullable(content).filter(s -> !s.isBlank());
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}

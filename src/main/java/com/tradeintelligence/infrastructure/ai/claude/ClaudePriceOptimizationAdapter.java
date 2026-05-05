package com.tradeintelligence.infrastructure.ai.claude;

import com.tradeintelligence.domain.model.TradeRequest;
import com.tradeintelligence.domain.port.PriceOptimizationPort;
import com.tradeintelligence.infrastructure.ai.PromptRenderer;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Profile("claude")
public class ClaudePriceOptimizationAdapter implements PriceOptimizationPort {

    private static final Pattern PRICE_PATTERN = Pattern.compile("PRICE:(\\d+(?:\\.\\d+)?)");

    private final ChatClient chatClient;
    private final String template;

    public ClaudePriceOptimizationAdapter(AnthropicChatModel chatModel) throws IOException {
        this.chatClient = ChatClient.create(chatModel);
        this.template = PromptRenderer.loadTemplate("prompts/price-optimizer.txt");
    }

    @Override
    public Optional<Double> optimize(TradeRequest request, String marketSummary) {
        try {
            String prompt = PromptRenderer.render(template, Map.of(
                    "symbol", request.symbol(),
                    "direction", request.direction().name(),
                    "quantity", String.valueOf(request.quantity()),
                    "price", String.valueOf(request.price()),
                    "marketSummary", marketSummary != null ? marketSummary : ""
            ));
            String content = chatClient.prompt().user(prompt).call().content();
            return parsePrice(content);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Optional<Double> parsePrice(String content) {
        if (content == null) return Optional.empty();
        Matcher matcher = PRICE_PATTERN.matcher(content.trim());
        if (matcher.find()) {
            try {
                return Optional.of(Double.parseDouble(matcher.group(1)));
            } catch (NumberFormatException ignored) {
            }
        }
        return Optional.empty();
    }
}

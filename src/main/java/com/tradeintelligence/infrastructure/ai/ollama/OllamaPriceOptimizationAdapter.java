package com.tradeintelligence.infrastructure.ai.ollama;

import com.tradeintelligence.domain.model.TradeRequest;
import com.tradeintelligence.domain.port.PriceOptimizationPort;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Profile("default")
public class OllamaPriceOptimizationAdapter implements PriceOptimizationPort {

    private static final Pattern PRICE_PATTERN = Pattern.compile("[\\d]+(?:\\.[\\d]+)?");

    private final ChatClient chatClient;
    private final String template;

    public OllamaPriceOptimizationAdapter(OllamaChatModel chatModel) throws IOException {
        this.chatClient = ChatClient.create(chatModel);
        this.template = new ClassPathResource("prompts/price-optimizer.txt")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public Optional<Double> optimize(TradeRequest request, String marketSummary) {
        try {
            String prompt = new PromptTemplate(template).render(Map.of(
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
                return Optional.of(Double.parseDouble(matcher.group()));
            } catch (NumberFormatException ignored) {
            }
        }
        return Optional.empty();
    }
}

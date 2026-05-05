package com.tradeintelligence.infrastructure.ai.ollama;

import com.tradeintelligence.domain.model.TradeRequest;
import com.tradeintelligence.domain.port.MarketAnalysisPort;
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

@Component
@Profile("default")
public class OllamaMarketAnalysisAdapter implements MarketAnalysisPort {

    private final ChatClient chatClient;
    private final String template;

    public OllamaMarketAnalysisAdapter(OllamaChatModel chatModel) throws IOException {
        this.chatClient = ChatClient.create(chatModel);
        this.template = new ClassPathResource("prompts/market-analyzer.txt")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public Optional<String> analyze(TradeRequest request) {
        try {
            String prompt = new PromptTemplate(template).render(Map.of(
                    "symbol", request.symbol(),
                    "direction", request.direction().name(),
                    "quantity", String.valueOf(request.quantity()),
                    "price", String.valueOf(request.price())
            ));
            String content = chatClient.prompt().user(prompt).call().content();
            return Optional.ofNullable(content).filter(s -> !s.isBlank());
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}

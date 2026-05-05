package com.tradeintelligence.infrastructure.ai;

import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class PromptRenderer {

    private PromptRenderer() {}

    public static String render(String template, Map<String, Object> variables) {
        return new PromptTemplate(template).render(variables);
    }

    public static String loadTemplate(String resourcePath) throws IOException {
        return new ClassPathResource(resourcePath).getContentAsString(StandardCharsets.UTF_8);
    }
}

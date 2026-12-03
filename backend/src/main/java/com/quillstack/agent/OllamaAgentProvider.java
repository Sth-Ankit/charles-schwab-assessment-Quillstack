package com.quillstack.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class OllamaAgentProvider implements AgentProvider {
    private final ObjectMapper json;
    private final AgentProvider fallback;
    private final String url;
    private final String model;
    private final Duration timeout;

    public OllamaAgentProvider(ObjectMapper json, AgentProvider fallback,
                               @Value("${quillstack.ollama-url}") String url,
                               @Value("${quillstack.ollama-model}") String model,
                               @Value("${quillstack.ollama-timeout-seconds:8}") long timeoutSeconds) {
        this.json = json;
        this.fallback = fallback;
        this.url = url;
        this.model = model;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
    }

    @Override
    public String name() { return "ollama"; }

    @Override
    public AgentResult execute(String stage, String requirement, Map<String, Object> context) {
        try {
            String prompt = PromptCatalog.prompt(stage, requirement, context);
            String body = json.writeValueAsString(Map.of("model", model, "prompt", prompt, "stream", false));
            HttpRequest request = HttpRequest.newBuilder(URI.create(url + "/api/generate"))
                    .timeout(timeout)
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Ollama returned " + response.statusCode());
            }
            return result(stage, requirement, json.readTree(response.body()));
        } catch (Exception ignored) {
            return fallback.execute(stage, requirement, context);
        }
    }

    private AgentResult result(String stage, String requirement, JsonNode response) {
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("node", stage);
        String text = cleanModelResponse(response.path("response").asText("LLM completed " + stage));
        output.put("summary", text.length() > 240 ? text.substring(0, 240) + "…" : text);
        output.put("raw_response", text);
        try {
            output.put("structured_response", json.readTree(text));
        } catch (Exception ignored) {
            output.put("structured_response", Map.of("parse_status", "invalid_json", "text", text));
        }
        output.put("requirement", requirement);
        return new AgentResult(name(), output);
    }

    private String cleanModelResponse(String response) {
        String cleaned = response == null ? "" : response.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "").trim();
        }
        int firstObject = cleaned.indexOf('{');
        int lastObject = cleaned.lastIndexOf('}');
        return firstObject >= 0 && lastObject > firstObject ? cleaned.substring(firstObject, lastObject + 1) : cleaned;
    }
}

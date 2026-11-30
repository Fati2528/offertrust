package com.offertrust.util;

import com.offertrust.analysis.OfferRiskAnalysisResult;
import com.offertrust.analysis.RiskLevel;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

/**
 * Service that uses Groq LLM to generate a plain-language explanation and verification suggestions
 * for an offer risk analysis result.
 * <p>
 * The rule-based result remains completely authoritative; the LLM only formats the explanation
 * and suggests concrete verification steps.
 * <p>
 * If Groq is unavailable, times out, returns an error, or the API key is missing,
 * the safe deterministic fallback explanation and recommendation are returned.
 */
@Service
public class GroqExplanationService {

    @FunctionalInterface
    public interface HttpTransport {
        HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException;
    }

    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
    public static final String MODEL = "openai/gpt-oss-20b";

    private final HttpTransport transport;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String apiKey;

    public GroqExplanationService() {
        HttpClient client = HttpClient.newHttpClient();
        this.transport = req -> client.send(req, HttpResponse.BodyHandlers.ofString());
        this.apiKey = System.getenv("GROQ_API_KEY");
    }

    // Constructor for testing with mock/stub transport and custom API key
    public GroqExplanationService(HttpTransport transport, String apiKey) {
        this.transport = transport;
        this.apiKey = apiKey;
    }

    /**
     * Returns an AI-generated plain-language explanation and verification guidance for the supplied
     * {@link OfferRiskAnalysisResult}. If Groq cannot be reached, the key is missing, or an error occurs,
     * returns a safe deterministic fallback.
     */
    public String explain(OfferRiskAnalysisResult result) {
        if (result == null) {
            return "No risk analysis result available.";
        }

        // If no API key is provided, immediately use safe fallback without making network calls
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return deterministicFallback(result);
        }

        // Build minimal prompt containing only risk parameters - strictly no personal info/passwords
        String prompt = buildPrompt(result);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(buildPayload(prompt)))
                    .build();

            HttpResponse<String> response = transport.send(request);
            if (response != null && response.statusCode() == 200 && response.body() != null) {
                Map<String, Object> map = mapper.readValue(response.body(), new TypeReference<>() {});
                List<Map<String, Object>> choices = (List<Map<String, Object>>) map.get("choices");
                if (choices != null && !choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    if (message != null && message.get("content") != null) {
                        String content = ((String) message.get("content")).trim();
                        if (!content.isEmpty()) {
                            return content;
                        }
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // Fall through to deterministic fallback on any network, timeout, or parsing error
        }

        return deterministicFallback(result);
    }

    /**
     * Builds prompt strictly using risk level, score, and flagged indicators.
     * Never includes personal data, candidate names, emails, or credentials.
     */
    private String buildPrompt(OfferRiskAnalysisResult result) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an assistant for OfferTrust, an employment verification platform. ");
        sb.append("Explain this job offer risk evaluation to a job candidate in plain, helpful language, ");
        sb.append("and suggest 2-3 concrete steps they can take to verify the offer safely. ");
        sb.append("Risk Level: ").append(result.riskLevel()).append(". ");
        sb.append("Risk Score: ").append(result.riskScore()).append(" out of 100. ");
        if (result.suspiciousIndicators() != null && !result.suspiciousIndicators().isEmpty()) {
            sb.append("Observed Warning Signals: ").append(String.join("; ", result.suspiciousIndicators())).append(". ");
        } else {
            sb.append("No suspicious indicators detected. ");
        }
        sb.append("Do not mention internal rules or code. Keep it under 150 words.");
        return sb.toString();
    }

    private String buildPayload(String prompt) throws IOException {
        var payload = Map.of(
                "model", MODEL,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "temperature", 0.2
        );
        return mapper.writeValueAsString(payload);
    }

    /**
     * Safe deterministic fallback when Groq is unavailable or key is missing.
     * Uses rule-based explanation and recommendation.
     */
    public String deterministicFallback(OfferRiskAnalysisResult result) {
        String base = result.explanation() != null ? result.explanation() : "Risk analysis completed.";
        String rec = result.recommendation() != null ? "\n\nVerification Steps: " + result.recommendation() : "";
        return base + rec;
    }
}

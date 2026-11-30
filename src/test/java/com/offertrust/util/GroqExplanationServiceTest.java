package com.offertrust.util;

import com.offertrust.analysis.OfferRiskAnalysisResult;
import com.offertrust.analysis.RiskLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import javax.net.ssl.SSLSession;

import static org.junit.jupiter.api.Assertions.*;

class GroqExplanationServiceTest {

    private HttpResponse<String> createMockResponse(int statusCode, String body) {
        return new HttpResponse<>() {
            @Override
            public int statusCode() {
                return statusCode;
            }

            @Override
            public HttpRequest request() {
                return null;
            }

            @Override
            public Optional<HttpResponse<String>> previousResponse() {
                return Optional.empty();
            }

            @Override
            public HttpHeaders headers() {
                return HttpHeaders.of(Collections.emptyMap(), (k, v) -> true);
            }

            @Override
            public String body() {
                return body;
            }

            @Override
            public Optional<SSLSession> sslSession() {
                return Optional.empty();
            }

            @Override
            public URI uri() {
                return URI.create("https://api.groq.com/openai/v1/chat/completions");
            }

            @Override
            public java.net.http.HttpClient.Version version() {
                return java.net.http.HttpClient.Version.HTTP_2;
            }
        };
    }

    @Test
    @DisplayName("Should successfully parse Groq API response using openai/gpt-oss-20b model")
    void testSuccessfulGroqExplanation() {
        String mockResponseBody = """
                {
                  "id": "chatcmpl-test",
                  "object": "chat.completion",
                  "created": 1700000000,
                  "model": "openai/gpt-oss-20b",
                  "choices": [
                    {
                      "index": 0,
                      "message": {
                        "role": "assistant",
                        "content": "This offer exhibits low risk. We recommend confirming the corporate domain."
                      },
                      "finish_reason": "stop"
                    }
                  ]
                }
                """;

        GroqExplanationService.HttpTransport transport = req -> createMockResponse(200, mockResponseBody);
        GroqExplanationService service = new GroqExplanationService(transport, "gsk_test_key");

        OfferRiskAnalysisResult result = OfferRiskAnalysisResult.of(
                15,
                RiskLevel.LOW,
                List.of(),
                "Evaluation completed with low risk.",
                "Verify recruiter corporate domain."
        );

        String explanation = service.explain(result);

        assertNotNull(explanation);
        assertEquals("This offer exhibits low risk. We recommend confirming the corporate domain.", explanation);
    }

    @Test
    @DisplayName("Should return safe deterministic fallback when API key is missing")
    void testFallbackWhenApiKeyIsMissing() {
        GroqExplanationService.HttpTransport transport = req -> {
            throw new AssertionError("Transport should not be called when API key is missing");
        };
        GroqExplanationService service = new GroqExplanationService(transport, null);

        OfferRiskAnalysisResult result = OfferRiskAnalysisResult.of(
                75,
                RiskLevel.HIGH,
                List.of("Upfront fee demanded"),
                "High risk detected: fee demand.",
                "Never pay upfront fees."
        );

        String explanation = service.explain(result);

        assertNotNull(explanation);
        assertTrue(explanation.contains("High risk detected: fee demand."));
        assertTrue(explanation.contains("Verification Steps: Never pay upfront fees."));
    }

    @Test
    @DisplayName("Should return safe deterministic fallback when Groq API encounters an error or timeout")
    void testFallbackOnApiErrorOrTimeout() {
        GroqExplanationService.HttpTransport transport = req -> {
            throw new IOException("Connection timed out to Groq API");
        };

        GroqExplanationService service = new GroqExplanationService(transport, "gsk_test_key");

        OfferRiskAnalysisResult result = OfferRiskAnalysisResult.of(
                55,
                RiskLevel.MEDIUM,
                List.of("Recruiter domain mismatch"),
                "Moderate risk detected.",
                "Verify authorized recruitment agency."
        );

        String explanation = service.explain(result);

        assertNotNull(explanation);
        assertTrue(explanation.contains("Moderate risk detected."));
        assertTrue(explanation.contains("Verification Steps: Verify authorized recruitment agency."));
    }

    @Test
    @DisplayName("Should return safe deterministic fallback on non-200 HTTP response")
    void testFallbackOnHttpErrorResponse() {
        GroqExplanationService.HttpTransport transport = req ->
                createMockResponse(401, "{\"error\": {\"message\": \"Invalid API Key\"}}");

        GroqExplanationService service = new GroqExplanationService(transport, "gsk_invalid_key");

        OfferRiskAnalysisResult result = OfferRiskAnalysisResult.of(
                10,
                RiskLevel.LOW,
                List.of(),
                "All parameters normal.",
                "No action required."
        );

        String explanation = service.explain(result);

        assertNotNull(explanation);
        assertTrue(explanation.contains("All parameters normal."));
        assertTrue(explanation.contains("Verification Steps: No action required."));
    }
}

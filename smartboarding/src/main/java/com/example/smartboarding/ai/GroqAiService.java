package com.example.smartboarding.ai;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import tools.jackson.databind.JsonNode;

@Service
public class GroqAiService {
	private static final Logger LOGGER = LoggerFactory.getLogger(GroqAiService.class);

	private final RestClient restClient;
	private final String apiKey;
	private final String apiUrl;
	private final String model;

	public GroqAiService(
			RestClient.Builder builder,
			@Value("${GROQ_API_KEY:${groq.api-key:}}") String apiKey,
			@Value("${GROQ_API_URL:${groq.api-url:https://api.groq.com/openai/v1/chat/completions}}") String apiUrl,
			@Value("${GROQ_MODEL:${groq.model:openai/gpt-oss-20b}}") String model) {
		this.apiKey = apiKey;
		this.apiUrl = apiUrl;
		this.model = model;
		var factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(10));
		factory.setReadTimeout(Duration.ofSeconds(30));
		this.restClient = builder.requestFactory(factory).build();
	}

	@PostConstruct
	void logConfigurationStatus() {
		if (apiKey == null || apiKey.isBlank()) {
			LOGGER.warn("Groq AI is not configured; set GROQ_API_KEY in the backend environment.");
			return;
		}
		LOGGER.info("Groq AI is configured with model {}.", model);
	}

	public String complete(List<Map<String, String>> messages) {
		if (apiKey == null || apiKey.isBlank()) {
			throw new AiException("The AI boarding assistant is not configured.");
		}
		try {
			var body = Map.of(
					"model", model,
					"messages", messages,
					"temperature", 0.2);
			var response = restClient.post()
					.uri(apiUrl)
					.header("Authorization", "Bearer " + apiKey)
					.header("Content-Type", "application/json")
					.body(body)
					.retrieve()
					.body(JsonNode.class);
			if (response == null
					|| !response.has("choices")
					|| response.path("choices").isEmpty()
					|| !response.path("choices").get(0).path("message").hasNonNull("content")) {
				throw new AiException("The AI provider returned an empty response.");
			}
			var content = response.path("choices").get(0).path("message").path("content").asText("").trim();
			if (content.isBlank()) {
				throw new AiException("The AI provider returned an empty response.");
			}
			return content;
		} catch (RestClientResponseException exception) {
			LOGGER.warn("Groq API returned HTTP status {}.", exception.getStatusCode().value());
			throw new AiException("The AI boarding assistant is temporarily unavailable.");
		} catch (ResourceAccessException exception) {
			LOGGER.warn("Could not connect to the Groq API ({}).", exception.getClass().getSimpleName());
			throw new AiException("The AI boarding assistant is temporarily unavailable.");
		} catch (RestClientException exception) {
			LOGGER.warn("Groq client request failed ({}).", exception.getClass().getSimpleName());
			throw new AiException("The AI boarding assistant is temporarily unavailable.");
		}
	}
}

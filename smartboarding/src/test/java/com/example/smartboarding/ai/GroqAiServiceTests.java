package com.example.smartboarding.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.sun.net.httpserver.HttpServer;

class GroqAiServiceTests {
	private static final List<Map<String, String>> MESSAGES =
			List.of(Map.of("role", "user", "content", "synthetic local test"));

	@Test
	void readsChatCompletionFromGroqCompatibleResponse() throws Exception {
		var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		var authorizationHeader = new AtomicReference<String>();
		server.createContext("/chat/completions", exchange -> {
			authorizationHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
			var body = """
					{"choices":[{"message":{"content":"Hello from the assistant."}}]}
					""".getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			try (var output = exchange.getResponseBody()) {
				output.write(body);
			}
		});
		server.start();
		try {
			var apiUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions";
			var service = new GroqAiService(RestClient.builder(), "local-test-key", apiUrl, "local-test-model");

			var response = service.complete(List.of(Map.of("role", "user", "content", "hi")));

			assertEquals("Hello from the assistant.", response);
			assertEquals("Bearer local-test-key", authorizationHeader.get());
		} finally {
			server.stop(0);
		}
	}

	@Test
	void convertsProviderHttpErrorsToAiException() throws Exception {
		var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/chat/completions", exchange -> {
			var body = """
					{"error":{"message":"synthetic provider failure"}}
					""".getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(503, body.length);
			try (var output = exchange.getResponseBody()) {
				output.write(body);
			}
		});
		server.start();
		try {
			var service = new GroqAiService(
					RestClient.builder(),
					"local-test-key",
					"http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions",
					"local-test-model");

			var exception = assertThrows(AiException.class, () -> service.complete(MESSAGES));

			assertEquals("The AI boarding assistant is temporarily unavailable.", exception.getMessage());
		} finally {
			server.stop(0);
		}
	}

	@Test
	void rejectsMalformedProviderJson() throws Exception {
		var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/chat/completions", exchange -> {
			var body = "{\"choices\":[".getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			try (var output = exchange.getResponseBody()) {
				output.write(body);
			}
		});
		server.start();
		try {
			var service = new GroqAiService(
					RestClient.builder(),
					"local-test-key",
					"http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions",
					"local-test-model");

			var exception = assertThrows(AiException.class, () -> service.complete(MESSAGES));

			assertEquals("The AI boarding assistant is temporarily unavailable.", exception.getMessage());
		} finally {
			server.stop(0);
		}
	}
}

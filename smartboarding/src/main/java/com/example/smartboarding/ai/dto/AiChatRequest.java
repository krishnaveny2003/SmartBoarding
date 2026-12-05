package com.example.smartboarding.ai.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatRequest(
		@JsonAlias({"query"}) @NotBlank @Size(max = 2000) String message,
		@Size(max = 24) String conversationId) {
}

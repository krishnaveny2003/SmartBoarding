package com.example.smartboarding.ai;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.ai.dto.AiChatRequest;
import com.example.smartboarding.ai.dto.AiChatResponse;
import com.example.smartboarding.ai.dto.AiConversationResponse;
import com.example.smartboarding.ai.dto.AiMessageResponse;
import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/ai")
public class AiController {
	private final AiAssistantService service;

	public AiController(AiAssistantService service) {
		this.service = service;
	}

	@PostMapping("/chat")
	public ResponseEntity<ApiResponse<AiChatResponse>> chat(
			@Valid @RequestBody AiChatRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Assistant response generated", service.chat(request, principal)));
	}

	@GetMapping("/conversations")
	public ResponseEntity<ApiResponse<List<AiConversationResponse>>> list(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Conversations retrieved",
				service.list(principal).stream().map(this::toResponse).toList()));
	}

	@GetMapping("/conversations/{conversationId}")
	public ResponseEntity<ApiResponse<AiConversationResponse>> get(
			@PathVariable("conversationId") String conversationId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Conversation retrieved", toResponse(service.get(conversationId, principal))));
	}

	@DeleteMapping("/conversations/{conversationId}")
	public ResponseEntity<Void> delete(
			@PathVariable("conversationId") String conversationId,
			@AuthenticationPrincipal UserPrincipal principal) {
		service.delete(conversationId, principal);
		return ResponseEntity.noContent().build();
	}

	private AiConversationResponse toResponse(AiConversation conversation) {
		return new AiConversationResponse(
				conversation.getId(),
				conversation.getTitle(),
				conversation.getMessages().stream()
						.map(message -> new AiMessageResponse(
								message.getRole(), message.getContent(), message.getTimestamp()))
						.toList(),
				conversation.getCreatedAt(),
				conversation.getUpdatedAt());
	}
}

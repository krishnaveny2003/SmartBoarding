package com.example.smartboarding.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import com.example.smartboarding.ai.dto.AiChatRequest;
import com.example.smartboarding.booking.BookingService;
import com.example.smartboarding.facility.FacilityService;
import com.example.smartboarding.property.search.PropertySearchService;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;

class AiAssistantServiceTests {
	@Test
	void retainsConversationMessagesBeyondThePreviousFortyMessageLimit() {
		var conversations = mock(AiConversationRepository.class);
		var messages = mock(AiMessageRepository.class);
		var groq = mock(GroqAiService.class);
		var propertySearch = mock(PropertySearchService.class);
		var bookings = mock(BookingService.class);
		var facilities = mock(FacilityService.class);
		var studentId = new ObjectId();
		var conversationId = new ObjectId().toHexString();
		var conversation = new AiConversation();
		conversation.setId(conversationId);
		conversation.setStudentId(studentId);
		conversation.setMessages(new ArrayList<>());
		var history = new ArrayList<AiMessage>();
		for (int index = 0; index < 42; index++) {
			var message = new AiMessage(index % 2 == 0 ? "USER" : "ASSISTANT",
					"Existing message " + index, Instant.now().minusSeconds(42 - index));
			message.setId(new ObjectId().toHexString());
			history.add(message);
		}
		when(conversations.findByIdAndStudentId(conversationId, studentId))
				.thenReturn(Optional.of(conversation));
		when(conversations.save(any(AiConversation.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(messages.findByConversationIdAndStudentIdOrderByTimestampAsc(conversationId, studentId))
				.thenReturn(history);
		when(groq.complete(any())).thenReturn("How can I help with SmartBoarding?");

		var student = new User();
		student.setId(studentId.toHexString());
		student.setRole(UserRole.STUDENT);
		var service = new AiAssistantService(
				conversations, messages, groq, propertySearch, bookings, facilities,
				new AiSearchFilterParser());

		service.chat(new AiChatRequest("Continue this conversation", conversationId),
				new UserPrincipal(student));

		assertEquals(44, conversation.getMessages().size());
		assertTrue(conversation.getMessages().stream()
				.anyMatch(message -> "Existing message 0".equals(message.getContent())));
		verify(messages, never()).deleteAllById(any());
	}

	@Test
	void reportsSearchUnavailableInsteadOfClaimingNoRoomsWhenBackendFails() {
		var conversations = mock(AiConversationRepository.class);
		var messages = mock(AiMessageRepository.class);
		var groq = mock(GroqAiService.class);
		var propertySearch = mock(PropertySearchService.class);
		var bookings = mock(BookingService.class);
		var facilities = mock(FacilityService.class);
		when(conversations.save(any(AiConversation.class))).thenAnswer(invocation -> {
			var conversation = invocation.getArgument(0, AiConversation.class);
			conversation.setId(new ObjectId().toHexString());
			return conversation;
		});
		when(messages.findByConversationIdAndStudentIdOrderByTimestampAsc(
				any(), any())).thenReturn(List.of());
		when(facilities.getAvailableFacilities()).thenReturn(List.of());
		when(propertySearch.search(any(), any()))
				.thenThrow(new DataAccessResourceFailureException("MongoDB unavailable"));

		var student = new User();
		student.setId(new ObjectId().toHexString());
		student.setRole(UserRole.STUDENT);
		var service = new AiAssistantService(
				conversations, messages, groq, propertySearch, bookings, facilities,
				new AiSearchFilterParser());

		var response = service.chat(
				new AiChatRequest("Show rooms under LKR 300 per bed", null),
				new UserPrincipal(student));

		assertEquals("I'm unable to retrieve room availability right now. Please try again.",
				response.replyText());
		verifyNoInteractions(groq);
	}
}

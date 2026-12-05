package com.example.smartboarding.e2e.tests.ai;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.AiAssistantPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class AiAssistantE2ETest extends BaseTest {
	@Test
	void emptyAssistantQuestionCannotBeSubmitted() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");

		assertTrue(new AiAssistantPage(driver).open().sendDisabledWhenEmpty());
	}

	@Test
	void assistantReturnsDeterministicLocalMockResponseAndCleansUpConversation() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var assistant = new AiAssistantPage(driver).open();
		var question = "E2E deterministic response check";
		String conversationId = null;
		try {
			assistant.ask(question);
			assertTrue(assistant.waitForResponse("E2E mock assistant response"));
			assertTrue(assistant.bodyText().contains(question));
			conversationId = assistant.currentConversationId();
		} finally {
			if (conversationId == null || conversationId.isBlank()) {
				conversationId = assistant.currentConversationId();
			}
			assistant.deleteConversation(conversationId);
		}
	}
}

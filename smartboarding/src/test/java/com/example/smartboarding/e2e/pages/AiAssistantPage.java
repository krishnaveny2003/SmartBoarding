package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class AiAssistantPage extends BasePage {
	private static final By QUESTION = By.cssSelector("input[placeholder*='budget, room type']");
	private static final By SEND = By.cssSelector("form button[type='submit']");
	private static final By CONVERSATION_HISTORY =
			By.cssSelector("select[aria-label='Load previous conversation']");

	public AiAssistantPage(WebDriver driver) {
		super(driver);
	}

	public AiAssistantPage open() {
		openRoute("/student/ai-assistant");
		visible(QUESTION);
		return this;
	}

	public boolean sendDisabledWhenEmpty() {
		return !visible(SEND).isEnabled();
	}

	public void ask(String question) {
		fill(QUESTION, question);
		click(SEND);
	}

	public boolean waitForResponse(String response) {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.textToBePresentInElementLocated(
						By.tagName("body"), response));
	}

	public boolean waitForLoadingIndicator() {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.textToBePresentInElementLocated(
						By.tagName("body"), "Searching verified accommodation database..."));
	}

	public boolean hasConversationHistorySelector() {
		return !driver.findElements(CONVERSATION_HISTORY).isEmpty();
	}

	public String currentConversationId() {
		new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.visibilityOfElementLocated(CONVERSATION_HISTORY));
		return (String) ((JavascriptExecutor) driver).executeScript(
				"return arguments[0].value;", driver.findElement(CONVERSATION_HISTORY));
	}

	public void loadConversation(String conversationId) {
		new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.visibilityOfElementLocated(CONVERSATION_HISTORY));
		new Select(driver.findElement(CONVERSATION_HISTORY)).selectByValue(conversationId);
	}

	public void deleteConversation(String conversationId) {
		var status = (String) ((JavascriptExecutor) driver).executeAsyncScript(
				"const id = arguments[0];"
						+ "const done = arguments[arguments.length - 1];"
						+ "const token = localStorage.getItem('stayhub_auth_token');"
						+ "if (!token) { done('missing-auth'); return; }"
						+ "fetch('http://localhost:8082/api/ai/conversations/' + encodeURIComponent(id), {"
						+ "method: 'DELETE', headers: { Authorization: 'Bearer ' + token }"
						+ "}).then((response) => done(String(response.status)))"
						+ ".catch(() => done('request-failed'));",
				conversationId);
		if (!"204".equals(status)) {
			throw new IllegalStateException("Could not clean up the E2E AI conversation.");
		}
	}
}

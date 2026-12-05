package com.example.smartboarding.e2e.pages;

import java.util.Map;
import java.util.TreeMap;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class NotificationsPage extends BasePage {
	private static final By HEADING = By.xpath("//h1[normalize-space()='Notification Center']");
	private static final By UNREAD_FILTER =
			By.xpath("//button[starts-with(normalize-space(), 'Unread Only')]");
	private static final By MARK_ALL_READ = By.xpath("//button[normalize-space()='Mark All as Read']");

	public NotificationsPage(WebDriver driver) {
		super(driver);
	}

	public NotificationsPage open() {
		openRoute("/student/notifications");
		visible(HEADING);
		return this;
	}

	public NotificationsPage showUnreadOnly() {
		click(UNREAD_FILTER);
		return this;
	}

	public boolean unreadFilterSelected() {
		WebElement filter = visible(UNREAD_FILTER);
		return filter.getAttribute("class").contains("bg-[#09251C]");
	}

	public Map<String, Boolean> notificationReadStates() {
		var response = ((JavascriptExecutor) driver).executeAsyncScript(
				"const done=arguments[arguments.length-1];"
						+ "const token=localStorage.getItem('stayhub_auth_token');"
						+ "if(!token){done({error:'Missing authenticated student token.'});return;}"
						+ "fetch('http://127.0.0.1:8082/api/notifications',"
						+ "{headers:{Authorization:'Bearer '+token}})"
						+ ".then(async response=>{if(!response.ok)throw new Error("
						+ "'Notification API returned HTTP '+response.status);return response.json();})"
						+ ".then(body=>{if(!Array.isArray(body.data))throw new Error("
						+ "'Notification API returned no data list.');"
						+ "const states={};for(const item of body.data){"
						+ "if(typeof item.id!=='string'||typeof item.isRead!=='boolean')"
						+ "throw new Error('Notification API returned an invalid read state.');"
						+ "states[item.id]=item.isRead;}done(states);})"
						+ ".catch(error=>done({error:error.message}));");
		if (!(response instanceof Map<?, ?> states)) {
			throw new IllegalStateException("Notification API returned an invalid read-state response.");
		}
		if (states.get("error") instanceof String error) {
			throw new IllegalStateException(error);
		}
		var readStates = new TreeMap<String, Boolean>();
		for (var entry : states.entrySet()) {
			if (!(entry.getKey() instanceof String id) || !(entry.getValue() instanceof Boolean isRead)) {
				throw new IllegalStateException("Notification API returned an invalid read-state response.");
			}
			readStates.put(id, isRead);
		}
		return Map.copyOf(readStates);
	}

	public boolean containsNotification(String title) {
		return bodyText().contains(title);
	}

	public int unreadCount() {
		String label = visible(UNREAD_FILTER).getText();
		int open = label.lastIndexOf('(');
		int close = label.lastIndexOf(')');
		return Integer.parseInt(label.substring(open + 1, close));
	}

	public void markAllAsRead() {
		click(MARK_ALL_READ);
	}

	public boolean showsEmptyState() {
		return bodyText().contains("No notifications found");
	}
}

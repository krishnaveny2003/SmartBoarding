package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class NotificationPage extends BasePage {
	public NotificationPage(WebDriver driver) {
		super(driver);
	}

	public NotificationPage openOwnerNotifications() {
		openRoute("/owner/notifications");
		visible(By.tagName("h1"));
		return this;
	}
}

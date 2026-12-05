package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class AdminDashboardPage extends BasePage {
	public AdminDashboardPage(WebDriver driver) {
		super(driver);
	}

	public AdminDashboardPage open() {
		openRoute("/admin/dashboard");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean isOpen() {
		return currentUrl().contains("/admin/dashboard");
	}
}

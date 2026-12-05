package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class StudentDashboardPage extends BasePage {
	public StudentDashboardPage(WebDriver driver) {
		super(driver);
	}

	public StudentDashboardPage open() {
		openRoute("/student/dashboard");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean isOpen() {
		return currentUrl().contains("/student/dashboard");
	}
}

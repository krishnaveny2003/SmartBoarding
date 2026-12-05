package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class StudentRegistrationPage extends BasePage {
	public StudentRegistrationPage(WebDriver driver) {
		super(driver);
	}

	public StudentRegistrationPage openStudentRegistration() {
		openRoute("/register/student");
		visible(By.tagName("h1"));
		return this;
	}

	public StudentRegistrationPage openOwnerRegistration() {
		openRoute("/register/owner");
		visible(By.tagName("h1"));
		return this;
	}
}

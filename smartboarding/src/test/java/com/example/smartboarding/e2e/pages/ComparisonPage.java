package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ComparisonPage extends BasePage {
	public ComparisonPage(WebDriver driver) {
		super(driver);
	}

	public ComparisonPage open() {
		openRoute("/student/compare");
		visible(By.tagName("h1"));
		return this;
	}
}

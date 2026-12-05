package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class BedManagementPage extends BasePage {
	public BedManagementPage(WebDriver driver) {
		super(driver);
	}

	public BedManagementPage open() {
		openRoute("/owner/rooms");
		visible(By.tagName("h1"));
		return this;
	}
}

package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class RoomManagementPage extends BasePage {
	public RoomManagementPage(WebDriver driver) {
		super(driver);
	}

	public RoomManagementPage open() {
		openRoute("/owner/properties");
		visible(By.tagName("h1"));
		return this;
	}
}

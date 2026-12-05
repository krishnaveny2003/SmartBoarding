package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class FavoritesPage extends BasePage {
	public FavoritesPage(WebDriver driver) {
		super(driver);
	}

	public FavoritesPage open() {
		openRoute("/student/favorites");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean containsProperty(String propertyName) {
		return bodyText().contains(propertyName);
	}
}

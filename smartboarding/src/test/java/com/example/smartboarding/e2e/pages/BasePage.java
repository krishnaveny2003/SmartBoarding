package com.example.smartboarding.e2e.pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.example.smartboarding.e2e.config.TestConfig;
import com.example.smartboarding.e2e.utils.WaitUtils;

public abstract class BasePage {
	protected final WebDriver driver;
	protected final Duration timeout = TestConfig.explicitWait();

	protected BasePage(WebDriver driver) {
		this.driver = driver;
	}

	protected void openRoute(String route) {
		driver.get(TestConfig.frontendUrl().replaceAll("/+$", "") + route);
	}

	protected WebElement visible(By locator) {
		return WaitUtils.visible(driver, locator, timeout);
	}

	protected void click(By locator) {
		WaitUtils.clickable(driver, locator, timeout).click();
	}

	protected void fill(By locator, String value) {
		var input = visible(locator);
		input.clear();
		input.sendKeys(value);
	}

	public String bodyText() {
		return visible(By.tagName("body")).getText();
	}

	public String currentUrl() {
		return driver.getCurrentUrl();
	}

	public void waitForRoute(String path) {
		WaitUtils.urlContains(driver, path, timeout);
	}

	public void logoutToLogin() {
		click(By.cssSelector("button[title='Logout']"));
		waitForRoute("/login");
	}
}

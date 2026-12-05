package com.example.smartboarding.e2e.utils;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class WaitUtils {
	private WaitUtils() {}

	public static WebElement visible(WebDriver driver, By locator, Duration timeout) {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.visibilityOfElementLocated(locator));
	}

	public static WebElement clickable(WebDriver driver, By locator, Duration timeout) {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.elementToBeClickable(locator));
	}

	public static boolean urlContains(WebDriver driver, String path, Duration timeout) {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.urlContains(path));
	}

	public static boolean textPresent(WebDriver driver, By locator, String text, Duration timeout) {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
	}
}

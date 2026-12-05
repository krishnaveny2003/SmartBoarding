package com.example.smartboarding.e2e.base;

import java.time.Duration;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import com.example.smartboarding.e2e.config.TestConfig;

public final class DriverFactory {
	private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

	private DriverFactory() {}

	public static WebDriver getDriver() {
		var currentDriver = DRIVER.get();
		if (currentDriver != null) {
			return currentDriver;
		}
		if (!"chrome".equals(TestConfig.browser())) {
			throw new IllegalArgumentException("Only Chrome is supported by this Selenium suite.");
		}

		var options = new ChromeOptions();
		options.addArguments("--window-size=1440,1000", "--disable-dev-shm-usage");
		if (TestConfig.headless()) {
			options.addArguments("--headless=new");
		}

		var driver = new ChromeDriver(options);
		driver.manage().timeouts().implicitlyWait(Duration.ZERO);
		driver.manage().window().setSize(new Dimension(1440, 1000));
		DRIVER.set(driver);
		return driver;
	}

	public static WebDriver currentDriver() {
		return DRIVER.get();
	}

	public static void quitDriver() {
		var driver = DRIVER.get();
		try {
			if (driver != null) {
				driver.quit();
			}
		} finally {
			DRIVER.remove();
		}
	}
}

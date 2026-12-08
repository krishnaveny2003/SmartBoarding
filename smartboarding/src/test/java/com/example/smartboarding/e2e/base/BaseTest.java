package com.example.smartboarding.e2e.base;

import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

import com.example.smartboarding.e2e.config.TestConfig;
import com.example.smartboarding.e2e.listeners.TestExecutionListener;
import com.example.smartboarding.e2e.utils.TestDataFactory;

@ExtendWith(TestExecutionListener.class)
public abstract class BaseTest {
	private static final Duration FRONTEND_POLL_INTERVAL = Duration.ofMillis(500);

	protected WebDriver driver;

	protected static boolean isSeleniumEnabled() {
		return TestConfig.seleniumEnabled();
	}

	@BeforeEach
	protected void startBrowser() {
		assumeTrue(isSeleniumEnabled(),
				"Selenium E2E is opt-in; enable it with -Dselenium.enabled=true.");
		TestDataFactory.requireTestAccounts();
		try {
			TestConfig.requireTestDatabase();
		} catch (IllegalStateException exception) {
			fail(exception.getMessage());
		}
		awaitFrontendReady();
		driver = DriverFactory.getDriver();
		driver.get(TestConfig.frontendUrl());
	}

	private static void awaitFrontendReady() {
		var frontendUrl = TestConfig.frontendUrl();
		var timeout = TestConfig.frontendReadyTimeout();
		var frontendUri = URI.create(frontendUrl);
		var deadline = System.nanoTime() + timeout.toNanos();
		Exception lastFailure = null;

		while (System.nanoTime() < deadline) {
			HttpURLConnection connection = null;
			try {
				connection = (HttpURLConnection) frontendUri.toURL().openConnection();
				connection.setConnectTimeout(2000);
				connection.setReadTimeout(2000);
				connection.setRequestMethod("GET");
				var statusCode = connection.getResponseCode();
				if (statusCode >= 200 && statusCode < 300) {
					return;
				}
				lastFailure = new IOException("Frontend returned HTTP " + statusCode + ".");
			} catch (IOException exception) {
				lastFailure = exception;
			} finally {
				if (connection != null) {
					connection.disconnect();
				}
			}

			try {
				Thread.sleep(FRONTEND_POLL_INTERVAL.toMillis());
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException("Interrupted while waiting for the E2E frontend at "
						+ frontendUrl + ".", exception);
			}
		}

		throw new IllegalStateException("E2E frontend at " + frontendUrl + " did not become ready within "
				+ timeout.toSeconds() + " seconds. Start it with `npm run dev:e2e` from the frontend directory.",
				lastFailure);
	}
}

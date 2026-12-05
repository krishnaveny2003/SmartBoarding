package com.example.smartboarding.e2e.listeners;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import com.example.smartboarding.e2e.base.DriverFactory;
import com.example.smartboarding.e2e.utils.ScreenshotUtils;

public class TestExecutionListener implements AfterTestExecutionCallback, AfterEachCallback {
	@Override
	public void afterTestExecution(ExtensionContext context) {
		if (context.getExecutionException().isEmpty()) {
			return;
		}
		var driver = DriverFactory.currentDriver();
		if (driver == null) {
			return;
		}
		try {
			var screenshot = ScreenshotUtils.capture(driver, context.getDisplayName());
			System.err.println("Selenium failure screenshot: " + screenshot);
		} catch (Exception exception) {
			System.err.println("Could not save Selenium failure screenshot: "
					+ exception.getClass().getSimpleName());
		}
	}

	@Override
	public void afterEach(ExtensionContext context) {
		DriverFactory.quitDriver();
	}
}

package com.example.smartboarding.e2e.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Properties;
import java.util.function.Function;

import com.example.smartboarding.config.E2eMongoIsolationConfiguration;

public final class TestConfig {
	private static final Properties DEFAULTS = loadDefaults();

	private TestConfig() {}

	public static boolean seleniumEnabled() {
		return Boolean.parseBoolean(value("selenium.enabled", "SELENIUM_E2E_ENABLED", "false"));
	}

	public static String frontendUrl() {
		return value("frontend.url", "FRONTEND_URL", "http://localhost:5175");
	}

	public static Duration frontendReadyTimeout() {
		var seconds = Long.parseLong(value("frontend.ready.timeout.seconds",
				"FRONTEND_READY_TIMEOUT_SECONDS", "45"));
		if (seconds < 1) {
			throw new IllegalArgumentException("FRONTEND_READY_TIMEOUT_SECONDS must be at least 1.");
		}
		return Duration.ofSeconds(seconds);
	}

	public static String browser() {
		return value("browser", "BROWSER", "chrome").toLowerCase(java.util.Locale.ROOT);
	}

	public static boolean headless() {
		return Boolean.parseBoolean(value("headless", "HEADLESS", "false"));
	}

	public static Duration explicitWait() {
		var seconds = Long.parseLong(value("explicit.wait.seconds", "EXPLICIT_WAIT_SECONDS", "10"));
		if (seconds < 1) {
			throw new IllegalArgumentException("EXPLICIT_WAIT_SECONDS must be at least 1.");
		}
		return Duration.ofSeconds(seconds);
	}

	public static void requireTestDatabase() {
		var databaseName = value("e2e.database.name", "E2E_DATABASE_NAME", "");
		if (!E2eMongoIsolationConfiguration.DATABASE_NAME.equals(databaseName)) {
			throw new IllegalStateException(
					"Set E2E_DATABASE_NAME to " + E2eMongoIsolationConfiguration.DATABASE_NAME
							+ " before enabling Selenium E2E tests.");
		}
	}

	public static String requiredEnvironmentValue(String name) {
		return requiredEnvironmentValue(name, System::getenv);
	}

	static String requiredEnvironmentValue(String name, Function<String, String> environmentValue) {
		var value = environmentValue.apply(name);
		if (value == null || value.isBlank()) {
			throw new IllegalStateException("Missing required E2E environment variable " + name
					+ ". Dot-source .\\scripts\\e2e\\load-e2e-environment.ps1 in the same PowerShell session "
					+ "before launching Maven.");
		}
		return value;
	}

	private static String value(String property, String environmentVariable, String defaultValue) {
		var propertyValue = System.getProperty(property);
		if (propertyValue != null && !propertyValue.isBlank()) {
			return propertyValue;
		}
		var environmentValue = System.getenv(environmentVariable);
		if (environmentValue != null && !environmentValue.isBlank()) {
			return environmentValue;
		}
		return DEFAULTS.getProperty(property, defaultValue);
	}

	private static Properties loadDefaults() {
		var properties = new Properties();
		try (InputStream input = TestConfig.class.getResourceAsStream("/selenium.properties")) {
			if (input != null) {
				properties.load(input);
			}
			return properties;
		} catch (IOException exception) {
			throw new ExceptionInInitializerError(exception);
		}
	}
}

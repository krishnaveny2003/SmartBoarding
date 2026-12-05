package com.example.smartboarding.e2e.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TestConfigTest {
	@Test
	void readsRequiredEnvironmentValue() {
		assertEquals("synthetic-value",
				TestConfig.requiredEnvironmentValue("E2E_STUDENT_EMAIL", name -> "synthetic-value"));
	}

	@Test
	void reportsMissingEnvironmentValueWithSetupInstructions() {
		var exception = assertThrows(IllegalStateException.class,
				() -> TestConfig.requiredEnvironmentValue("E2E_STUDENT_EMAIL", name -> null));

		assertTrue(exception.getMessage().contains("E2E_STUDENT_EMAIL"));
		assertTrue(exception.getMessage().contains("same PowerShell session"));
	}
}

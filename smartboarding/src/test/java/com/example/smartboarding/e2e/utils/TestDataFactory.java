package com.example.smartboarding.e2e.utils;

import com.example.smartboarding.e2e.config.TestConfig;

public final class TestDataFactory {
	private TestDataFactory() {}

	public static String studentEmail() {
		return TestConfig.requiredEnvironmentValue("E2E_STUDENT_EMAIL");
	}

	public static String studentPassword() {
		return TestConfig.requiredEnvironmentValue("E2E_STUDENT_PASSWORD");
	}

	public static String ownerEmail() {
		return TestConfig.requiredEnvironmentValue("E2E_OWNER_EMAIL");
	}

	public static String ownerPassword() {
		return TestConfig.requiredEnvironmentValue("E2E_OWNER_PASSWORD");
	}

	public static String adminEmail() {
		return TestConfig.requiredEnvironmentValue("E2E_ADMIN_EMAIL");
	}

	public static String adminPassword() {
		return TestConfig.requiredEnvironmentValue("E2E_ADMIN_PASSWORD");
	}

	public static void requireTestAccounts() {
		studentEmail();
		studentPassword();
		ownerEmail();
		ownerPassword();
		adminEmail();
		adminPassword();
	}

	public static String propertyId() {
		return TestConfig.requiredEnvironmentValue("E2E_PROPERTY_ID");
	}

	public static String propertyName() {
		return TestConfig.requiredEnvironmentValue("E2E_PROPERTY_NAME");
	}

	public static String propertyKeyword() {
		return TestConfig.requiredEnvironmentValue("E2E_PROPERTY_KEYWORD");
	}

	public static String roomNumber() {
		return TestConfig.requiredEnvironmentValue("E2E_ROOM_NUMBER");
	}

	public static String bedNumber() {
		return TestConfig.requiredEnvironmentValue("E2E_BED_NUMBER");
	}
}

package com.example.smartboarding.e2e.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "e2e.environment.verify", matches = "true")
class TestDataFactoryEnvironmentTest {
	@Test
	void readsStudentOwnerAndAdminAccountsFromSurefireEnvironment() {
		assertEquals("synthetic-student@example.test", TestDataFactory.studentEmail());
		assertEquals("synthetic-student-password", TestDataFactory.studentPassword());
		assertEquals("synthetic-owner@example.test", TestDataFactory.ownerEmail());
		assertEquals("synthetic-owner-password", TestDataFactory.ownerPassword());
		assertEquals("synthetic-admin@example.test", TestDataFactory.adminEmail());
		assertEquals("synthetic-admin-password", TestDataFactory.adminPassword());
	}
}

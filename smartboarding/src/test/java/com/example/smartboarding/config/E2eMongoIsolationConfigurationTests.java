package com.example.smartboarding.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import com.mongodb.client.MongoDatabase;
class E2eMongoIsolationConfigurationTests {
	private static final String TEST_URI =
			"mongodb://127.0.0.1:27017/" + E2eMongoIsolationConfiguration.DATABASE_NAME;
	private static final String JWT_SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
	private static final String ADMIN_KEY = "local-e2e-admin-provisioning-key-32";

	@Test
	void acceptsOnlyExplicitlyConfiguredIsolatedMongoAndLocalProviders() {
		var processEnvironment = processEnvironment();

		assertDoesNotThrow(() ->
				E2eMongoIsolationConfiguration.validateConfiguration(environment(processEnvironment), processEnvironment));
	}

	@Test
	void rejectsAUriThatTargetsAnyOtherDatabase() {
		var processEnvironment = processEnvironment();
		var wrongUri = "mongodb://127.0.0.1:27017/smartboarding_test";
		processEnvironment.put("MONGODB_URI", wrongUri);
		var environment = environment(processEnvironment);
		environment.setProperty("spring.mongodb.uri", wrongUri);

		assertThrows(IllegalStateException.class,
				() -> E2eMongoIsolationConfiguration.validateConfiguration(environment, processEnvironment));
	}

	@Test
	void rejectsAUriThatTargetsTheE2eDatabaseOnAnotherHost() {
		var processEnvironment = processEnvironment();
		var remoteUri = "mongodb://db.example.invalid:27017/" + E2eMongoIsolationConfiguration.DATABASE_NAME;
		processEnvironment.put("MONGODB_URI", remoteUri);
		var environment = environment(processEnvironment);
		environment.setProperty("spring.mongodb.uri", remoteUri);

		assertThrows(IllegalStateException.class,
				() -> E2eMongoIsolationConfiguration.validateConfiguration(environment, processEnvironment));
	}

	@Test
	void rejectsTheWrongGuardDatabaseName() {
		var processEnvironment = processEnvironment();
		processEnvironment.put("E2E_DATABASE_NAME", "some-other-test-db");
		var environment = environment(processEnvironment);
		environment.setProperty("E2E_DATABASE_NAME", "some-other-test-db");

		assertThrows(IllegalStateException.class,
				() -> E2eMongoIsolationConfiguration.validateConfiguration(environment, processEnvironment));
	}

	@Test
	void rejectsLiveStripeCredentials() {
		var processEnvironment = processEnvironment();
		processEnvironment.put("STRIPE_SECRET_KEY", "sk_live_not-a-real-key");
		var environment = environment(processEnvironment);
		environment.setProperty("STRIPE_SECRET_KEY", "sk_live_not-a-real-key");
		environment.setProperty("stripe.secret-key", "sk_live_not-a-real-key");

		assertThrows(IllegalStateException.class,
				() -> E2eMongoIsolationConfiguration.validateConfiguration(environment, processEnvironment));
	}

	@Test
	void rejectsStripeTestCredentialsThatDoNotTargetTheLocalMock() {
		var processEnvironment = processEnvironment();
		processEnvironment.put("STRIPE_SECRET_KEY", "sk_test_unrelated");
		var environment = environment(processEnvironment);
		environment.setProperty("STRIPE_SECRET_KEY", "sk_test_unrelated");
		environment.setProperty("stripe.secret-key", "sk_test_unrelated");

		assertThrows(IllegalStateException.class,
				() -> E2eMongoIsolationConfiguration.validateConfiguration(environment, processEnvironment));
	}

	@Test
	void rejectsRemoteSmtp() {
		var processEnvironment = processEnvironment();
		var environment = environment(processEnvironment);
		environment.setProperty("spring.mail.host", "smtp.example.invalid");

		assertThrows(IllegalStateException.class,
				() -> E2eMongoIsolationConfiguration.validateConfiguration(environment, processEnvironment));
	}

	@Test
	void rejectsAnUnexpectedEffectiveMongoDatabase() {
		assertThrows(IllegalStateException.class,
				() -> E2eMongoIsolationConfiguration.validateEffectiveDatabaseName("smartboarding_test"));
	}

	@Test
	void pingsTheVerifiedEffectiveDatabaseBeforeStartupContinues() {
		var databaseFactory = mock(MongoDatabaseFactory.class);
		var database = mock(MongoDatabase.class);
		when(databaseFactory.getMongoDatabase()).thenReturn(database);
		when(database.getName()).thenReturn(E2eMongoIsolationConfiguration.DATABASE_NAME);

		assertDoesNotThrow(() ->
				new E2eMongoIsolationConfiguration()
						.verifyEffectiveMongoDatabase(databaseFactory)
						.afterSingletonsInstantiated());

		verify(database).runCommand(new Document("ping", 1));
	}

	private static MockEnvironment environment(Map<String, String> processEnvironment) {
		var environment = new MockEnvironment();
		processEnvironment.forEach(environment::setProperty);
		environment.setProperty("spring.mongodb.uri", TEST_URI);
		environment.setProperty("app.jwt.secret", JWT_SECRET);
		environment.setProperty("app.admin.provisioning-key", ADMIN_KEY);
		environment.setProperty("stripe.secret-key", "sk_test_smartboarding_local_mock");
		environment.setProperty("stripe.webhook-secret", "whsec_smartboarding_local_mock");
		environment.setProperty("groq.api-key", "e2e-local-groq-mock-key");
		environment.setProperty("groq.api-url", "http://127.0.0.1:8090/openai/v1/chat/completions");
		environment.setProperty("app.supabase.url", "http://127.0.0.1:8090");
		environment.setProperty("app.supabase.service-role-key", "e2e-local-storage-mock-key");
		environment.setProperty("spring.mail.host", "127.0.0.1");
		environment.setProperty("spring.mail.port", "1025");
		environment.setProperty("spring.mail.properties.mail.smtp.auth", "false");
		environment.setProperty("spring.mail.properties.mail.smtp.starttls.enable", "false");
		return environment;
	}

	private static Map<String, String> processEnvironment() {
		var environment = new HashMap<String, String>();
		environment.put("E2E_DATABASE_NAME", E2eMongoIsolationConfiguration.DATABASE_NAME);
		environment.put("MONGODB_URI", TEST_URI);
		environment.put("JWT_SECRET", JWT_SECRET);
		environment.put("ADMIN_PROVISIONING_KEY", ADMIN_KEY);
		environment.put("STRIPE_SECRET_KEY", "sk_test_smartboarding_local_mock");
		environment.put("STRIPE_WEBHOOK_SECRET", "whsec_smartboarding_local_mock");
		environment.put("GROQ_API_KEY", "e2e-local-groq-mock-key");
		environment.put("GROQ_API_URL", "http://127.0.0.1:8090/openai/v1/chat/completions");
		environment.put("SUPABASE_URL", "http://127.0.0.1:8090");
		environment.put("SUPABASE_SERVICE_ROLE_KEY", "e2e-local-storage-mock-key");
		return environment;
	}
}

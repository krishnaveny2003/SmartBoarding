package com.example.smartboarding.config;

import java.util.Base64;
import java.util.Map;
import java.util.Set;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import com.mongodb.ConnectionString;
import com.stripe.Stripe;

@Configuration(proxyBeanMethods = false)
@Profile("e2e")
public class E2eMongoIsolationConfiguration {
	public static final String DATABASE_NAME = "smartboarding_selenium_test";
	private static final String MONGODB_URI = "mongodb://127.0.0.1:27017/" + DATABASE_NAME;
	private static final String LOCAL_PROVIDER_URL = "http://127.0.0.1:8090";
	private static final String SUPABASE_MOCK_KEY = "e2e-local-storage-mock-key";
	private static final String GROQ_MOCK_KEY = "e2e-local-groq-mock-key";
	private static final String STRIPE_MOCK_API_KEY = "sk_test_smartboarding_local_mock";
	private static final String STRIPE_MOCK_WEBHOOK_SECRET = "whsec_smartboarding_local_mock";
	private static final String STRIPE_MOCK_API_BASE = "http://127.0.0.1:8091";

	private static final Logger LOGGER = LoggerFactory.getLogger(E2eMongoIsolationConfiguration.class);
	private static final Set<String> LOOPBACK_MAIL_HOSTS = Set.of("127.0.0.1", "localhost", "::1");

	@Bean
	static BeanFactoryPostProcessor e2eMongoConfigurationGuard(Environment environment) {
		return beanFactory -> {
			validateConfiguration(environment, System.getenv());
			Stripe.overrideApiBase(STRIPE_MOCK_API_BASE);
		};
	}

	@Bean
	SmartInitializingSingleton verifyEffectiveMongoDatabase(MongoDatabaseFactory databaseFactory) {
		return () -> {
			var database = databaseFactory.getMongoDatabase();
			var effectiveDatabaseName = database.getName();
			validateEffectiveDatabaseName(effectiveDatabaseName);
			database.runCommand(new Document("ping", 1));
			LOGGER.info("E2E MongoDB isolation verified for database '{}'.", DATABASE_NAME);
		};
	}

	static void validateConfiguration(Environment environment, Map<String, String> processEnvironment) {
		var configuredDatabase = environment.getProperty("E2E_DATABASE_NAME");
		var processDatabase = requiredProcessValue(processEnvironment, "E2E_DATABASE_NAME");
		if (!DATABASE_NAME.equals(configuredDatabase) || !DATABASE_NAME.equals(processDatabase)) {
			throw new IllegalStateException(
					"E2E_DATABASE_NAME must be set to the dedicated database " + DATABASE_NAME + ".");
		}

		var configuredUri = environment.getProperty("spring.mongodb.uri");
		var processUri = requiredProcessValue(processEnvironment, "MONGODB_URI");
		if (!MONGODB_URI.equals(processUri) || !processUri.equals(configuredUri)) {
			throw new IllegalStateException(
					"MONGODB_URI must target the local E2E MongoDB instance and come from the process environment.");
		}

		String uriDatabase;
		try {
			uriDatabase = new ConnectionString(configuredUri).getDatabase();
		} catch (RuntimeException exception) {
			throw new IllegalStateException("MONGODB_URI is not a valid MongoDB connection string.");
		}
		validateEffectiveDatabaseName(uriDatabase);

		requireResolvedProcessValue(environment, processEnvironment, "JWT_SECRET", "app.jwt.secret");
		var jwtSecret = requiredProcessValue(processEnvironment, "JWT_SECRET");
		try {
			if (Base64.getDecoder().decode(jwtSecret).length < 32) {
				throw new IllegalStateException("The E2E JWT_SECRET must decode to at least 32 bytes.");
			}
		} catch (IllegalArgumentException exception) {
			throw new IllegalStateException("The E2E JWT_SECRET must be valid Base64.");
		}

		requireResolvedProcessValue(
				environment, processEnvironment, "ADMIN_PROVISIONING_KEY", "app.admin.provisioning-key");
		if (requiredProcessValue(processEnvironment, "ADMIN_PROVISIONING_KEY").length() < 32) {
			throw new IllegalStateException("The E2E ADMIN_PROVISIONING_KEY must be at least 32 characters.");
		}

		var stripeKey = environment.getProperty(
				"STRIPE_SECRET_KEY", environment.getProperty("stripe.secret-key", ""));
		var processStripeKey = requiredProcessValue(processEnvironment, "STRIPE_SECRET_KEY");
		var webhookSecret = environment.getProperty(
				"STRIPE_WEBHOOK_SECRET", environment.getProperty("stripe.webhook-secret", ""));
		var processWebhookSecret = requiredProcessValue(processEnvironment, "STRIPE_WEBHOOK_SECRET");
		if (!STRIPE_MOCK_API_KEY.equals(stripeKey)
				|| !STRIPE_MOCK_API_KEY.equals(processStripeKey)
				|| !STRIPE_MOCK_WEBHOOK_SECRET.equals(webhookSecret)
				|| !STRIPE_MOCK_WEBHOOK_SECRET.equals(processWebhookSecret)) {
			throw new IllegalStateException(
					"E2E Stripe must use the exact test-only key and webhook secret for the loopback mock.");
		}

		var groqApiKey = environment.getProperty("GROQ_API_KEY", environment.getProperty("groq.api-key", ""));
		var processGroqKey = requiredProcessValue(processEnvironment, "GROQ_API_KEY");
		var groqApiUrl = environment.getProperty("GROQ_API_URL", environment.getProperty("groq.api-url", ""));
		var processGroqUrl = requiredProcessValue(processEnvironment, "GROQ_API_URL");
		var expectedGroqUrl = LOCAL_PROVIDER_URL + "/openai/v1/chat/completions";
		if (!GROQ_MOCK_KEY.equals(groqApiKey)
				|| !GROQ_MOCK_KEY.equals(processGroqKey)
				|| !expectedGroqUrl.equals(groqApiUrl)
				|| !groqApiUrl.equals(processGroqUrl)) {
			throw new IllegalStateException("E2E Groq must use the exact loopback mock endpoint and test-only key.");
		}

		var supabaseUrl = environment.getProperty("SUPABASE_URL", environment.getProperty("app.supabase.url", ""));
		var processSupabaseUrl = requiredProcessValue(processEnvironment, "SUPABASE_URL");
		var supabaseKey = environment.getProperty(
				"SUPABASE_SERVICE_ROLE_KEY", environment.getProperty("app.supabase.service-role-key", ""));
		var processSupabaseKey = requiredProcessValue(processEnvironment, "SUPABASE_SERVICE_ROLE_KEY");
		if (!LOCAL_PROVIDER_URL.equals(supabaseUrl)
				|| !LOCAL_PROVIDER_URL.equals(processSupabaseUrl)
				|| !SUPABASE_MOCK_KEY.equals(supabaseKey)
				|| !SUPABASE_MOCK_KEY.equals(processSupabaseKey)) {
			throw new IllegalStateException("E2E Supabase must use the exact loopback storage mock and test-only key.");
		}

		var mailHost = environment.getProperty("spring.mail.host", "").toLowerCase(java.util.Locale.ROOT);
		var mailPort = environment.getProperty("spring.mail.port", "");
		var mailAuth = environment.getProperty("spring.mail.properties.mail.smtp.auth", "false");
		var mailStartTls = environment.getProperty("spring.mail.properties.mail.smtp.starttls.enable", "false");
		if (!LOOPBACK_MAIL_HOSTS.contains(mailHost)
				|| !"1025".equals(mailPort)
				|| Boolean.parseBoolean(mailAuth)
				|| Boolean.parseBoolean(mailStartTls)) {
			throw new IllegalStateException(
					"E2E SMTP must use the local unauthenticated test mail server at 127.0.0.1:1025.");
		}
	}

	static void validateEffectiveDatabaseName(String databaseName) {
		if (!DATABASE_NAME.equals(databaseName)) {
			throw new IllegalStateException(
					"Effective MongoDB database must be exactly " + DATABASE_NAME + ".");
		}
	}

	private static String requireResolvedProcessValue(
			Environment environment,
			Map<String, String> processEnvironment,
			String environmentName,
			String propertyName) {
		var processValue = requiredProcessValue(processEnvironment, environmentName);
		var configuredValue = environment.getProperty(propertyName, "");
		if (!processValue.equals(configuredValue)) {
			throw new IllegalStateException(
					"E2E " + environmentName + " must be explicitly set in the backend process environment.");
		}
		return processValue;
	}

	private static String requiredProcessValue(Map<String, String> processEnvironment, String name) {
		var value = processEnvironment.get(name);
		if (value == null || value.isBlank()) {
			throw new IllegalStateException(
					"Set " + name + " explicitly in the E2E backend process environment.");
		}
		return value;
	}
}

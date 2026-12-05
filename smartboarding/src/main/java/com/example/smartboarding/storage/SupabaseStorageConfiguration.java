package com.example.smartboarding.storage;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class SupabaseStorageConfiguration {
	@Bean
	RestClient.Builder supabaseRestClientBuilder() {
		return RestClient.builder();
	}
}

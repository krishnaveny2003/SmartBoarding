package com.example.smartboarding;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartboardingApplication {

	public static void main(String[] args) {
		SpringApplication.run(SmartboardingApplication.class, args);
	}

}


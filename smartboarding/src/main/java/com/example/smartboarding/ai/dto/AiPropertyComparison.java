package com.example.smartboarding.ai.dto;

import java.util.List;

public record AiPropertyComparison(
		String status,
		String requestedPropertyA,
		String requestedPropertyB,
		AiComparedProperty propertyA,
		AiComparedProperty propertyB,
		List<String> missingProperties,
		List<String> ambiguousProperties,
		List<AiComparisonFactor> factors,
		String summary,
		String recommendation) {
}

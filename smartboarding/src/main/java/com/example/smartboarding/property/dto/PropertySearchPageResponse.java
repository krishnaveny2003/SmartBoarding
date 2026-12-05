package com.example.smartboarding.property.dto;

import java.util.List;

public record PropertySearchPageResponse(
		List<PropertyResponse> content,
		int page,
		int size,
		long totalElements,
		int totalPages,
		boolean first,
		boolean last) {
}

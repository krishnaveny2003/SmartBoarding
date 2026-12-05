package com.example.smartboarding.comparison.dto;

import jakarta.validation.constraints.NotBlank;

public record AddComparisonRequest(@NotBlank String propertyId) {
}

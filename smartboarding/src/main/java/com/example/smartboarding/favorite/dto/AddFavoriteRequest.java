package com.example.smartboarding.favorite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddFavoriteRequest(
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String propertyId) {
}

package com.example.smartboarding.favorite.dto;

import jakarta.validation.constraints.NotBlank;

public record AddFavoriteRequest(@NotBlank String propertyId) {
}

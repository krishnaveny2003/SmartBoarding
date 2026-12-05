package com.example.smartboarding.property.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;

public record PropertyImageOrderRequest(@NotEmpty List<String> imageIds) {
}

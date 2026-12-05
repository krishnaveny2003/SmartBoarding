package com.example.smartboarding.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminStatusRequest(
		@NotBlank String status,
		@Size(max = 500) String reason) {
}

package com.example.smartboarding.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AdminStatusRequest(
		@NotBlank @Size(max = 24)
		@Pattern(regexp = "(?i)^(ACTIVE|SUSPENDED|HIDDEN|INACTIVE)$",
				message = "Status must be Active, Suspended, Hidden, or Inactive.")
		String status,
		@Size(max = 500) String reason,
		@Min(1) @Max(3650) Integer suspensionDays) {
	public AdminStatusRequest(String status, String reason) {
		this(status, reason, null);
	}
}

package com.example.smartboarding.complaint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateComplaintRequest(
		@NotBlank @Size(max = 40) String category,
		@Size(max = 120) String targetName,
		@Size(max = 24) @Pattern(regexp = "(?i)^(?:\\s*|[a-f0-9]{24})$") String targetId,
		@NotBlank @Size(max = 160) String title,
		@NotBlank @Size(max = 3000) String description) {
}

package com.example.smartboarding.complaint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ComplaintActionRequest(
		@Size(max = 3000) String notes,
		@Size(max = 500) String reason,
		@Size(max = 30) String status,
		Boolean resolved,
		@NotBlank(message = "An action is required.") @Size(max = 30) String action) {
	public ComplaintActionRequest(String notes, String reason, String status, Boolean resolved) {
		this(notes, reason, status, resolved, null);
	}
}

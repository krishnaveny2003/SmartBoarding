package com.example.smartboarding.complaint.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ComplaintFeedbackRequest(
		@NotNull Boolean resolved,
		@Size(max = 3000) String notes) {
}

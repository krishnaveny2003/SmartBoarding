package com.example.smartboarding.complaint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateComplaintStatusRequest(
		@NotBlank @Size(max = 30) String status,
		@Size(max = 3000) String resolutionNotes) {
}

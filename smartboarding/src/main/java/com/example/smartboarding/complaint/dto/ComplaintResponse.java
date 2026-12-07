package com.example.smartboarding.complaint.dto;

import java.time.Instant;
import java.util.List;

public record ComplaintResponse(
		String id,
		String complaintNumber,
		String category,
		String targetName,
		String ownerName,
		String submittedBy,
		String studentEmail,
		String title,
		String description,
		String status,
		String resolutionNotes,
		Instant submittedAt,
		Instant resolvedAt,
		String investigationNotes,
		String adminRemarks,
		String studentResolutionFeedback,
		List<ComplaintEvidenceResponse> evidence,
		List<ComplaintStatusHistoryResponse> statusHistory) {
}

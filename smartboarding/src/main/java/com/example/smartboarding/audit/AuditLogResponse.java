package com.example.smartboarding.audit;

import java.time.Instant;

public record AuditLogResponse(
		String id,
		String actor,
		String action,
		String target,
		String details,
		String reason,
		String oldStatus,
		String newStatus,
		Instant timestamp) {

	public static AuditLogResponse from(AuditLog log) {
		var details = log.getDetails() == null ? "" : log.getDetails();
		if (log.getOldStatus() != null || log.getNewStatus() != null) {
			details += " Status: " + log.getOldStatus() + " -> " + log.getNewStatus() + ".";
		}
		if (log.getReason() != null && !log.getReason().isBlank()) {
			details += " Reason: " + log.getReason();
		}
		return new AuditLogResponse(
				log.getId(),
				log.getActorName() == null ? "System" : log.getActorName(),
				log.getAction(),
				log.getTarget() == null ? "" : log.getTarget(),
				details,
				log.getReason() == null ? "" : log.getReason(),
				log.getOldStatus(),
				log.getNewStatus(),
				log.getTimestamp());
	}
}

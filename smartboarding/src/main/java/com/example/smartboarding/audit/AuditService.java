package com.example.smartboarding.audit;

import java.time.Instant;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.example.smartboarding.user.User;

@Service
public class AuditService {
	private final AuditLogRepository auditLogRepository;

	public AuditService(AuditLogRepository auditLogRepository) {
		this.auditLogRepository = auditLogRepository;
	}

	public void recordAdminAction(
			User administrator,
			User targetUser,
			String action,
			String details,
			String reason,
			String oldStatus,
			String newStatus) {
		var log = new AuditLog();
		log.setActorId(new ObjectId(administrator.getId()));
		log.setActorName(administrator.getFullName());
		log.setTargetId(new ObjectId(targetUser.getId()));
		log.setTarget(targetUser.getFullName() + " (ID: " + targetUser.getId() + ")");
		log.setAction(action);
		log.setDetails(details);
		log.setReason(reason);
		log.setOldStatus(oldStatus);
		log.setNewStatus(newStatus);
		log.setTimestamp(Instant.now());
		auditLogRepository.save(log);
	}

	public void recordAuthenticationEvent(User user, String action, String details) {
		var log = new AuditLog();
		if (user != null) {
			log.setActorId(new ObjectId(user.getId()));
			log.setActorName(user.getFullName());
		}
		log.setAction(action);
		log.setDetails(details);
		log.setTimestamp(Instant.now());
		auditLogRepository.save(log);
	}

	public List<AuditLogResponse> listRecent() {
		return auditLogRepository.findAllByOrderByTimestampDesc(PageRequest.of(0, 500))
				.stream().map(AuditLogResponse::from).toList();
	}
}

package com.example.smartboarding.audit;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLog, String> {
	List<AuditLog> findAllByOrderByTimestampDesc(Pageable pageable);
}

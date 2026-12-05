package com.example.smartboarding.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.auth.dto.AdminProvisioningRequest;
import com.example.smartboarding.auth.dto.UserResponse;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@Service
public class AdminProvisioningService {
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuditService auditService;
	private final String provisioningKey;

	public AdminProvisioningService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AuditService auditService,
			@Value("${app.admin.provisioning-key:}") String provisioningKey) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.auditService = auditService;
		this.provisioningKey = provisioningKey;
	}

	public UserResponse provision(String suppliedKey, AdminProvisioningRequest request) {
		if (!isAuthorized(suppliedKey)) {
			throw new AccessDeniedException("Administrator provisioning is not authorized.");
		}
		var email = request.email().trim().toLowerCase(Locale.ROOT);
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new EmailAlreadyRegisteredException();
		}
		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalArgumentException("Password exceeds the supported length.");
		}

		var now = Instant.now();
		var administrator = new User();
		administrator.setFullName(request.fullName().trim());
		administrator.setEmail(email);
		administrator.setPassword(passwordEncoder.encode(request.password()));
		administrator.setPhone(request.phone().trim());
		administrator.setRole(UserRole.ADMIN);
		administrator.setStatus(UserStatus.ACTIVE);
		administrator.setEmailVerified(true);
		administrator.setEmailVerifiedAt(now);
		administrator.setCreatedAt(now);
		administrator.setUpdatedAt(now);
		try {
			administrator = userRepository.save(administrator);
		} catch (DuplicateKeyException exception) {
			throw new EmailAlreadyRegisteredException();
		}
		auditService.recordAuthenticationEvent(administrator, "ADMIN_PROVISIONED", "Administrator account provisioned.");
		return UserResponse.from(administrator);
	}

	private boolean isAuthorized(String suppliedKey) {
		return provisioningKey != null
				&& provisioningKey.length() >= 32
				&& suppliedKey != null
				&& MessageDigest.isEqual(
						provisioningKey.getBytes(StandardCharsets.UTF_8),
						suppliedKey.getBytes(StandardCharsets.UTF_8));
	}
}

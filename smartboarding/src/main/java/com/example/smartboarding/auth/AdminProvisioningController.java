package com.example.smartboarding.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.auth.dto.AdminProvisioningRequest;
import com.example.smartboarding.common.ApiResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AdminProvisioningController {
	private final AdminProvisioningService provisioningService;

	public AdminProvisioningController(AdminProvisioningService provisioningService) {
		this.provisioningService = provisioningService;
	}

	@PostMapping("/admin-provision")
	public ResponseEntity<ApiResponse<?>> provisionAdmin(
			@RequestHeader(name = "X-Admin-Provisioning-Key", required = false) String provisioningKey,
			@Valid @RequestBody AdminProvisioningRequest request) {
		var user = provisioningService.provision(provisioningKey, request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success("Administrator account provisioned. Sign in through the standard login endpoint.", user));
	}
}

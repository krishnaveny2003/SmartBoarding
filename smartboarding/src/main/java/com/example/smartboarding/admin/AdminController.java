package com.example.smartboarding.admin;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.admin.dto.AdminStatusRequest;
import com.example.smartboarding.admin.dto.PropertyRejectionRequest;
import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.auth.dto.UserResponse;
import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserRole;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/admin")
public class AdminController {
	private final AdminService adminService;
	private final AdminPropertyService adminPropertyService;
	private final AuditService auditService;

	public AdminController(
			AdminService adminService,
			AdminPropertyService adminPropertyService,
			AuditService auditService) {
		this.adminService = adminService;
		this.adminPropertyService = adminPropertyService;
		this.auditService = auditService;
	}

	@GetMapping("/metrics")
	public ResponseEntity<ApiResponse<?>> getMetrics() {
		return ResponseEntity.ok(ApiResponse.success("Dashboard metrics retrieved", adminService.getDashboardMetrics()));
	}

	@GetMapping("/students")
	public ResponseEntity<ApiResponse<?>> getStudents(
			@RequestParam(name = "search", defaultValue = "") String search,
			@RequestParam(name = "status", defaultValue = "All") String status) {
		return ResponseEntity.ok(ApiResponse.success("Students retrieved", adminService.findStudents(search, status)));
	}

	@GetMapping("/owners")
	public ResponseEntity<ApiResponse<?>> getOwners(
			@RequestParam(name = "search", defaultValue = "") String search,
			@RequestParam(name = "status", defaultValue = "All") String status) {
		return ResponseEntity.ok(ApiResponse.success("Owners retrieved", adminService.findOwners(search, status)));
	}

	@GetMapping("/users")
	public ResponseEntity<ApiResponse<?>> searchUsers(
			@RequestParam(name = "role", defaultValue = "All") String role,
			@RequestParam(name = "status", defaultValue = "All") String status,
			@RequestParam(name = "search", defaultValue = "") String search) {
		return ResponseEntity.ok(ApiResponse.success(
				"Users retrieved", adminService.searchUsers(role, status, search)));
	}

	@GetMapping("/users/recent")
	public ResponseEntity<ApiResponse<?>> recentUsers(
			@RequestParam(name = "limit", defaultValue = "10") int limit) {
		return ResponseEntity.ok(ApiResponse.success(
				"Recent registrations retrieved", adminService.recentRegistrations(limit)));
	}

	@GetMapping("/users/{userId}")
	public ResponseEntity<ApiResponse<?>> getUser(@PathVariable("userId") String userId) {
		return ResponseEntity.ok(ApiResponse.success("User retrieved", adminService.getUserDetails(userId)));
	}

	@GetMapping("/properties")
	public ResponseEntity<ApiResponse<?>> getProperties(
			@RequestParam(name = "moderationStatus", defaultValue = "All") String moderationStatus,
			@RequestParam(name = "listingStatus", defaultValue = "All") String listingStatus,
			@RequestParam(name = "search", defaultValue = "") String search) {
		return ResponseEntity.ok(ApiResponse.success(
				"Properties retrieved",
				adminPropertyService.findProperties(moderationStatus, listingStatus, search)));
	}

	@GetMapping("/properties/{propertyId}")
	public ResponseEntity<ApiResponse<?>> getProperty(
			@PathVariable("propertyId") String propertyId,
			@AuthenticationPrincipal UserPrincipal administrator) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property retrieved", adminPropertyService.getProperty(propertyId, administrator)));
	}

	@PostMapping("/properties/{propertyId}/approve")
	public ResponseEntity<ApiResponse<?>> approveProperty(
			@PathVariable("propertyId") String propertyId,
			@AuthenticationPrincipal UserPrincipal administrator) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property approved", adminPropertyService.approveProperty(propertyId, administrator)));
	}

	@PostMapping("/properties/{propertyId}/reject")
	public ResponseEntity<ApiResponse<?>> rejectProperty(
			@PathVariable("propertyId") String propertyId,
			@Valid @RequestBody PropertyRejectionRequest request,
			@AuthenticationPrincipal UserPrincipal administrator) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property rejected",
				adminPropertyService.rejectProperty(propertyId, request.reason(), administrator)));
	}

	@PutMapping("/properties/{propertyId}/status")
	public ResponseEntity<ApiResponse<?>> updatePropertyListingStatus(
			@PathVariable("propertyId") String propertyId,
			@Valid @RequestBody AdminStatusRequest request,
			@AuthenticationPrincipal UserPrincipal administrator) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property listing status updated",
				adminPropertyService.updateListingStatus(propertyId, request, administrator)));
	}

	@PutMapping("/students/{userId}/status")
	public ResponseEntity<ApiResponse<?>> updateStudentStatus(
			@PathVariable("userId") String userId,
			@Valid @RequestBody AdminStatusRequest request,
			@AuthenticationPrincipal UserPrincipal administrator) {
		return updateStatus(userId, request, administrator, UserRole.STUDENT);
	}

	@PutMapping("/owners/{userId}/status")
	public ResponseEntity<ApiResponse<?>> updateOwnerStatus(
			@PathVariable("userId") String userId,
			@Valid @RequestBody AdminStatusRequest request,
			@AuthenticationPrincipal UserPrincipal administrator) {
		return updateStatus(userId, request, administrator, UserRole.OWNER);
	}

	@PutMapping("/users/{userId}/status")
	public ResponseEntity<ApiResponse<?>> updateUserStatus(
			@PathVariable("userId") String userId,
			@Valid @RequestBody AdminStatusRequest request,
			@AuthenticationPrincipal UserPrincipal administrator) {
		return updateStatus(userId, request, administrator, null);
	}

	@GetMapping("/audit-logs")
	public ResponseEntity<ApiResponse<List<?>>> getAuditLogs() {
		return ResponseEntity.ok(ApiResponse.success("Audit logs retrieved", auditService.listRecent()));
	}

	private ResponseEntity<ApiResponse<?>> updateStatus(
			String userId,
			AdminStatusRequest request,
			UserPrincipal administrator,
			UserRole expectedRole) {
		var updated = adminService.changeStatus(userId, request, administrator, expectedRole);
		return ResponseEntity.ok(ApiResponse.success("Account status updated", UserResponse.from(updated)));
	}
}

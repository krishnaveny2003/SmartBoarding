package com.example.smartboarding.notification;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
	private final NotificationService service;

	public NotificationController(NotificationService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<NotificationRecordResponse>>> list(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Notifications retrieved", service.list(principal, false)));
	}

	@GetMapping("/unread")
	public ResponseEntity<ApiResponse<List<NotificationRecordResponse>>> unread(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Unread notifications retrieved", service.list(principal, true)));
	}

	@PutMapping("/{notificationId}/read")
	public ResponseEntity<ApiResponse<Void>> markRead(
			@PathVariable("notificationId") String notificationId,
			@AuthenticationPrincipal UserPrincipal principal) {
		service.markRead(notificationId, principal);
		return ResponseEntity.ok(ApiResponse.success("Notification marked as read", null));
	}

	@PutMapping("/read-all")
	public ResponseEntity<ApiResponse<Void>> markAllRead(
			@AuthenticationPrincipal UserPrincipal principal) {
		service.markAllRead(principal);
		return ResponseEntity.ok(ApiResponse.success("Notifications marked as read", null));
	}

	@DeleteMapping("/{notificationId}")
	public ResponseEntity<Void> delete(
			@PathVariable("notificationId") String notificationId,
			@AuthenticationPrincipal UserPrincipal principal) {
		service.delete(notificationId, principal);
		return ResponseEntity.noContent().build();
	}
}

package com.example.smartboarding.user;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.dto.ProfileUpdateRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/users/me")
public class UserController {
	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<?>> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Profile retrieved", userService.getProfile(principal.getUser().getId())));
	}

	@PatchMapping
	public ResponseEntity<ApiResponse<?>> updateProfile(
			@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody ProfileUpdateRequest request) {
		return ResponseEntity.ok(ApiResponse.success(
				"Profile updated", userService.updateProfile(principal.getUser().getId(), request)));
	}
}

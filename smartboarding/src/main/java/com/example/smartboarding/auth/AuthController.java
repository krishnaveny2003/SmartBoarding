package com.example.smartboarding.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.auth.dto.LoginRequest;
import com.example.smartboarding.auth.dto.EmailRequest;
import com.example.smartboarding.auth.dto.OwnerRegistrationRequest;
import com.example.smartboarding.auth.dto.RefreshTokenRequest;
import com.example.smartboarding.auth.dto.ResetPasswordRequest;
import com.example.smartboarding.auth.dto.StudentRegistrationRequest;
import com.example.smartboarding.auth.dto.VerifyOtpRequest;
import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {
	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register/student")
	public ResponseEntity<ApiResponse<?>> registerStudent(
			@Valid @RequestBody StudentRegistrationRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Registration received. Verify your email before logging in.",
				authService.registerStudent(request)));
	}

	@PostMapping("/register/owner")
	public ResponseEntity<ApiResponse<?>> registerOwner(
			@Valid @RequestBody OwnerRegistrationRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Registration received. Verify your email before logging in.",
				authService.registerOwner(request)));
	}

	@PostMapping("/login")
	public ResponseEntity<ApiResponse<?>> login(@Valid @RequestBody LoginRequest request) {
		return ResponseEntity.ok(ApiResponse.success("Login successful", authService.login(request)));
	}

	@PostMapping("/verify-otp")
	public ResponseEntity<ApiResponse<?>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
		var result = authService.verifyEmail(request);
		return ResponseEntity.ok(ApiResponse.success(
				result.paymentRequired() ? "Email verified; registration payment is required."
						: "Email verified successfully",
				result));
	}

	@PostMapping("/resend-otp")
	public ResponseEntity<ApiResponse<Void>> resendOtp(@Valid @RequestBody EmailRequest request) {
		authService.resendEmailVerification(request);
		return ResponseEntity.ok(ApiResponse.success(
				"If the account is eligible, a verification code has been sent.", null));
	}

	@PostMapping("/forgot-password")
	public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody EmailRequest request) {
		authService.requestPasswordReset(request);
		return ResponseEntity.ok(ApiResponse.success(
				"If the account is eligible, password-reset instructions have been sent.", null));
	}

	@PostMapping("/reset-password")
	public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
		authService.resetPassword(request);
		return ResponseEntity.ok(ApiResponse.success("Password updated successfully.", null));
	}

	@PostMapping("/refresh")
	public ResponseEntity<ApiResponse<?>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
		return ResponseEntity.ok(ApiResponse.success("Session refreshed", authService.refresh(request.refreshToken())));
	}

	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout(
			@RequestHeader("Authorization") String authorizationHeader,
			@Valid @RequestBody(required = false) RefreshTokenRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		authService.logout(authorizationHeader, request == null ? null : request.refreshToken(), principal);
		return ResponseEntity.ok(ApiResponse.success("Logged out successfully", null));
	}

	@PostMapping("/admin-clearance")
	public ResponseEntity<ApiResponse<Void>> adminClearance() {
		throw new AccessDeniedException("Administrator accounts require controlled provisioning.");
	}
}

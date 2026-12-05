package com.example.smartboarding.auth.dto;

public record EmailVerificationResponse(
		AuthSessionResponse session,
		boolean paymentRequired) {
}

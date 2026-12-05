package com.example.smartboarding.verification;

public class VerificationConflictException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public VerificationConflictException(String message) {
		super(message);
	}
}

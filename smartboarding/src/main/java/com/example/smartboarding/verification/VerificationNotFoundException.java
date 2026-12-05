package com.example.smartboarding.verification;

public class VerificationNotFoundException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public VerificationNotFoundException() {
		super("Verification record or document not found.");
	}
}

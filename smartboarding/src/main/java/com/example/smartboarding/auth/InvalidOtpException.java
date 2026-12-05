package com.example.smartboarding.auth;

public class InvalidOtpException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public InvalidOtpException() {
		super("The verification code is invalid or expired.");
	}
}

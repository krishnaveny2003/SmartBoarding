package com.example.smartboarding.auth;

public class OtpRateLimitException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public OtpRateLimitException() {
		super("Please wait before requesting another code.");
	}
}

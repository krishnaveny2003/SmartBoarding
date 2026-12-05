package com.example.smartboarding.auth;

public class InvalidRefreshTokenException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public InvalidRefreshTokenException() {
		super("The refresh token is invalid or expired.");
	}
}

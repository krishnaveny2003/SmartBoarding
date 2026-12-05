package com.example.smartboarding.auth;

public class EmailDeliveryException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public EmailDeliveryException(String message) {
		super(message);
	}
}

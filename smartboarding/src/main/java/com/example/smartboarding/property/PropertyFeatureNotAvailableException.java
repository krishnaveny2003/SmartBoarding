package com.example.smartboarding.property;

public class PropertyFeatureNotAvailableException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public PropertyFeatureNotAvailableException(String message) {
		super(message);
	}
}

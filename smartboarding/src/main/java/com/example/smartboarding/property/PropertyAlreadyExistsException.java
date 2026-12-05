package com.example.smartboarding.property;

public class PropertyAlreadyExistsException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public PropertyAlreadyExistsException() {
		super("Each owner account can manage only one boarding property.");
	}
}

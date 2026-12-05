package com.example.smartboarding.storage;

public class SupabaseStorageException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public SupabaseStorageException(String message) {
		super(message);
	}

	public SupabaseStorageException(String message, Throwable cause) {
		super(message, cause);
	}
}

package com.example.smartboarding.review;

public class ReviewConflictException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public ReviewConflictException(String message) {
		super(message);
	}
}

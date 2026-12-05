package com.example.smartboarding.room;

public class RoomConflictException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public RoomConflictException(String message) {
		super(message);
	}
}

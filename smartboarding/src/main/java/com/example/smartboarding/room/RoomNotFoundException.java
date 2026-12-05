package com.example.smartboarding.room;

public class RoomNotFoundException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public RoomNotFoundException() {
		super("Room not found");
	}
}

package com.example.smartboarding.booking;

public enum BookingStatus {
	PENDING,
	CONFIRMED,
	REJECTED,
	CHECKED_IN,
	COMPLETED,
	CANCELLED;

	public boolean canTransitionTo(BookingStatus next) {
		return switch (this) {
			case PENDING -> next == CONFIRMED || next == REJECTED || next == CANCELLED;
			case CONFIRMED -> next == CHECKED_IN || next == CANCELLED;
			case CHECKED_IN -> next == COMPLETED;
			default -> false;
		};
	}

	public String toFrontend() {
		return switch (this) {
			case PENDING -> "Requested";
			case CONFIRMED -> "Confirmed";
			case REJECTED -> "Rejected";
			case CHECKED_IN -> "Checked In";
			case COMPLETED -> "Completed";
			case CANCELLED -> "Cancelled";
		};
	}
}

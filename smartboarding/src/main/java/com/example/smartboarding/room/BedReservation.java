package com.example.smartboarding.room;

import java.time.Instant;
import java.time.LocalDate;

public class BedReservation {
	private String bedId;
	private String bookingId;
	private LocalDate moveInDate;
	private LocalDate moveOutDate;
	private Instant expiresAt;

	public String getBedId() { return bedId; }
	public void setBedId(String bedId) { this.bedId = bedId; }
	public String getBookingId() { return bookingId; }
	public void setBookingId(String bookingId) { this.bookingId = bookingId; }
	public LocalDate getMoveInDate() { return moveInDate; }
	public void setMoveInDate(LocalDate moveInDate) { this.moveInDate = moveInDate; }
	public LocalDate getMoveOutDate() { return moveOutDate; }
	public void setMoveOutDate(LocalDate moveOutDate) { this.moveOutDate = moveOutDate; }
	public Instant getExpiresAt() { return expiresAt; }
	public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
}

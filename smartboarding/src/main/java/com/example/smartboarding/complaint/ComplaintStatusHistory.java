package com.example.smartboarding.complaint;

import java.time.Instant;

public class ComplaintStatusHistory {
	private ComplaintStatus status;
	private String actorRole;
	private String actorName;
	private String notes;
	private Instant changedAt;

	public ComplaintStatusHistory() {}

	public ComplaintStatusHistory(ComplaintStatus status, String actorRole, String actorName, String notes, Instant changedAt) {
		this.status = status;
		this.actorRole = actorRole;
		this.actorName = actorName;
		this.notes = notes;
		this.changedAt = changedAt;
	}

	public ComplaintStatus getStatus() { return status; }
	public void setStatus(ComplaintStatus status) { this.status = status; }
	public String getActorRole() { return actorRole; }
	public void setActorRole(String actorRole) { this.actorRole = actorRole; }
	public String getActorName() { return actorName; }
	public void setActorName(String actorName) { this.actorName = actorName; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
	public Instant getChangedAt() { return changedAt; }
	public void setChangedAt(Instant changedAt) { this.changedAt = changedAt; }
}

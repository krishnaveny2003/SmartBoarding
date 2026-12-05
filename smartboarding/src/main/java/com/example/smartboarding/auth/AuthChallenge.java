package com.example.smartboarding.auth;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "auth_challenges")
@CompoundIndexes({
		@CompoundIndex(name = "email_purpose_unique", def = "{'email': 1, 'purpose': 1}", unique = true)
})
public class AuthChallenge {
	@Id
	private String id;
	private String email;
	private OtpPurpose purpose;
	private String codeHash;
	private Instant createdAt;
	private Instant lastSentAt;
	@Indexed(name = "auth_challenge_expiry", expireAfter = "0s")
	private Instant expiresAt;
	private int attempts;
	private int resendCount;
	@Version
	private Long version;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public OtpPurpose getPurpose() {
		return purpose;
	}

	public void setPurpose(OtpPurpose purpose) {
		this.purpose = purpose;
	}

	public String getCodeHash() {
		return codeHash;
	}

	public void setCodeHash(String codeHash) {
		this.codeHash = codeHash;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getLastSentAt() {
		return lastSentAt;
	}

	public void setLastSentAt(Instant lastSentAt) {
		this.lastSentAt = lastSentAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(Instant expiresAt) {
		this.expiresAt = expiresAt;
	}

	public int getAttempts() {
		return attempts;
	}

	public void setAttempts(int attempts) {
		this.attempts = attempts;
	}

	public int getResendCount() {
		return resendCount;
	}

	public void setResendCount(int resendCount) {
		this.resendCount = resendCount;
	}
}

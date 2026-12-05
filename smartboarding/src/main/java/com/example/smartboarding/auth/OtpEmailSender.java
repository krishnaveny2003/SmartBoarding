package com.example.smartboarding.auth;

public interface OtpEmailSender {
	void send(String recipient, String code, OtpPurpose purpose);
}

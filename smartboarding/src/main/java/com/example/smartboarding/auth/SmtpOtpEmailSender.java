package com.example.smartboarding.auth;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SmtpOtpEmailSender implements OtpEmailSender {
	private static final Logger logger = LoggerFactory.getLogger(SmtpOtpEmailSender.class);

	private final ObjectProvider<JavaMailSender> mailSenderProvider;
	private final String smtpHost;
	private final String username;
	private final String password;
	private final String fromAddress;

	public SmtpOtpEmailSender(
			ObjectProvider<JavaMailSender> mailSenderProvider,
			@Value("${spring.mail.host:}") String smtpHost,
			@Value("${spring.mail.username:}") String username,
			@Value("${spring.mail.password:}") String password,
			@Value("${app.mail.from:}") String fromAddress) {
		this.mailSenderProvider = mailSenderProvider;
		this.smtpHost = smtpHost;
		this.username = username;
		this.password = password;
		this.fromAddress = fromAddress;
	}

	@Override
	public void send(String recipient, String code, OtpPurpose purpose) {
		var mailSender = mailSenderProvider.getIfAvailable();
		if (mailSender == null || smtpHost.isBlank() || username.isBlank()
				|| password.isBlank() || fromAddress.isBlank()) {
			throw new EmailDeliveryException(
					"Email delivery is not configured. Set MAIL_HOST, MAIL_USERNAME, MAIL_PASSWORD, and MAIL_FROM.");
		}

		var message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(recipient);
		message.setSubject(purpose == OtpPurpose.EMAIL_VERIFICATION
				? "Verify your Smart Boarding account"
				: "Smart Boarding password reset");
		message.setText("Your verification code is " + code + ". It expires shortly. If you did not request this, ignore this email.");
		try {
			mailSender.send(message);
		} catch (MailException exception) {
			logger.warn("OTP email delivery failed ({})",
					exception.getMostSpecificCause().getClass().getSimpleName());
			throw new EmailDeliveryException("Unable to deliver the verification email.");
		}
	}
}

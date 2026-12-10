package com.example.smartboarding.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {
	private boolean enabled = true;
	private int maxEntries = 50_000;
	private long cleanupIntervalSeconds = 60;
	private List<String> trustedProxies = new ArrayList<>();
	private Policy login = new Policy(5, 1, 0);
	private Policy register = new Policy(3, 1, 0);
	private Policy otpResend = new Policy(3, 5, 0);
	private Policy otpVerify = new Policy(5, 5, 0);
	private Policy passwordRecovery = new Policy(3, 5, 0);
	private Policy search = new Policy(60, 1, 0);
	private Policy booking = new Policy(10, 1, 0);
	private Policy ai = new Policy(10, 1, 0);
	private Policy general = new Policy(120, 1, 0);

	public boolean isEnabled() { return enabled; }
	public void setEnabled(boolean enabled) { this.enabled = enabled; }
	public int getMaxEntries() { return maxEntries; }
	public void setMaxEntries(int maxEntries) { this.maxEntries = maxEntries; }
	public long getCleanupIntervalSeconds() { return cleanupIntervalSeconds; }
	public void setCleanupIntervalSeconds(long cleanupIntervalSeconds) { this.cleanupIntervalSeconds = cleanupIntervalSeconds; }
	public List<String> getTrustedProxies() { return trustedProxies; }
	public void setTrustedProxies(List<String> trustedProxies) { this.trustedProxies = trustedProxies; }
	public Policy getLogin() { return login; }
	public void setLogin(Policy login) { this.login = login; }
	public Policy getRegister() { return register; }
	public void setRegister(Policy register) { this.register = register; }
	public Policy getOtpResend() { return otpResend; }
	public void setOtpResend(Policy otpResend) { this.otpResend = otpResend; }
	public Policy getOtpVerify() { return otpVerify; }
	public void setOtpVerify(Policy otpVerify) { this.otpVerify = otpVerify; }
	public Policy getPasswordRecovery() { return passwordRecovery; }
	public void setPasswordRecovery(Policy passwordRecovery) { this.passwordRecovery = passwordRecovery; }
	public Policy getSearch() { return search; }
	public void setSearch(Policy search) { this.search = search; }
	public Policy getBooking() { return booking; }
	public void setBooking(Policy booking) { this.booking = booking; }
	public Policy getAi() { return ai; }
	public void setAi(Policy ai) { this.ai = ai; }
	public Policy getGeneral() { return general; }
	public void setGeneral(Policy general) { this.general = general; }

	public static class Policy {
		private int capacity;
		private int refillMinutes;
		private int refillSeconds;

		public Policy() {}
		public Policy(int capacity, int refillMinutes, int refillSeconds) {
			this.capacity = capacity;
			this.refillMinutes = refillMinutes;
			this.refillSeconds = refillSeconds;
		}
		public int getCapacity() { return capacity; }
		public void setCapacity(int capacity) { this.capacity = capacity; }
		public int getRefillMinutes() { return refillMinutes; }
		public void setRefillMinutes(int refillMinutes) { this.refillMinutes = refillMinutes; }
		public int getRefillSeconds() { return refillSeconds; }
		public void setRefillSeconds(int refillSeconds) { this.refillSeconds = refillSeconds; }
	}
}

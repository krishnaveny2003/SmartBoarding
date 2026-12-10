package com.example.smartboarding.security;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.smartboarding.config.RateLimitProperties;

import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
	private final RateLimitService rateLimitService;
	private final RateLimitProperties properties;
	private final ObjectMapper objectMapper;
	private final List<TrustedProxy> trustedProxies;

	public RateLimitFilter(
			RateLimitService rateLimitService,
			RateLimitProperties properties,
			ObjectMapper objectMapper) {
		this.rateLimitService = rateLimitService;
		this.properties = properties;
		this.objectMapper = objectMapper;
		this.trustedProxies = parseTrustedProxies(properties.getTrustedProxies());
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return "OPTIONS".equalsIgnoreCase(request.getMethod()) || !properties.isEnabled();
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String uri = request.getRequestURI();
		String contextPath = request.getContextPath();
		String path = contextPath.isEmpty() ? uri : uri.substring(contextPath.length());

		PolicyMatch policy = resolvePolicy(path, request.getMethod());
		if (policy == null) {
			filterChain.doFilter(request, response);
			return;
		}

		String identity = resolveIdentity(request, policy.userBased);
		ConsumptionProbe probe = rateLimitService.tryConsume(policy.category, identity);
		if (probe != null && !probe.isConsumed()) {
			long retryAfterSeconds = Math.max(1,
					(probe.getNanosToWaitForRefill() + 999_999_999L) / 1_000_000_000L);
			writeTooManyRequests(response, retryAfterSeconds);
			return;
		}
		filterChain.doFilter(request, response);
	}

	private PolicyMatch resolvePolicy(String path, String method) {
		if ("POST".equals(method) && "/auth/login".equals(path)) {
			return new PolicyMatch(RateLimitService.Category.LOGIN, false);
		}
		if ("POST".equals(method) && "/auth/register/student".equals(path)) {
			return new PolicyMatch(RateLimitService.Category.STUDENT_REGISTRATION, false);
		}
		if ("POST".equals(method) && "/auth/register/owner".equals(path)) {
			return new PolicyMatch(RateLimitService.Category.OWNER_REGISTRATION, false);
		}
		if ("POST".equals(method) && "/auth/resend-otp".equals(path)) {
			return new PolicyMatch(RateLimitService.Category.OTP_RESEND, false);
		}
		if ("POST".equals(method) && "/auth/verify-otp".equals(path)) {
			return new PolicyMatch(RateLimitService.Category.OTP_VERIFY, false);
		}
		if ("POST".equals(method) && ("/auth/forgot-password".equals(path) || "/auth/reset-password".equals(path))) {
			return new PolicyMatch(RateLimitService.Category.PASSWORD_RECOVERY, false);
		}
		if ("GET".equals(method) && ("/properties".equals(path) || "/properties/search".equals(path))) {
			return new PolicyMatch(RateLimitService.Category.SEARCH, false);
		}
		if ("POST".equals(method) && "/bookings".equals(path)) {
			return new PolicyMatch(RateLimitService.Category.BOOKING, true);
		}
		if ("POST".equals(method) && "/ai/chat".equals(path)) {
			return new PolicyMatch(RateLimitService.Category.AI, true);
		}
		return new PolicyMatch(RateLimitService.Category.GENERAL, false);
	}

	private String resolveIdentity(HttpServletRequest request, boolean userBased) {
		if (userBased) {
			var authentication = SecurityContextHolder.getContext().getAuthentication();
			if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal
					&& principal.getUser().getId() != null) {
				return "user:" + principal.getUser().getId();
			}
		}
		return "ip:" + resolveClientIp(request);
	}

	private String resolveClientIp(HttpServletRequest request) {
		String remote = request.getRemoteAddr();
		if (remote == null || remote.isBlank() || !isTrustedProxy(remote)) {
			return normalizeIp(remote);
		}
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded == null || forwarded.isBlank()) {
			return normalizeIp(remote);
		}
		String candidate = forwarded.split(",")[0].trim();
		return candidate.isEmpty() ? normalizeIp(remote) : normalizeIp(candidate);
	}

	private boolean isTrustedProxy(String address) {
		for (TrustedProxy proxy : trustedProxies) {
			if (proxy.contains(address)) {
				return true;
			}
		}
		return false;
	}

	private static String normalizeIp(String address) {
		try {
			return InetAddress.getByName(address).getHostAddress();
		} catch (UnknownHostException exception) {
			return "unknown";
		}
	}

	private static List<TrustedProxy> parseTrustedProxies(List<String> entries) {
		List<TrustedProxy> proxies = new ArrayList<>();
		if (entries == null) {
			return proxies;
		}
		for (String entry : entries) {
			try {
				String value = entry.trim();
				if (value.isEmpty()) continue;
				String[] parts = value.split("/", 2);
				byte[] address = InetAddress.getByName(parts[0].trim()).getAddress();
				int prefix = parts.length == 2 ? Integer.parseInt(parts[1]) : address.length * 8;
				proxies.add(new TrustedProxy(address, prefix));
			} catch (Exception exception) {
				// Invalid proxy configuration is ignored; arbitrary forwarding headers remain untrusted.
			}
		}
		return proxies;
	}

	private void writeTooManyRequests(HttpServletResponse response, long retryAfterSeconds) throws IOException {
		response.setStatus(429);
		response.setHeader("Retry-After", Long.toString(retryAfterSeconds));
		response.setHeader("X-RateLimit-Status", "exceeded");
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		objectMapper.writeValue(response.getOutputStream(), new RateLimitError(
				429, "Too Many Requests",
				"Too many requests. Please try again later.", retryAfterSeconds));
	}

	private record PolicyMatch(RateLimitService.Category category, boolean userBased) {}
	private record RateLimitError(int status, String error, String message, long retryAfterSeconds) {}

	private record TrustedProxy(byte[] address, int prefix) {
		private boolean contains(String candidate) {
			try {
				byte[] candidateAddress = InetAddress.getByName(candidate).getAddress();
				if (candidateAddress.length != address.length) return false;
				int fullBytes = prefix / 8;
				int remainingBits = prefix % 8;
				for (int i = 0; i < fullBytes; i++) {
					if (candidateAddress[i] != address[i]) return false;
				}
				if (remainingBits == 0) return true;
				int mask = 0xff << (8 - remainingBits);
				return (candidateAddress[fullBytes] & mask) == (address[fullBytes] & mask);
			} catch (Exception exception) {
				return false;
			}
		}
	}
}

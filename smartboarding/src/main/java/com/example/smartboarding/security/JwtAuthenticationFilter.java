package com.example.smartboarding.security;

import java.io.IOException;
import java.util.Set;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.smartboarding.security.RevokedAccessTokenRepository;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
	private static final Set<String> PUBLIC_AUTH_PATHS = Set.of(
			"/auth/register/student",
			"/auth/register/owner",
			"/auth/login",
			"/auth/admin-clearance",
			"/auth/admin-provision",
			"/auth/verify-otp",
			"/auth/resend-otp",
			"/auth/forgot-password",
			"/auth/reset-password",
			"/auth/refresh",
			"/payments/webhook",
			"/payments/registration-checkout");

	private final JwtService jwtService;
	private final MongoUserDetailsService userDetailsService;
	private final RevokedAccessTokenRepository revokedAccessTokenRepository;
	private final AuthenticationEntryPoint authenticationEntryPoint;

	public JwtAuthenticationFilter(
			JwtService jwtService,
			MongoUserDetailsService userDetailsService,
			RevokedAccessTokenRepository revokedAccessTokenRepository,
			AuthenticationEntryPoint authenticationEntryPoint) {
		this.jwtService = jwtService;
		this.userDetailsService = userDetailsService;
		this.revokedAccessTokenRepository = revokedAccessTokenRepository;
		this.authenticationEntryPoint = authenticationEntryPoint;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		var contextPath = request.getContextPath();
		var requestPath = request.getRequestURI().substring(contextPath.length());
		return PUBLIC_AUTH_PATHS.contains(requestPath)
				|| requestPath.startsWith("/payments/registration-status/");
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		var authorizationHeader = request.getHeader("Authorization");
		if (authorizationHeader == null || authorizationHeader.isBlank()) {
			filterChain.doFilter(request, response);
			return;
		}
		if (!authorizationHeader.startsWith("Bearer ")) {
			reject(request, response);
			return;
		}

		try {
			var claims = jwtService.parseClaims(authorizationHeader.substring(7).trim());
			if (claims.getId() == null || revokedAccessTokenRepository.existsById(claims.getId())) {
				reject(request, response);
				return;
			}
			var userDetails = userDetailsService.loadUserByUsername(claims.getSubject());
			if (!userDetails.isEnabled() || !userDetails.isAccountNonLocked()) {
				reject(request, response);
				return;
			}
			var authentication = new UsernamePasswordAuthenticationToken(
					userDetails, null, userDetails.getAuthorities());
			authentication.setDetails(request.getRemoteAddr());
			SecurityContextHolder.getContext().setAuthentication(authentication);
		} catch (JwtException | IllegalArgumentException | org.springframework.security.core.userdetails.UsernameNotFoundException exception) {
			SecurityContextHolder.clearContext();
			reject(request, response);
			return;
		}

		filterChain.doFilter(request, response);
	}

	private void reject(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
		authenticationEntryPoint.commence(request, response, new BadCredentialsException("Invalid bearer token"));
	}
}

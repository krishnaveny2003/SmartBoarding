package com.example.smartboarding.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.example.smartboarding.common.ApiResponse;
import tools.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfiguration {
	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	AuthenticationEntryPoint authenticationEntryPoint(ObjectMapper objectMapper) {
		return (request, response, exception) -> writeError(
				objectMapper, response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
	}

	@Bean
	AccessDeniedHandler accessDeniedHandler(ObjectMapper objectMapper) {
		return (request, response, exception) -> writeError(
				objectMapper, response, HttpServletResponse.SC_FORBIDDEN, "Access denied");
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			JwtAuthenticationFilter jwtAuthenticationFilter,
			RateLimitFilter rateLimitFilter,
			AuthenticationEntryPoint authenticationEntryPoint,
			AccessDeniedHandler accessDeniedHandler) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.cors(cors -> {})
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(authenticationEntryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.POST,
								"/auth/register/student",
								"/auth/register/owner",
								"/auth/login",
								"/auth/admin-clearance",
								"/auth/admin-provision",
								"/auth/verify-otp",
								"/auth/resend-otp",
								"/auth/forgot-password",
								"/auth/reset-password",
								"/auth/refresh").permitAll()
						.requestMatchers(HttpMethod.GET, "/verification/queue").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/verification/*/review").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/verification/upload", "/verification/submit")
								.hasRole("OWNER")
						.requestMatchers(HttpMethod.GET, "/verification/owner/**", "/verification/files/**")
								.hasAnyRole("OWNER", "ADMIN")
						.requestMatchers(HttpMethod.GET, "/properties/owner").hasRole("OWNER")
						.requestMatchers(HttpMethod.GET, "/properties/*/images").permitAll()
						.requestMatchers(HttpMethod.GET, "/properties", "/properties/*").permitAll()
						.requestMatchers(HttpMethod.POST, "/properties").hasRole("OWNER")
						.requestMatchers(HttpMethod.POST, "/properties/*/images").hasRole("OWNER")
						.requestMatchers(HttpMethod.PUT, "/properties/*").hasRole("OWNER")
						.requestMatchers(HttpMethod.PUT, "/properties/*/images/order").hasRole("OWNER")
						.requestMatchers(HttpMethod.DELETE, "/properties/*").hasRole("OWNER")
						.requestMatchers(HttpMethod.DELETE, "/properties/*/images/*").hasRole("OWNER")
						.requestMatchers(HttpMethod.PATCH, "/properties/*/activate", "/properties/*/deactivate")
								.hasRole("OWNER")
						.requestMatchers(HttpMethod.PATCH, "/properties/*/images/*/primary").hasRole("OWNER")
						.requestMatchers(HttpMethod.GET, "/properties/*/rooms", "/rooms/*").permitAll()
						.requestMatchers(HttpMethod.POST, "/properties/*/rooms").hasRole("OWNER")
						.requestMatchers(HttpMethod.POST, "/rooms/*/images").hasRole("OWNER")
						.requestMatchers(HttpMethod.DELETE, "/rooms/*/images/*").hasRole("OWNER")
						.requestMatchers(HttpMethod.PUT, "/rooms/*").hasRole("OWNER")
						.requestMatchers(HttpMethod.DELETE, "/rooms/*").hasRole("OWNER")
						.requestMatchers(HttpMethod.PATCH, "/rooms/*/activate", "/rooms/*/deactivate")
								.hasRole("OWNER")
						.requestMatchers(HttpMethod.GET, "/facilities").permitAll()
						.requestMatchers(HttpMethod.GET, "/reviews/my").hasRole("STUDENT")
						.requestMatchers(HttpMethod.GET, "/reviews/owner").hasRole("OWNER")
						.requestMatchers(HttpMethod.GET, "/reviews").permitAll()
						.requestMatchers(HttpMethod.POST, "/reviews").hasRole("STUDENT")
						.requestMatchers(HttpMethod.PUT, "/reviews/*").hasRole("STUDENT")
						.requestMatchers(HttpMethod.DELETE, "/reviews/*").hasRole("STUDENT")
						.requestMatchers("/favorites", "/favorites/**").hasRole("STUDENT")
						.requestMatchers("/comparison", "/comparison/**").hasRole("STUDENT")
						.requestMatchers("/payments/webhook").permitAll()
						.requestMatchers(HttpMethod.POST, "/payments/registration-checkout").permitAll()
						.requestMatchers(HttpMethod.GET, "/payments/registration-status/*").permitAll()
						.requestMatchers(HttpMethod.POST,
								"/payments/create-checkout-session",
								"/payments/booking-holding-checkout",
								"/payments/process")
								.hasRole("STUDENT")
						.requestMatchers(HttpMethod.GET, "/payments/my").hasRole("STUDENT")
						.requestMatchers(HttpMethod.GET, "/payments", "/payments/*")
								.hasAnyRole("STUDENT", "OWNER", "ADMIN")
						.requestMatchers("/ai/**").hasRole("STUDENT")
						.requestMatchers(HttpMethod.POST, "/bookings").hasRole("STUDENT")
						.requestMatchers(HttpMethod.PUT, "/bookings/*/cancel").hasAnyRole("STUDENT", "OWNER")
						.requestMatchers(HttpMethod.GET, "/bookings/my", "/bookings", "/bookings/*")
								.hasAnyRole("STUDENT", "OWNER", "ADMIN")
						.requestMatchers(HttpMethod.GET, "/owner/bookings", "/owner/bookings/**").hasRole("OWNER")
						.requestMatchers(HttpMethod.PUT, "/owner/bookings/**").hasRole("OWNER")
						.requestMatchers(HttpMethod.PUT, "/bookings/*/accept", "/bookings/*/reject")
								.hasRole("OWNER")
						.requestMatchers(HttpMethod.PUT, "/bookings/*/confirm", "/bookings/*/check-in",
								"/bookings/*/complete").hasRole("OWNER")
						.requestMatchers("/notifications", "/notifications/**").hasAnyRole("STUDENT", "OWNER", "ADMIN")
						.requestMatchers("/student/**").hasRole("STUDENT")
						.requestMatchers(HttpMethod.POST, "/complaints").hasRole("STUDENT")
						.requestMatchers(HttpMethod.GET, "/complaints/my").hasRole("STUDENT")
						.requestMatchers(HttpMethod.GET, "/complaints", "/complaints/*")
								.hasAnyRole("STUDENT", "OWNER", "ADMIN")
						.requestMatchers(HttpMethod.PUT, "/complaints/*/status").hasRole("ADMIN")
						.requestMatchers(HttpMethod.PUT, "/complaints/*/acknowledge",
								"/complaints/*/processing", "/complaints/*/resolution").hasRole("OWNER")
						.requestMatchers(HttpMethod.POST, "/complaints/*/feedback").hasRole("STUDENT")
						.requestMatchers(HttpMethod.POST, "/complaints/*/approve",
								"/complaints/*/reject").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/complaints/*/reopen")
								.hasAnyRole("STUDENT", "ADMIN")
						.requestMatchers(HttpMethod.POST, "/complaints/*/evidence")
								.hasAnyRole("STUDENT", "OWNER", "ADMIN")
						.requestMatchers(HttpMethod.GET, "/complaints/*/evidence")
								.hasAnyRole("STUDENT", "OWNER", "ADMIN")
						.requestMatchers("/owner/**").hasRole("OWNER")
						.requestMatchers("/admin/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterAfter(rateLimitFilter, JwtAuthenticationFilter.class)
				.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.allowed-origin:http://localhost:5173,http://127.0.0.1:5173}") String allowedOrigins) {
		var configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.filter(origin -> !origin.isEmpty())
				.toList());
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		configuration.setExposedHeaders(List.of("Authorization"));
		configuration.setAllowCredentials(false);
		var source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	private static void writeError(
			ObjectMapper objectMapper,
			HttpServletResponse response,
			int status,
			String message) throws IOException {
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		objectMapper.writeValue(response.getOutputStream(),
				new ApiResponse<>(false, message, null, Instant.now()));
	}
}

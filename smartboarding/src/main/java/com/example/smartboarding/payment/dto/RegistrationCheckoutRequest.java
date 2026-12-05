package com.example.smartboarding.payment.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegistrationCheckoutRequest(
		@NotBlank @Email String email,
		@NotBlank String password) {
}

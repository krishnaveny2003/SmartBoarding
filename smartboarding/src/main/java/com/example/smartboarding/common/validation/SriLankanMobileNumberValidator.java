package com.example.smartboarding.common.validation;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SriLankanMobileNumberValidator
		implements ConstraintValidator<SriLankanMobileNumber, String> {
	private static final Pattern ALLOWED_CHARACTERS = Pattern.compile("[+0-9() -]+");
	private static final Pattern MOBILE_NUMBER = Pattern.compile("(?:\\+94|0)7[0-9]{8}");

	private boolean allowBlank;

	@Override
	public void initialize(SriLankanMobileNumber constraintAnnotation) {
		allowBlank = constraintAnnotation.allowBlank();
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		var trimmed = value.trim();
		if (trimmed.isEmpty()) {
			return allowBlank && value.isEmpty();
		}
		if (!ALLOWED_CHARACTERS.matcher(trimmed).matches()) {
			return false;
		}
		var normalized = trimmed.replaceAll("[() -]", "");
		return MOBILE_NUMBER.matcher(normalized).matches();
	}
}

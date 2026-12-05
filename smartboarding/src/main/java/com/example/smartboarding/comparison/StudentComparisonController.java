package com.example.smartboarding.comparison;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.comparison.dto.AddComparisonRequest;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/comparison")
public class StudentComparisonController {
	private final StudentComparisonService comparisonService;

	public StudentComparisonController(StudentComparisonService comparisonService) {
		this.comparisonService = comparisonService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<PropertyResponse>>> getComparison(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Comparison retrieved", comparisonService.getComparison(principal)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<List<PropertyResponse>>> addProperty(
			@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody AddComparisonRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Property added to comparison",
				comparisonService.addProperty(request.propertyId(), principal)));
	}

	@DeleteMapping("/{propertyId}")
	public ResponseEntity<ApiResponse<List<PropertyResponse>>> removeProperty(
			@PathVariable("propertyId") String propertyId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property removed from comparison",
				comparisonService.removeProperty(propertyId, principal)));
	}

	@DeleteMapping
	public ResponseEntity<ApiResponse<Void>> clearComparison(
			@AuthenticationPrincipal UserPrincipal principal) {
		comparisonService.clearComparison(principal);
		return ResponseEntity.ok(ApiResponse.success("Comparison cleared", null));
	}
}

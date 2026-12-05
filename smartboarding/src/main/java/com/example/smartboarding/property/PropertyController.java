package com.example.smartboarding.property;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.property.dto.PropertySearchPageResponse;
import com.example.smartboarding.property.dto.PropertyUpdateRequest;
import com.example.smartboarding.property.search.PropertySearchService;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/properties")
public class PropertyController {
	private final PropertyService propertyService;
	private final PropertySearchService propertySearchService;

	public PropertyController(PropertyService propertyService, PropertySearchService propertySearchService) {
		this.propertyService = propertyService;
		this.propertySearchService = propertySearchService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<PropertyResponse>>> getProperties(
			@RequestParam Map<String, String> filters,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Properties retrieved", propertyService.getProperties(filters, principal)));
	}

	@GetMapping("/search")
	public ResponseEntity<ApiResponse<PropertySearchPageResponse>> searchProperties(
			@RequestParam Map<String, String> filters,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Properties retrieved", propertySearchService.search(filters, principal)));
	}

	@GetMapping("/owner")
	public ResponseEntity<ApiResponse<List<PropertyResponse>>> getOwnerProperties(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Owner properties retrieved", propertyService.getOwnerProperties(principal)));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<PropertyResponse>> getProperty(
			@PathVariable("id") String id,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property retrieved", propertyService.getProperty(id, principal)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<PropertyResponse>> createProperty(
			@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody PropertyCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Property created", propertyService.createProperty(request, principal)));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<PropertyResponse>> updateProperty(
			@PathVariable("id") String id,
			@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody PropertyUpdateRequest request) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property updated", propertyService.updateProperty(id, request, principal)));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteProperty(
			@PathVariable("id") String id,
			@AuthenticationPrincipal UserPrincipal principal) {
		propertyService.deleteProperty(id, principal);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/{id}/activate")
	public ResponseEntity<ApiResponse<PropertyResponse>> activateProperty(
			@PathVariable("id") String id,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property activated", propertyService.activateProperty(id, principal)));
	}

	@PatchMapping("/{id}/deactivate")
	public ResponseEntity<ApiResponse<PropertyResponse>> deactivateProperty(
			@PathVariable("id") String id,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property deactivated", propertyService.deactivateProperty(id, principal)));
	}
}

package com.example.smartboarding.property;

import java.util.List;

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
import org.springframework.web.multipart.MultipartFile;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.property.dto.PropertyImageOrderRequest;
import com.example.smartboarding.property.dto.PropertyImageResponse;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/properties/{propertyId}/images")
public class PropertyImageController {
	private final PropertyImageService propertyImageService;

	public PropertyImageController(PropertyImageService propertyImageService) {
		this.propertyImageService = propertyImageService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> upload(
			@PathVariable("propertyId") String propertyId,
			@RequestParam("files") List<MultipartFile> files,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Property images uploaded", propertyImageService.upload(propertyId, files, principal)));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> getImages(
			@PathVariable("propertyId") String propertyId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property images retrieved", propertyImageService.getImages(propertyId, principal)));
	}

	@DeleteMapping("/{imageId}")
	public ResponseEntity<Void> deleteImage(
			@PathVariable("propertyId") String propertyId,
			@PathVariable("imageId") String imageId,
			@AuthenticationPrincipal UserPrincipal principal) {
		propertyImageService.deleteImage(propertyId, imageId, principal);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/{imageId}/primary")
	public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> setPrimary(
			@PathVariable("propertyId") String propertyId,
			@PathVariable("imageId") String imageId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Primary property image updated",
				propertyImageService.setPrimary(propertyId, imageId, principal)));
	}

	@PutMapping("/order")
	public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> updateOrder(
			@PathVariable("propertyId") String propertyId,
			@Valid @RequestBody PropertyImageOrderRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property image order updated",
				propertyImageService.updateOrder(propertyId, request, principal)));
	}
}

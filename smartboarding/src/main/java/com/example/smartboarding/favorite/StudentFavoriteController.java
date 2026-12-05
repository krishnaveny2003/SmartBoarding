package com.example.smartboarding.favorite;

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
import com.example.smartboarding.favorite.dto.AddFavoriteRequest;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/favorites")
public class StudentFavoriteController {
	private final StudentFavoriteService favoriteService;

	public StudentFavoriteController(StudentFavoriteService favoriteService) {
		this.favoriteService = favoriteService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<String>>> getFavoriteIds(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Favorites retrieved", favoriteService.getFavoriteIds(principal)));
	}

	@GetMapping("/properties")
	public ResponseEntity<ApiResponse<List<PropertyResponse>>> getFavoriteProperties(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Favorite properties retrieved", favoriteService.getFavoriteProperties(principal)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<List<String>>> addFavorite(
			@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody AddFavoriteRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Property added to favorites",
				favoriteService.addFavorite(request.propertyId(), principal)));
	}

	@DeleteMapping("/{propertyId}")
	public ResponseEntity<ApiResponse<List<String>>> removeFavorite(
			@PathVariable("propertyId") String propertyId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Property removed from favorites",
				favoriteService.removeFavorite(propertyId, principal)));
	}
}

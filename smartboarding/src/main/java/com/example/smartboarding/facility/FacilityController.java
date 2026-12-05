package com.example.smartboarding.facility;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.facility.dto.FacilityResponse;

@RestController
@RequestMapping("/facilities")
public class FacilityController {
	private final FacilityService facilityService;

	public FacilityController(FacilityService facilityService) {
		this.facilityService = facilityService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<FacilityResponse>>> getAvailableFacilities() {
		return ResponseEntity.ok(ApiResponse.success(
				"Available facilities retrieved", facilityService.getAvailableFacilities()));
	}
}

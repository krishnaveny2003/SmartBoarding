package com.example.smartboarding.student;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.student.dto.StudentDashboardResponse;

@RestController
@RequestMapping("/student")
public class StudentDashboardController {
	private final StudentDashboardService dashboardService;

	public StudentDashboardController(StudentDashboardService dashboardService) {
		this.dashboardService = dashboardService;
	}

	@GetMapping("/dashboard")
	public ResponseEntity<ApiResponse<StudentDashboardResponse>> getDashboard(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Student dashboard retrieved", dashboardService.getDashboard(principal)));
	}
}

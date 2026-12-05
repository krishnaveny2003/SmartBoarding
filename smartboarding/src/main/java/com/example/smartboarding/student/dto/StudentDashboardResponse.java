package com.example.smartboarding.student.dto;

import java.util.List;
import java.util.Map;

import com.example.smartboarding.complaint.dto.ComplaintResponse;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.review.dto.ReviewResponse;
import com.example.smartboarding.user.dto.UserProfileResponse;

public record StudentDashboardResponse(
		UserProfileResponse profile,
		long totalFavorites,
		long totalCompared,
		List<String> recentSearches,
		List<ReviewResponse> recentReviews,
		List<ComplaintResponse> recentComplaints,
		Map<String, Long> bookingSummary,
		List<Map<String, Object>> recentBookings,
		List<PropertyResponse> recommendedProperties) {
}

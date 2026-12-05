package com.example.smartboarding.admin.dto;

import java.util.List;
import java.util.Map;

public record AdminDashboardResponse(
		AdminKpis kpis,
		List<AdminRecentRegistration> recentRegistrations,
		List<BookingTrend> bookingTrends,
		List<VerificationSlice> verificationPie,
		List<Map<String, Object>> pendingQueue,
		List<Map<String, Object>> recentComplaints) {
}

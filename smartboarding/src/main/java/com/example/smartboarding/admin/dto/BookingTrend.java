package com.example.smartboarding.admin.dto;

import java.math.BigDecimal;

public record BookingTrend(String month, long bookings, long confirmed, BigDecimal revenue) {
}

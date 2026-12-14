package com.movieticket.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardStatsDTO(
        long totalUsers,
        long totalMovies,
        long totalTheatres,
        long totalShows,
        long totalBookings,
        BigDecimal revenue,
        List<BookingResponseDTO> recentBookings) {
}

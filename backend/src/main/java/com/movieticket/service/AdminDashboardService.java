package com.movieticket.service;

import com.movieticket.dto.DashboardStatsDTO;
import com.movieticket.repository.BookingRepository;
import com.movieticket.repository.MovieRepository;
import com.movieticket.repository.MovieShowRepository;
import com.movieticket.repository.PaymentRepository;
import com.movieticket.repository.TheatreRepository;
import com.movieticket.repository.UserAccountRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class AdminDashboardService {
    private final UserAccountRepository userRepository;
    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;
    private final MovieShowRepository showRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final BookingService bookingService;

    public AdminDashboardService(
            UserAccountRepository userRepository,
            MovieRepository movieRepository,
            TheatreRepository theatreRepository,
            MovieShowRepository showRepository,
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            BookingService bookingService) {
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
        this.theatreRepository = theatreRepository;
        this.showRepository = showRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.bookingService = bookingService;
    }

    public DashboardStatsDTO getStats() {
        var recentBookings = bookingRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 10))
                .map(booking -> bookingService.get(booking.getId()))
                .getContent();
        BigDecimal revenue = paymentRepository.sumCapturedRevenue();
        return new DashboardStatsDTO(
                userRepository.count(),
                movieRepository.count(),
                theatreRepository.count(),
                showRepository.count(),
                bookingRepository.count(),
                revenue == null ? BigDecimal.ZERO : revenue,
                recentBookings);
    }
}

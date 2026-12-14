package com.movieticket.service;

import com.movieticket.dto.PaymentResponseDTO;
import com.movieticket.exception.ResourceConflictException;
import com.movieticket.exception.ResourceNotFoundException;
import com.movieticket.model.Booking;
import com.movieticket.model.Payment;
import com.movieticket.model.enums.BookingStatus;
import com.movieticket.model.enums.PaymentStatus;
import com.movieticket.repository.BookingRepository;
import com.movieticket.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PaymentService {
    private static final List<PaymentStatus> IN_PROGRESS =
            List.of(PaymentStatus.INITIATED, PaymentStatus.PENDING);

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final MockPaymentGateway mockGateway;
    private final CurrentUserService currentUserService;

    public PaymentService(
            PaymentRepository paymentRepository,
            BookingRepository bookingRepository,
            BookingService bookingService,
            MockPaymentGateway mockGateway,
            CurrentUserService currentUserService) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
        this.mockGateway = mockGateway;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public PaymentResponseDTO initiate(UUID bookingId) {
        Booking booking = bookingService.requireBookingForPayment(bookingId);
        validatePayable(booking);
        List<Payment> inProgress = paymentRepository.findByBookingIdAndStatusInOrderByCreatedAtDesc(
                bookingId, IN_PROGRESS);
        if (!inProgress.isEmpty()) {
            return toResponse(inProgress.get(0));
        }
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(booking.getTotalAmount());
        payment.setCurrency(booking.getCurrency());
        payment.setProvider("MOCK");
        payment.setProviderReference("mock-" + UUID.randomUUID());
        payment.setStatus(PaymentStatus.PENDING);
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional
    public PaymentResponseDTO verify(UUID paymentId) {
        Payment reference = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        Booking booking = bookingService.requireBookingForPayment(reference.getBooking().getId());
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            return toResponse(payment);
        }
        if (!IN_PROGRESS.contains(payment.getStatus())) {
            throw new ResourceConflictException("Payment is no longer pending verification");
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT
                || booking.getPaymentDeadline() == null
                || !booking.getPaymentDeadline().isAfter(Instant.now())) {
            bookingService.expireLockedBooking(booking);
            payment.setStatus(PaymentStatus.FAILED);
            return toResponse(paymentRepository.save(payment));
        }

        if (!mockGateway.authorize(payment.getProviderReference())) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.saveAndFlush(payment);
            bookingService.failPayment(booking.getId());
            return toResponse(payment);
        }

        payment.setStatus(PaymentStatus.SUCCEEDED);
        paymentRepository.saveAndFlush(payment);
        if (!bookingService.confirmAfterPayment(booking.getId())) {
            payment.setStatus(PaymentStatus.REFUNDED);
            payment.setRefundedAmount(payment.getAmount());
            return toResponse(paymentRepository.save(payment));
        }
        return toResponse(payment);
    }

    public PaymentResponseDTO get(UUID paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        boolean admin = isAdmin();
        if (!admin && !payment.getBooking().getUser().getId().equals(currentUserService.requireUserId())) {
            throw new ResourceNotFoundException("Payment not found");
        }
        return toResponse(payment);
    }

    @Transactional
    public PaymentResponseDTO refund(UUID paymentId) {
        Payment reference = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        bookingService.requireBookingForPayment(reference.getBooking().getId());
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
            throw new ResourceConflictException("Only a successful payment can be refunded");
        }
        bookingService.cancelForRefund(payment);
        return toResponse(payment);
    }

    private void validatePayable(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT
                || booking.getPaymentDeadline() == null
                || !booking.getPaymentDeadline().isAfter(Instant.now())) {
            throw new ResourceConflictException("Booking is no longer payable");
        }
    }

    private boolean isAdmin() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private PaymentResponseDTO toResponse(Payment payment) {
        return new PaymentResponseDTO(
                payment.getId(), payment.getBooking().getId(), payment.getAmount(),
                payment.getRefundedAmount(), payment.getCurrency(), payment.getProvider(),
                payment.getProviderReference(), payment.getStatus());
    }
}

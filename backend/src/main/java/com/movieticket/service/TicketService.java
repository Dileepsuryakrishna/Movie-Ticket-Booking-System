package com.movieticket.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Image;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.movieticket.dto.TicketResponseDTO;
import com.movieticket.exception.ResourceConflictException;
import com.movieticket.exception.ResourceNotFoundException;
import com.movieticket.model.Booking;
import com.movieticket.model.BookingSeat;
import com.movieticket.model.Ticket;
import com.movieticket.model.enums.BookingStatus;
import com.movieticket.model.enums.SeatAllocationStatus;
import com.movieticket.model.enums.TicketStatus;
import com.movieticket.repository.BookingRepository;
import com.movieticket.repository.BookingSeatRepository;
import com.movieticket.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TicketService {
    private final TicketRepository ticketRepository;
    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final BookingService bookingService;

    public TicketService(
            TicketRepository ticketRepository,
            BookingRepository bookingRepository,
            BookingSeatRepository bookingSeatRepository,
            BookingService bookingService) {
        this.ticketRepository = ticketRepository;
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.bookingService = bookingService;
    }

    public TicketResponseDTO get(UUID id) {
        Ticket ticket = ticketRepository.findByBookingId(id)
                .or(() -> ticketRepository.findById(id))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        bookingService.get(ticket.getBooking().getId());
        return toResponse(ticket);
    }

    public byte[] qrPng(UUID bookingId) {
        Ticket ticket = authorizedTicket(bookingId);
        try {
            var matrix = new QRCodeWriter().encode(
                    ticket.getTicketCode().toString(), BarcodeFormat.QR_CODE, 320, 320);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        } catch (WriterException | IOException exception) {
            throw new IllegalStateException("Ticket QR code could not be generated", exception);
        }
    }

    public byte[] pdf(UUID bookingId) {
        Ticket ticket = authorizedTicket(bookingId);
        TicketResponseDTO details = toResponse(ticket);
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document();
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("Movie Ticket"));
            document.add(new Paragraph("Booking: " + details.bookingReference()));
            document.add(new Paragraph("Movie: " + details.movieName()));
            document.add(new Paragraph("Theatre: " + details.theatreName() + " - " + details.screenName()));
            document.add(new Paragraph("Show: " + details.showDateTime()));
            document.add(new Paragraph("Seats: " + String.join(", ", details.seats())));
            document.add(new Paragraph("Amount: " + details.currency() + " " + details.amount()));
            document.add(new Paragraph("Ticket code: " + details.ticketCode()));
            document.add(Image.getInstance(qrPng(bookingId)));
            document.close();
            return output.toByteArray();
        } catch (DocumentException | IOException exception) {
            throw new IllegalStateException("Ticket PDF could not be generated", exception);
        }
    }

    @Transactional
    public TicketResponseDTO validate(UUID ticketCode) {
        Ticket ticket = ticketRepository.findByTicketCodeForUpdate(ticketCode)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        Booking booking = ticket.getBooking();
        if (ticket.getStatus() != TicketStatus.ISSUED
                || booking.getStatus() != BookingStatus.CONFIRMED
                || !booking.getShow().getEndsAt().isAfter(Instant.now())) {
            throw new ResourceConflictException("Ticket is not valid for entry");
        }
        ticket.setStatus(TicketStatus.USED);
        ticket.setValidatedAt(Instant.now());
        return toResponse(ticket);
    }

    private Ticket authorizedTicket(UUID bookingId) {
        Ticket ticket = ticketRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        bookingService.get(ticket.getBooking().getId());
        if (ticket.getStatus() == TicketStatus.VOID) {
            throw new ResourceConflictException("Ticket is void");
        }
        return ticket;
    }

    private TicketResponseDTO toResponse(Ticket ticket) {
        Booking booking = ticket.getBooking();
        List<String> seats = bookingSeatRepository.findByBookingIdAndAllocationStatus(
                        booking.getId(), SeatAllocationStatus.CONFIRMED)
                .stream()
                .map(bookingSeat -> bookingSeat.getSeat().getRowLabel() + bookingSeat.getSeat().getSeatNumber())
                .toList();
        return new TicketResponseDTO(
                ticket.getId(),
                ticket.getTicketCode(),
                ticket.getStatus(),
                booking.getBookingReference(),
                booking.getShow().getMovie().getTitle(),
                booking.getShow().getScreen().getTheatre().getName(),
                booking.getShow().getScreen().getName(),
                booking.getShow().getStartsAt(),
                seats,
                booking.getTotalAmount(),
                booking.getCurrency(),
                ticket.getCreatedAt(),
                ticket.getValidatedAt());
    }
}

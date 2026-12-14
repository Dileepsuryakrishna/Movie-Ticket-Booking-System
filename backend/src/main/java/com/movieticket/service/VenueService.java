package com.movieticket.service;

import com.movieticket.dto.ScreenRequestDTO;
import com.movieticket.dto.ScreenResponseDTO;
import com.movieticket.dto.SeatRequestDTO;
import com.movieticket.dto.SeatResponseDTO;
import com.movieticket.dto.TheatreRequestDTO;
import com.movieticket.dto.TheatreResponseDTO;
import com.movieticket.exception.ResourceNotFoundException;
import com.movieticket.model.Screen;
import com.movieticket.model.Seat;
import com.movieticket.model.Theatre;
import com.movieticket.repository.ScreenRepository;
import com.movieticket.repository.SeatRepository;
import com.movieticket.repository.TheatreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class VenueService {
    private final TheatreRepository theatreRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;

    public VenueService(
            TheatreRepository theatreRepository,
            ScreenRepository screenRepository,
            SeatRepository seatRepository) {
        this.theatreRepository = theatreRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
    }

    public List<TheatreResponseDTO> theatres(String city) {
        List<Theatre> theatres = city == null || city.isBlank()
                ? theatreRepository.findAll().stream().filter(Theatre::isActive).toList()
                : theatreRepository.findByCityIgnoreCaseAndActiveTrue(city.trim());
        return theatres.stream().map(this::toTheatre).toList();
    }

    public TheatreResponseDTO theatre(UUID id) {
        return toTheatre(findTheatre(id));
    }

    @Transactional
    public TheatreResponseDTO createTheatre(TheatreRequestDTO request) {
        Theatre theatre = new Theatre();
        applyTheatre(theatre, request);
        return toTheatre(theatreRepository.save(theatre));
    }

    @Transactional
    public TheatreResponseDTO updateTheatre(UUID id, TheatreRequestDTO request) {
        Theatre theatre = findTheatre(id);
        applyTheatre(theatre, request);
        return toTheatre(theatreRepository.save(theatre));
    }

    @Transactional
    public void deleteTheatre(UUID id) {
        theatreRepository.delete(findTheatre(id));
    }

    public List<ScreenResponseDTO> screens(UUID theatreId) {
        findTheatre(theatreId);
        return screenRepository.findByTheatreIdAndActiveTrue(theatreId).stream().map(this::toScreen).toList();
    }

    @Transactional
    public ScreenResponseDTO createScreen(UUID theatreId, ScreenRequestDTO request) {
        Screen screen = new Screen();
        screen.setTheatre(findTheatre(theatreId));
        applyScreen(screen, request);
        return toScreen(screenRepository.save(screen));
    }

    @Transactional
    public ScreenResponseDTO updateScreen(UUID screenId, ScreenRequestDTO request) {
        Screen screen = findScreen(screenId);
        applyScreen(screen, request);
        return toScreen(screenRepository.save(screen));
    }

    @Transactional
    public void deleteScreen(UUID screenId) {
        screenRepository.delete(findScreen(screenId));
    }

    public List<SeatResponseDTO> seats(UUID screenId) {
        findScreen(screenId);
        return seatRepository.findByScreenIdAndActiveTrueOrderByRowLabelAscSeatNumberAsc(screenId)
                .stream().map(this::toSeat).toList();
    }

    @Transactional
    public SeatResponseDTO createSeat(UUID screenId, SeatRequestDTO request) {
        Seat seat = new Seat();
        seat.setScreen(findScreen(screenId));
        applySeat(seat, request);
        return toSeat(seatRepository.save(seat));
    }

    @Transactional
    public SeatResponseDTO updateSeat(UUID seatId, SeatRequestDTO request) {
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found"));
        applySeat(seat, request);
        return toSeat(seatRepository.save(seat));
    }

    @Transactional
    public void deleteSeat(UUID seatId) {
        seatRepository.deleteById(seatId);
    }

    private Theatre findTheatre(UUID id) {
        return theatreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found"));
    }

    private Screen findScreen(UUID id) {
        return screenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found"));
    }

    private void applyTheatre(Theatre theatre, TheatreRequestDTO request) {
        theatre.setName(request.name().trim());
        theatre.setCity(request.city().trim());
        theatre.setAddress(request.address().trim());
        theatre.setPhoneNumber(request.phoneNumber());
        theatre.setTimeZone(request.timeZone().trim());
        if (request.active() != null) {
            theatre.setActive(request.active());
        }
    }

    private void applyScreen(Screen screen, ScreenRequestDTO request) {
        screen.setName(request.name().trim());
        screen.setScreenType(request.screenType());
        if (request.active() != null) {
            screen.setActive(request.active());
        }
    }

    private void applySeat(Seat seat, SeatRequestDTO request) {
        seat.setRowLabel(request.rowLabel().trim().toUpperCase(java.util.Locale.ROOT));
        seat.setSeatNumber(request.seatNumber());
        seat.setCategory(request.category());
        if (request.active() != null) {
            seat.setActive(request.active());
        }
    }

    private TheatreResponseDTO toTheatre(Theatre theatre) {
        return new TheatreResponseDTO(
                theatre.getId(), theatre.getName(), theatre.getCity(), theatre.getAddress(),
                theatre.getPhoneNumber(), theatre.getTimeZone(), theatre.isActive());
    }

    private ScreenResponseDTO toScreen(Screen screen) {
        return new ScreenResponseDTO(
                screen.getId(), screen.getTheatre().getId(), screen.getName(),
                screen.getScreenType(), screen.isActive());
    }

    private SeatResponseDTO toSeat(Seat seat) {
        return new SeatResponseDTO(
                seat.getId(), seat.getScreen().getId(), seat.getRowLabel(),
                seat.getSeatNumber(), seat.getCategory(), seat.isActive());
    }
}

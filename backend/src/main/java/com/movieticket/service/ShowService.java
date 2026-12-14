package com.movieticket.service;

import com.movieticket.dto.ShowRequestDTO;
import com.movieticket.dto.ShowResponseDTO;
import com.movieticket.exception.ResourceConflictException;
import com.movieticket.exception.ResourceNotFoundException;
import com.movieticket.model.Movie;
import com.movieticket.model.MovieShow;
import com.movieticket.model.Screen;
import com.movieticket.model.enums.MovieStatus;
import com.movieticket.model.enums.ShowStatus;
import com.movieticket.repository.MovieRepository;
import com.movieticket.repository.MovieShowRepository;
import com.movieticket.repository.ScreenRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ShowService {
    private final MovieShowRepository showRepository;
    private final MovieRepository movieRepository;
    private final ScreenRepository screenRepository;

    public ShowService(
            MovieShowRepository showRepository,
            MovieRepository movieRepository,
            ScreenRepository screenRepository) {
        this.showRepository = showRepository;
        this.movieRepository = movieRepository;
        this.screenRepository = screenRepository;
    }

    public List<ShowResponseDTO> shows(UUID movieId, UUID theatreId, LocalDate date) {
        Instant now = Instant.now();
        Instant from = date == null ? now : date.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant to = date == null ? null : date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Specification<MovieShow> specification = (root, query, criteriaBuilder) -> {
            root.fetch("movie", JoinType.INNER);
            root.fetch("screen", JoinType.INNER).fetch("theatre", JoinType.INNER);
            query.distinct(true);

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("status"), ShowStatus.SCHEDULED));
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("startsAt"), from));
            if (movieId != null) {
                predicates.add(criteriaBuilder.equal(root.get("movie").get("id"), movieId));
            }
            if (theatreId != null) {
                predicates.add(criteriaBuilder.equal(root.get("screen").get("theatre").get("id"), theatreId));
            }
            if (to != null) {
                predicates.add(criteriaBuilder.lessThan(root.get("startsAt"), to));
            }
            query.orderBy(criteriaBuilder.asc(root.get("startsAt")));
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
        return showRepository.findAll(specification)
                .stream().map(this::toResponse).toList();
    }

    public ShowResponseDTO show(UUID id) {
        MovieShow show = showRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));
        return toResponse(show);
    }

    @Transactional
    public ShowResponseDTO create(ShowRequestDTO request) {
        MovieShow show = new MovieShow();
        apply(show, request);
        return toResponse(showRepository.save(show));
    }

    @Transactional
    public ShowResponseDTO update(UUID id, ShowRequestDTO request) {
        MovieShow show = showRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));
        apply(show, request);
        return toResponse(showRepository.save(show));
    }

    @Transactional
    public void delete(UUID id) {
        MovieShow show = showRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));
        showRepository.delete(show);
    }

    private void apply(MovieShow show, ShowRequestDTO request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ResourceConflictException("Show end time must be after its start time");
        }
        if (!request.startsAt().isAfter(Instant.now())) {
            throw new ResourceConflictException("A show must be scheduled in the future");
        }

        Movie movie = movieRepository.findById(request.movieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));
        if (movie.getStatus() != MovieStatus.PUBLISHED) {
            throw new ResourceConflictException("Only published movies can be scheduled");
        }

        Screen screen = screenRepository.findByIdForUpdate(request.screenId())
                .filter(Screen::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active screen not found"));
        if (showRepository.existsOverlappingShow(
                screen.getId(), request.startsAt(), request.endsAt(), show.getId())) {
            throw new ResourceConflictException("The screen already has an overlapping show");
        }

        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartsAt(request.startsAt());
        show.setEndsAt(request.endsAt());
        show.setBasePrice(request.regularPrice());
        show.setPremiumPrice(request.premiumPrice());
        show.setReclinerPrice(request.reclinerPrice());
        show.setCurrency(request.currency() == null ? "INR" : request.currency());
        show.setStatus(ShowStatus.SCHEDULED);
    }

    private ShowResponseDTO toResponse(MovieShow show) {
        return new ShowResponseDTO(
                show.getId(),
                show.getMovie().getId(),
                show.getMovie().getTitle(),
                show.getMovie().getPosterUrl(),
                show.getScreen().getTheatre().getId(),
                show.getScreen().getTheatre().getName(),
                show.getScreen().getId(),
                show.getScreen().getName(),
                show.getStartsAt(),
                show.getEndsAt(),
                show.getBasePrice(),
                show.getPremiumPrice(),
                show.getReclinerPrice(),
                show.getCurrency(),
                show.getStatus());
    }
}

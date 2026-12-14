package com.movieticket;

import org.junit.jupiter.api.Test;
import com.movieticket.model.Movie;
import com.movieticket.model.MovieShow;
import com.movieticket.model.Screen;
import com.movieticket.model.Theatre;
import com.movieticket.model.enums.MovieStatus;
import com.movieticket.model.enums.ShowStatus;
import com.movieticket.repository.MovieRepository;
import com.movieticket.repository.MovieShowRepository;
import com.movieticket.repository.ScreenRepository;
import com.movieticket.repository.TheatreRepository;
import com.movieticket.service.CatalogService;
import com.movieticket.service.ShowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:application-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.flyway.enabled=false",
		"app.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.jwt.issuer=test"
})
class MovieTicketApiApplicationTests {

	@Autowired
	private CatalogService catalogService;

	@Autowired
	private MovieRepository movieRepository;

	@Autowired
	private MovieShowRepository showRepository;

	@Autowired
	private ScreenRepository screenRepository;

	@Autowired
	private ShowService showService;

	@Autowired
	private TheatreRepository theatreRepository;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void showSearchAndMovieCategoriesUseScheduledShowsAndReleaseDates() {
		Theatre theatre = new Theatre();
		theatre.setName("Test Cinema");
		theatre.setCity("Test City");
		theatre.setAddress("1 Test Street");
		theatre = theatreRepository.saveAndFlush(theatre);

		Screen screen = new Screen();
		screen.setTheatre(theatre);
		screen.setName("Screen 1");
		screen = screenRepository.saveAndFlush(screen);

		LocalDate today = LocalDate.now();
		Movie releasedMovie = createMovie("Released Movie", today.minusDays(1));
		Movie upcomingMovie = createMovie("Upcoming Movie", today.plusDays(10));
		Instant showTime = Instant.now().plusSeconds(2 * 24 * 60 * 60);
		createShow(releasedMovie, screen, showTime);
		createShow(upcomingMovie, screen, showTime.plusSeconds(60 * 60));
		showRepository.flush();

		assertTrue(catalogService.nowShowing().stream()
				.anyMatch(movie -> movie.title().equals("Released Movie")));
		assertFalse(catalogService.nowShowing().stream()
				.anyMatch(movie -> movie.title().equals("Upcoming Movie")));
		assertTrue(catalogService.upcoming().stream()
				.anyMatch(movie -> movie.title().equals("Upcoming Movie")));

		assertEquals(2, showService.shows(null, null, null).size());
		var shows = showService.shows(
				releasedMovie.getId(), theatre.getId(), today.plusDays(2));
		assertEquals(1, shows.size());
		assertEquals("Released Movie", shows.get(0).movieTitle());
	}

	private Movie createMovie(String title, LocalDate releaseDate) {
		Movie movie = new Movie();
		movie.setTitle(title);
		movie.setDurationMinutes(100);
		movie.setLanguage("English");
		movie.setReleaseDate(releaseDate);
		movie.setStatus(MovieStatus.PUBLISHED);
		return movieRepository.saveAndFlush(movie);
	}

	private void createShow(Movie movie, Screen screen, Instant startsAt) {
		MovieShow show = new MovieShow();
		show.setMovie(movie);
		show.setScreen(screen);
		show.setStartsAt(startsAt);
		show.setEndsAt(startsAt.plusSeconds(90 * 60));
		show.setBasePrice(BigDecimal.valueOf(200));
		show.setPremiumPrice(BigDecimal.valueOf(300));
		show.setReclinerPrice(BigDecimal.valueOf(400));
		show.setStatus(ShowStatus.SCHEDULED);
		showRepository.save(show);
	}

}

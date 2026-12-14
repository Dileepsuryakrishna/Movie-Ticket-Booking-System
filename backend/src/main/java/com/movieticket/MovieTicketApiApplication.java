package com.movieticket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MovieTicketApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(MovieTicketApiApplication.class, args);
	}

}

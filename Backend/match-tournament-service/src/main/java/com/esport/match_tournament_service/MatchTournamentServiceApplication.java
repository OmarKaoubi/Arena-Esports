package com.esport.match_tournament_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class MatchTournamentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(MatchTournamentServiceApplication.class, args);
	}

}

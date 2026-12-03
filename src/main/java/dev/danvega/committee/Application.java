package dev.danvega.committee;

import org.springframework.ai.agent.Agent;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Application {

	static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

	@Bean
	ApplicationRunner reviewFiveTalks(Talks talks, Agent<String, Review> trackFitReviewer) {
		return args -> {
			for (Talk talk : talks.all().subList(0, 5)) {
				Review review = trackFitReviewer.result(talk.toPrompt()).output();

				IO.println(review.score() + "/5  " + talk.title() + " [" + talk.track() + "]");
				IO.println("  + " + review.strength());
				IO.println("  - " + review.concern());
				IO.println();
			}
		};
	}

}

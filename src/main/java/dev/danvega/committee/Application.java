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
	ApplicationRunner reviewOneTalk(Talks talks, Agent<Talk, Decision> committee) {
		return args -> {
			int index = args.containsOption("talk") ? Integer.parseInt(args.getOptionValues("talk").getFirst()) : 0;
			Talk talk = talks.get(index);

			Decision decision = committee.result(talk).output();

			IO.println("Talk: " + talk.title() + " [" + talk.track() + "]");
			IO.println();
			print("Track fit", decision.panel().trackFit());
			print("Audience", decision.panel().audience());
			print("Title", decision.panel().title());
			IO.println("Average: %.1f/5".formatted(decision.panel().averageScore()));
			IO.println("Chair:   " + decision.verdict());
		};
	}

	private static void print(String reviewer, Review review) {
		IO.println(reviewer + ": " + review.score() + "/5");
		IO.println("  + " + review.strength());
		IO.println("  - " + review.concern());
		IO.println();
	}

}

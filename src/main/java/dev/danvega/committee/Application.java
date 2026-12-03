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
	ApplicationRunner reviewOneTalk(Talks talks, Agent<Talk, Panel> committee) {
		return args -> {
			int index = args.containsOption("talk") ? Integer.parseInt(args.getOptionValues("talk").getFirst()) : 0;
			Talk talk = talks.get(index);

			long start = System.currentTimeMillis();
			Panel panel = committee.result(talk).output();
			long seconds = (System.currentTimeMillis() - start) / 1000;

			IO.println("Talk: " + talk.title() + " [" + talk.track() + "]");
			IO.println();
			print("Track fit", panel.trackFit());
			print("Audience", panel.audience());
			print("Title", panel.title());
			IO.println("Average: %.1f/5 (the panel took %ds)".formatted(panel.averageScore(), seconds));
		};
	}

	private static void print(String reviewer, Review review) {
		IO.println(reviewer + ": " + review.score() + "/5");
		IO.println("  + " + review.strength());
		IO.println("  - " + review.concern());
		IO.println();
	}

}

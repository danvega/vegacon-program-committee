package dev.danvega.committee;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.RunIdentification;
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
	ApplicationRunner reviewOneTalk(Talks talks, Agent<Talk, Verdict> committee) {
		return args -> {
			int index = args.containsOption("talk") ? Integer.parseInt(args.getOptionValues("talk").getFirst()) : 0;
			Talk talk = talks.get(index);
			IO.println("Talk: " + talk.title() + " [" + talk.track() + "]");

			// The talk number names the run, so a later run of the app can come back to it
			RunIdentification run = new RunIdentification("vegacon", "talk-" + index);

			if (args.containsOption("accept") || args.containsOption("reject")) {
				Verdict answer = args.containsOption("accept") ? Verdict.ACCEPTED : Verdict.REJECTED;
				IO.println("Organizer: " + committee.resumeResult(run, answer).output());
				return;
			}

			try {
				IO.println("Chair: " + committee.result(talk, run).output());
			}
			catch (InteractionRequiredException closeCall) {
				Decision decision = (Decision) closeCall.getPayload();
				IO.println();
				print("Track fit", decision.panel().trackFit());
				print("Audience", decision.panel().audience());
				print("Title", decision.panel().title());
				IO.println("Average: %.1f/5. That's a close call, so the organizer decides.".formatted(decision.panel().averageScore()));
				IO.println("Paused. To decide, run again with --talk=%d --accept or --talk=%d --reject".formatted(index, index));
			}
		};
	}

	private static void print(String reviewer, Review review) {
		IO.println(reviewer + ": " + review.score() + "/5");
		IO.println("  + " + review.strength());
		IO.println("  - " + review.concern());
		IO.println();
	}

}

package dev.danvega.committee;

import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;

import static org.assertj.core.api.Assertions.assertThat;

class TrackFitReviewerTests {

	private final Talk talk = new Talk("Testing Spring Boot 4 apps with Testcontainers",
			"Real databases in every test, without slow builds.", "INTERMEDIATE", "TALK", Track.SPRING);

	@Test
	void returnsATypedReview() {
		ScriptedChatModel model = new ScriptedChatModel()
			.reply("{\"score\":5,\"strength\":\"Right at home in Spring.\",\"concern\":\"A crowded topic.\"}");
		Agent<String, Review> reviewer = new Reviewers().trackFitReviewer(ChatClient.builder(model));

		Review review = reviewer.result(talk.toPrompt()).output();

		assertThat(review).isEqualTo(new Review(5, "Right at home in Spring.", "A crowded topic."));
	}

	@Test
	void theReviewerReadsTheTrackBlurbButNotTheSpeaker() {
		ScriptedChatModel model = new ScriptedChatModel().reply("{\"score\":4,\"strength\":\"s\",\"concern\":\"c\"}");
		Agent<String, Review> reviewer = new Reviewers().trackFitReviewer(ChatClient.builder(model));

		reviewer.result(talk.toPrompt());

		Prompt prompt = model.lastPrompt();
		assertThat(prompt.getSystemMessage().getText()).contains("does this talk belong in the track");
		assertThat(prompt.getUserMessage().getText()).contains("Testcontainers")
			.contains(Track.SPRING.blurb());
	}

}

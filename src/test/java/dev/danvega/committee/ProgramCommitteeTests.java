package dev.danvega.committee;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;

import static org.assertj.core.api.Assertions.assertThat;

class ProgramCommitteeTests {

	private final Talk talk = new Talk("Testing Spring Boot 4 apps with Testcontainers",
			"Real databases in every test, without slow builds.", "INTERMEDIATE", "TALK", Track.SPRING);

	@Test
	void theThreeReviewersReadTheTalkAtTheSameTime() {
		// Each reply waits until all three reviewers have asked. Run one at a time, this would time out.
		CountDownLatch allAsking = new CountDownLatch(3);
		ScriptedChatModel model = new ScriptedChatModel()
			.replyWhen("does this talk belong in the track", waitFor(allAsking, review(4, "Right track")))
			.replyWhen("get real value from this talk", waitFor(allAsking, review(3, "Useful")))
			.replyWhen("pick this session from the schedule", waitFor(allAsking, review(2, "Plain title")));

		Decision decision = committee(model).result(talk).output();
		Panel panel = decision.panel();

		assertThat(panel.trackFit().strength()).isEqualTo("Right track");
		assertThat(panel.audience().strength()).isEqualTo("Useful");
		assertThat(panel.title().strength()).isEqualTo("Plain title");
		assertThat(panel.averageScore()).isEqualTo(3.0);
		assertThat(decision.verdict()).isEqualTo(Verdict.ORGANIZER_DECIDES);
		assertThat(model.getPrompts()).hasSize(3);
	}

	private static Agent<Talk, Decision> committee(ScriptedChatModel model) {
		Reviewers reviewers = new Reviewers();
		return new ProgramCommittee().committee(reviewers.trackFitReviewer(ChatClient.builder(model)),
				reviewers.audienceReviewer(ChatClient.builder(model)),
				reviewers.titleReviewer(ChatClient.builder(model)));
	}

	private static String review(int score, String strength) {
		return "{\"score\":%d,\"strength\":\"%s\",\"concern\":\"None\"}".formatted(score, strength);
	}

	private static Supplier<AssistantMessage> waitFor(CountDownLatch latch, String json) {
		return () -> {
			latch.countDown();
			try {
				assertThat(latch.await(5, TimeUnit.SECONDS)).as("all three reviewers asking at once").isTrue();
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException(ex);
			}
			return new AssistantMessage(json);
		};
	}

}

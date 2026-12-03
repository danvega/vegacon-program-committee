package dev.danvega.committee;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.checkpoint.CheckpointStore;
import org.springframework.ai.agent.checkpoint.FileCheckpointStore;
import org.springframework.ai.agent.checkpoint.InMemoryCheckpointStore;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ProgramCommitteeTests {

	private final Talk talk = new Talk("Testing Spring Boot 4 apps with Testcontainers",
			"Real databases in every test, without slow builds.", "INTERMEDIATE", "TALK", Track.SPRING);

	@Test
	void theThreeReviewersReadTheTalkAtTheSameTime() {
		// Each reply waits until all three reviewers have asked. Run one at a time, this would time out.
		CountDownLatch allAsking = new CountDownLatch(3);
		ScriptedChatModel model = new ScriptedChatModel()
			.replyWhen("does this talk belong in the track", waitFor(allAsking, review(5)))
			.replyWhen("get real value from this talk", waitFor(allAsking, review(5)))
			.replyWhen("pick this session from the schedule", waitFor(allAsking, review(4)));

		Verdict verdict = committee(model, new InMemoryCheckpointStore()).result(talk).output();

		assertThat(verdict).isEqualTo(Verdict.ACCEPTED);
		assertThat(model.getPrompts()).hasSize(3);
	}

	@Test
	void aCloseCallWaitsForTheOrganizerEvenAfterARestart(@TempDir Path checkpoints) {
		ScriptedChatModel model = new ScriptedChatModel()
			.replyWhen("does this talk belong in the track", review(4))
			.replyWhen("get real value from this talk", review(3))
			.replyWhen("pick this session from the schedule", review(3));
		CheckpointStore store = new FileCheckpointStore(checkpoints.toFile());
		RunIdentification run = new RunIdentification("vegacon", "talk-55");

		InteractionRequiredException closeCall = catchThrowableOfType(InteractionRequiredException.class,
				() -> committee(model, store).result(talk, run));
		Decision decision = (Decision) closeCall.getPayload();
		assertThat(decision.verdict()).isEqualTo(Verdict.ORGANIZER_DECIDES);

		// A new committee, like after a restart, answers the paused run
		Verdict verdict = committee(model, store).resumeResult(run, Verdict.ACCEPTED).output();

		assertThat(verdict).isEqualTo(Verdict.ACCEPTED);
		// The reviewers were not asked again
		assertThat(model.getPrompts()).hasSize(3);
	}

	private static Agent<Talk, Verdict> committee(ScriptedChatModel model, CheckpointStore store) {
		Reviewers reviewers = new Reviewers();
		return new ProgramCommittee().committee(reviewers.trackFitReviewer(ChatClient.builder(model)),
				reviewers.audienceReviewer(ChatClient.builder(model)),
				reviewers.titleReviewer(ChatClient.builder(model)), store);
	}

	private static String review(int score) {
		return "{\"score\":%d,\"strength\":\"A strength\",\"concern\":\"A concern\"}".formatted(score);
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

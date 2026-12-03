package dev.danvega.committee;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChairTests {

	@Test
	void acceptsAStrongPanel() {
		assertThat(Chair.decide(panel(5, 5, 4)).verdict()).isEqualTo(Verdict.ACCEPTED);
	}

	@Test
	void acceptsWhenOneReviewerIsLessExcited() {
		assertThat(Chair.decide(panel(5, 4, 4)).verdict()).isEqualTo(Verdict.ACCEPTED);
	}

	@Test
	void rejectsAWeakPanel() {
		assertThat(Chair.decide(panel(1, 2, 2)).verdict()).isEqualTo(Verdict.REJECTED);
	}

	@Test
	void asksTheOrganizerWhenItIsClose() {
		assertThat(Chair.decide(panel(5, 3, 3)).verdict()).isEqualTo(Verdict.ORGANIZER_DECIDES);
	}

	private static Panel panel(int trackFit, int audience, int title) {
		return new Panel(review(trackFit), review(audience), review(title));
	}

	private static Review review(int score) {
		return new Review(score, "strength", "concern");
	}

}

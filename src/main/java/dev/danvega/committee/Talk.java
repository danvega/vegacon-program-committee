package dev.danvega.committee;

/**
 * A talk submitted to the VegaCon CFP. There's no speaker on purpose: the review is blind.
 */
public record Talk(String title, String description, String level, String format, Track track) {

	public String toPrompt() {
		return """
				Title: %s
				Description: %s
				Level: %s
				Format: %s
				Track: %s (%s)
				""".formatted(title, description, level, format, track, track.blurb());
	}

}

package dev.danvega.committee;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Reviewers {

	@Bean
	Agent<String, Review> trackFitReviewer(ChatClient.Builder builder) {
		ChatClient client = builder.defaultSystem("""
				You review talks submitted to VegaCon, a conference for Java and Spring developers.
				Your one question: does this talk belong in the track it was submitted to?
				Score it from 1 (wrong track) to 5 (a perfect fit for the track).
				Name one strength and one concern, each in a single short sentence.
				""").build();
		return ChatClientAgent.of(client, Review.class);
	}

}

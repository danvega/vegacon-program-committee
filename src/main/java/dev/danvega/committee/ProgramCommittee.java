package dev.danvega.committee;

import java.util.List;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.SelectionPolicy;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProgramCommittee {

	@Bean
	Agent<Talk, Panel> committee(Agent<String, Review> trackFitReviewer, Agent<String, Review> audienceReviewer,
			Agent<String, Review> titleReviewer) {

		Node<String, List<Review>> panel = AgentNodes.parallel("panel",
				List.of(AgentNodes.subAgent("trackFit", trackFitReviewer),
						AgentNodes.subAgent("audience", audienceReviewer),
						AgentNodes.subAgent("title", titleReviewer)),
				SelectionPolicy.all());

		// An assembly line of steps that run in order: a Talk goes in, a Panel comes out
		Graph<Talk, Panel> graph = Graph.sequence()
			// What goes in at the start of the line
			.inputType(Talk.class)
			// Talk -> String: the text the reviewers read. Plain Java, no model call
			.transform(Talk::toPrompt)
			// String -> List<Review>: the parallel node, three reviewers read it at the same time
			.then(panel)
			// List<Review> -> Panel: reviews come back in the order the reviewers were declared
			.transform(reviews -> new Panel(reviews.get(0), reviews.get(1), reviews.get(2)))
			// What comes out at the end. Needed here because the line ends with a transform
			.outputType(Panel.class)
			// Turn the steps into a graph
			.build();

		// The whole line becomes one agent: give it a Talk, get a Panel
		return GraphAgent.builder(graph).build();
	}

}

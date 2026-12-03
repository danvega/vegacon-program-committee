# VegaCon Program Committee

A panel of three AI reviewers reads talks submitted to VegaCon, a made-up conference for Java and Spring developers. Each reviewer asks one question: does the talk fit its track, will the audience get value from it, and would anyone pick it from the schedule? The reviewers are agents built with [Spring AI Agent](https://github.com/spring-projects-experimental/spring-ai-agent). They read the talk at the same time, and each returns a typed `Review` record instead of text you have to parse. Then a program chair, written in plain Java, accepts the talk or rejects it. On a close call, the app pauses and waits for the organizer, even if the app is stopped and started again.

## Tested with

Java 25, Spring Boot 4.2.0, Spring AI 2.1.0, Spring AI Agent 0.8.0.

## What you need

- JDK 25 or later. The repo has a `.sdkmanrc`, so `sdk env` switches to it.
- An OpenAI API key:

```bash
export OPENAI_API_KEY=your-key-here
```

## Run it

```bash
./mvnw spring-boot:run
```

This sends the first talk to the panel and prints the chair's verdict:

```text
Talk: Testing Spring Boot 4 apps with Testcontainers [SPRING]
Chair: ACCEPTED
```

## Try it

Pick a talk by its position in [`talks.json`](src/main/resources/data/talks.json), starting at 0. Talk 54 is a made-up talk sent to the wrong track:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--talk=54"
```

```text
Talk: Writing a Kubernetes operator in Go [JAVA]
Chair: REJECTED
```

Talk 55 is made up too, and vague on purpose, so it's a close call. The app shows the reviews and pauses:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--talk=55"
```

```text
Talk: Some lessons from Spring [SPRING]

Track fit: 4/5
  + Potential to deliver real-world advanced Spring lessons and practical production experience.
  - The abstract is vague and lacks concrete takeaways or a clear outline, making it hard to assess technical depth.
...
Average: 3.0/5. That's a close call, so the organizer decides.
Paused. To decide, run again with --talk=55 --accept or --talk=55 --reject
```

The app has stopped. Start it again with your answer:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--talk=55 --accept"
```

```text
Talk: Some lessons from Spring [SPRING]
Organizer: ACCEPTED
```

The run picks up where it paused. The reviewers are not asked again, so there are no new model calls.

The wording and scores change from run to run.

Run the tests. They use `ScriptedChatModel` in place of OpenAI, so they need no key:

```bash
./mvnw test
```

## Where to look

- [`Reviewers.java`](src/main/java/dev/danvega/committee/Reviewers.java): the three reviewers. Each is a `ChatClient` with its own instructions, wrapped by `ChatClientAgent.of(client, Review.class)`.
- [`ProgramCommittee.java`](src/main/java/dev/danvega/committee/ProgramCommittee.java): the graph. `AgentNodes.parallel` runs the reviewers as subagents at the same time, then the `chair` node decides. On a close call, a `conditionalEdge` leads to the `organizer` node, made with `AgentNodes.interrupt`, which pauses the run. `CheckpointFeature` saves the run after each step, in a `checkpoints` folder.
- [`Application.java`](src/main/java/dev/danvega/committee/Application.java): runs one talk. It catches the `InteractionRequiredException` of a paused run, and answers it later with `resumeResult`.
- [`Chair.java`](src/main/java/dev/danvega/committee/Chair.java): the chair. It averages the three scores: 4.0 or more is accepted, 2.5 or less is rejected, and anything in between goes to the organizer.
- [`ProgramCommitteeTests.java`](src/test/java/dev/danvega/committee/ProgramCommitteeTests.java): proves the reviewers run at the same time, and that a paused run can be answered after a restart, without a real model.

## Branches

| Branch | What it adds |
| --- | --- |
| `step-1` | One reviewer that checks the track and returns a typed `Review` |
| `step-2` | Three reviewers that read the talk at the same time |
| `step-3` | A chair, in plain Java, that turns the reviews into a verdict |
| `step-4` | A close call pauses the run until the organizer answers |

`main` holds the latest step.

## Good to know

- Spring AI Agent is incubating. Version 0.8.0 lives in `spring-projects-experimental` and the API may change before it joins Spring AI.
- The review is blind. `Talk` has no speaker field, so the model never sees who submitted it.
- The talks come from the VegaCon sample data. Talks 54 and 55 are made-up additions.
- Scores move a little from run to run, so a talk near 4.0 or 2.5 can land on either side.
- The talk number names the run (`talk-55`). Answering a talk that isn't paused fails with "has nothing to resume".
- A checkpoint is deleted when its run finishes. Delete the `checkpoints` folder to forget every paused run.
- The app uses OpenAI's Responses API with `gpt-6.2-astra`, set in `application.yaml`. Each talk costs three model calls.

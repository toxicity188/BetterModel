# Contributing to BetterModel

Fork the repository and open your pull request against `v3-dev`. Use present-tense [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) such as `fix:`, `feat:` or `docs:`.

## Before you open a PR

- Keep the diff focused on one problem. We reject PRs that include unrelated changes.
- State the type of change and explain why it's needed. Show the result with documentation, screenshots or a video.
- Run the relevant tests and builds with Java 25. CI runs `./gradlew build --stacktrace`. Tell us what you verified and what you couldn't test.
- Check the [review requirements](https://github.com/toxicity188/BetterModel/blob/v3/AI_POLICY.md#scope-and-review-requirements) even if you didn't use AI. Public API changes need a compatibility check. Engine changes require before-and-after profiles.

## AI assistance

We consider PRs regardless of how much code AI wrote. Name each model you used in the PR description and explain how you used it. You must understand the entire diff and be ready to discuss it. A maintainer may delegate the review to AI.

## License

Contributions are licensed under the [MIT License](../LICENSE.md).

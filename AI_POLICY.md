# BetterModel AI Contribution Policy

We consider AI-assisted pull requests even when AI wrote the entire patch. You don't need to estimate what percentage it wrote.

We used to reject PRs written mostly or entirely by AI because lengthy rewrites and unrelated edits made small fixes hard to review. AI tools have improved, and more contributors now use them. We've lifted the ban, but you still need to keep the diff focused and explain every change.

This policy covers code, documentation, issues and reviews. It applies to contributors and maintainers alike.

## Responsibility and disclosure

- Review the entire diff yourself. You must understand every change, explain why it works and discuss trade-offs. Stay available to answer questions and revise your work.
- In the PR description, name each AI model you used and say what it did. Include the version if available. If you used no AI, write `None`.
- In your own words, describe the problem, provide evidence and explain why your approach solves it. A reproduction, a failing test or an example of a missing feature can establish the need for a change.
- A maintainer may use AI to review your PR or delegate the entire review to AI.

## Scope and review requirements

Make the smallest change that solves the stated problem. We reject PRs with unrelated edits. Save unrelated formatting, renames and cleanup for a separate PR.

The following requirements apply to every PR, with or without AI. Classify changes by the behavior they affect. If a change affects both the public API and the engine, meet both sets of requirements.

### Internal implementation

We give you more leeway on internal changes in `core` and `platform`. Follow existing conventions, show how you tested the change and flag any effects on configuration, permissions or user-facing behavior.

For example, a command fix in `core` usually needs only a functional check. If it also changes how trackers update each tick, include engine profiles.

### Public API

Discuss large or breaking API changes with maintainers before you start. Keep additions small and explain why the existing API falls short.

- Show how the change affects a caller. Describe any changes to behavior, nullability or ownership.
- Check source and binary compatibility, compile affected consumers and update Javadoc. If the change breaks compatibility, include a migration example.

### Engine

Every engine change requires **before-and-after profiling data**, including bug fixes. This covers rendering, animation evaluation, tracking, entity synchronization and packet handling wherever that code lives.

- Compare the base and proposed revisions under the same reproducible workload. Record the revisions, server software, Minecraft and Java versions, hardware and profiler.
- Describe the scene, model complexity, active trackers, viewers and sampling duration. Attach or link both profiles and summarize relevant measurements, such as CPU time, allocations per tick or packet volume.
- Explain any regression and why the trade-off is necessary.

## Verification and communication

Run relevant builds and tests and verify the behavior on affected platforms. Report commands, results and untested environments. Never claim checks you did not run.

In issues, distinguish what you observed from what you suspect. Translation and writing assistance are welcome. Check responses before posting them. Get approval from maintainers before letting a tool submit issues, PRs or review comments unattended.

## Licensing and privacy

Only submit material you have the right to contribute under the [MIT License](LICENSE.md). Respect third-party licenses and attribution requirements. Do not send credentials, private code or personal data to AI services without authorization.

## Enforcement

Maintainers may request clarification or further verification and may close PRs that do not meet these requirements. Repeated or deliberate violations may lead to restrictions on participation.

# BetterModel Agent Guide

Applies repository-wide unless a more specific `AGENTS.md` applies.

## Code conventions

Use these skills when writing, reviewing, or modifying code.

- [Code formatting](.agents/skills/code-formatting/SKILL.md) covers shared source formatting and layout.
- [Java code style](.agents/skills/java-code-style/SKILL.md) covers Java language, API, and implementation conventions.
- [Kotlin code style](.agents/skills/kotlin-code-style/SKILL.md) covers Kotlin language, DSL, and implementation conventions.

Apply code formatting alongside the relevant language skill. For Gradle Kotlin DSL, apply both code formatting and Kotlin code style. Follow repository and module conventions and preserve existing contracts.

## Module boundaries

- `api` defines contracts, data models, parsing, pure logic, and domain exceptions. Keep platform and runtime types out of generic API contracts.
- `core` implements API contracts and owns shared orchestration, state, and external I/O. `core/bukkit-core` owns Bukkit integration shared by Bukkit platforms.
- `platform/*` binds runtime hooks and packages the platform distribution. Reuse shared implementations in `core`.
- `nms/*` contains Minecraft-version-specific protocol and low-level adapters. Keep adapter behavior equivalent across versions unless the underlying APIs require a difference.
- For cross-module features, start with the API contract, implement shared behavior in `core`, then bind it in the platform module. Use the existing contracts at module boundaries.

## Language and package layout

- Use Java 25 and Kotlin with the configured Gradle toolchain. Keep production sources under `api` Java-only, including its submodules. Kotlin DSL build scripts are allowed.
- Prefer Kotlin outside `api`. Keep Java where runtime interop requires it, such as mixins or accessors.
- Use the `kr.toxicity.model` package root and the existing module-specific suffixes. Introducing a language stack or code generator requires an explicit request.

## Java API conventions

- Use JetBrains `@NotNull` and `@Nullable` on applicable Java declarations, including record components and internal methods. Leave generic type arguments unannotated, including nested arguments. BetterModel treats these type arguments as non-null.
- Write public Javadoc in English. Include a usage example for public APIs and use the version policy in `gradle.properties` for new `@since` tags. Use established project terms such as Molang, `item_display`, and packet-based rendering.
- Declare explicit unchecked domain exceptions in `api` and reuse them from implementation modules. Adding a checked exception to the public API requires an explicit request.

## Compatibility

- Preserve public behavior by default. Treat changes to signatures, semantics, serialized data shape, configuration keys, and command contracts as breaking.
- Prefer deprecation with a transition period. When a breaking change is required, document its impact, migration path, and versioning intent.

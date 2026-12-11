---
name: kotlin-code-style
description: Use when writing or reviewing Kotlin/JVM code and APIs, including Java interoperability, nullability, KDoc, focused tests, and Kotlin-related Gradle packaging, CI, or IntelliJ inspections.
---

# Kotlin Code Style

Read applicable repository instructions, neighboring implementations, and callers. Follow the project's language versions, naming conventions, and module boundaries. Preserve Java code where integration or tooling requires it.

## Formatting

Apply the shared [code formatting skill](../code-formatting/SKILL.md)
when writing, reviewing, or modifying Kotlin sources and Gradle Kotlin DSL.

This skill defines Kotlin-specific language, API, DSL, and implementation
conventions. Shared formatting rules belong to the code-formatting skill.

## Kotlin Implementation and API Design

- Follow the project's separation of public contracts, shared logic, and implementation details. Keep platform-specific types and version-specific calls at the integration boundary when the architecture supports it. Reuse existing contracts before adding new ones.
- Prefer `val`, constructor `private val` for retained dependencies, and `private` or `internal` for implementation details. Use expression bodies for direct delegation or conversions and block bodies for validation, state changes, or multi-step work. Consider a `data class` for value carriers when generated equality and copying fit. Prefer an interface with default methods or delegation when shared state does not require a base class. Follow existing `object` conventions for singletons.
- Use named arguments for Boolean parameters where the declaration supports them, such as `overwrite = true`. Java methods do not support Kotlin named arguments. Use existing factories and choose names that reflect distinct operations and inputs. Use default arguments for Kotlin callers when appropriate, then check the Java-visible overloads and binary signatures before changing a shared entry point.
- Keep receiver scope short. Use a labeled return to exit a lambda locally and give nested lambdas descriptive parameter names when `it` becomes ambiguous. Make mutation and I/O apparent at the call site.
- `val` prevents reassignment. A read-only collection interface limits the operations exposed to the caller. Check backing state before promising immutability. Preserve the existing contract for live views, snapshots, ordering, and caller-owned mutable values.
- Preserve lifecycle, cancellation, failure propagation, and thread affinity. For shared state updated concurrently, verify that compound updates are atomic where required, changes are visible to readers, and cleanup works after failure or cancellation. When several adapters implement one contract, compare their observable behavior and retain differences required by their runtimes.

## Properties, Scope Functions, and DSLs

- Use properties for cheap reads of state or derived values. Use functions for operations with significant work or side effects. Preserve getter behavior and JVM accessors when changing public properties.
- Choose a scope function for the receiver and result needed at the call site. Use `apply` for receiver configuration and `let` to transform a value. Avoid nesting implicit receivers when their members become ambiguous.
- Use receiver lambdas for DSLs that configure one object. Use `@DslMarker` when nested receivers would expose operations at the wrong level. Prefer explicit parameters when multiple objects are needed.

## Delegation and Coroutines

- Use interface delegation for forwarding behavior and property delegation for an established access policy. Preserve initialization timing and document when delegated access performs work.
- Keep concurrent work in its owning coroutine scope. Preserve cancellation and dispatcher requirements. Propagate cancellation when catching broad failures and keep blocking work off dispatchers that cannot tolerate it.

## Extension Functions at Java Boundaries

- Add a small top-level extension when a recurring Java operation reads more clearly on its receiver. Reuse standard-library and project extensions first. Choose the narrowest receiver and visibility that serve the callers. Keep shared extensions near related conversions and local helpers private when possible.
- Give Java `Stream` collectors Kotlin-style terminal names. For example, `fun <T> Stream<T>.toMutableSet(): MutableSet<T> = collect(Collectors.toCollection { LinkedHashSet<T>() })` gives callers a mutable set in encounter order for ordered streams. Choose distinct names for live views and independent copies. Document guarantees such as unmodifiability or null rejection when they matter.
- Preserve laziness until a terminal operation and keep the stream single-use. Check encounter order, duplicate handling, nullability, and parallel behavior. State who closes a resource-backed stream. Reuse an existing sequence conversion when callers need Kotlin lazy operators and the conversion fits the stream's lifecycle.
- Check for Java members with the same name. Members take precedence over extensions, and extension overloads resolve from the receiver's declared type. Keep the bridge thin and make validation, mutation, and I/O apparent at the call site.

## Nullability and Java Interop

- Read the Java declaration, annotations, and implementation before choosing `T` or `T?` for a Kotlin override. Handle platform types at the boundary. Preserve the distinction between missing input, a supported fallback, and malformed input. Use safe casts when a subtype is optional and keep Elvis defaults consistent with the existing contract.
- Use Kotlin nullability in Kotlin code. Avoid `!!` when a guard, fallback, or explicit invariant check states the contract. Use `require` for argument constraints and `check` for invalid state where those exception types fit the contract. Reuse explicit exception types for known failures. Preserve causes when wrapping and record useful context when recovering at a boundary.
- Preserve Java interface method signatures, existing JVM names, and SAM targets. Use an explicit lambda shape when overloads accept different callback signatures. Check representative Java callers when a Kotlin signature, default, or callback changes.

## KDoc and Java API Documentation

- On exposed Kotlin declarations, describe caller-visible behavior first. Document absence, ownership, side effects, thread requirements, and failure behavior when the signature leaves them unclear. Use KDoc symbol links and tags such as `@param`, `@return`, and `@throws` where they add information. Describe exceptional completion on the returned async operation.
- Preserve existing `@since` values and follow the repository's version policy for new public APIs. Update Java contracts in Javadoc and follow local documentation language, tag, and example conventions. Validate changed documentation with the project's documentation tasks when configured. Compile a consumer example when the call shape or exposed types change.

## Tests

- Use the project's test framework and assertion style. Add a focused regression case when needed. Exercise the normal entry point and name the test for the condition and behavior. For asynchronous tests, await completion with a timeout.
- Resolve actual project paths in multi-module builds. Run the affected module's compile and test tasks first. Compile affected Java consumers and other implementations when changing a shared contract. Verify environment-dependent behavior with the built artifact on the affected runtime when feasible. Report build and runtime checks separately.
- If relevant tests are unavailable, run the closest build or static analysis check and report the verification limit. Keep any regression fixtures focused and reuse the existing test framework.

## Gradle Dependencies, Packaging, and CI

- For Gradle projects, reuse the Wrapper and existing dependency version management and build conventions. Where the build distinguishes dependency scopes, use `api` for dependencies consumers need to compile, `implementation` for internal dependencies, and `compileOnly` for runtime-provided dependencies that need no consumer compile exposure. Follow the project's packaging setup when the distribution must bundle a dependency.
- Reuse the Kotlin standard library, JDK, and existing dependencies before adding a library. When adding one, justify its purpose, scope, size, and maintenance cost. Use the project's existing centralized version management.
- For packaging edits, inspect the distribution produced by the existing task. Use `jar tf` to confirm required classes and metadata and detect accidentally bundled runtime dependencies. For publication or CI edits, follow the current workflows and validate affected artifacts locally when feasible. Publish only with explicit authorization.

## IntelliJ IDEA Static Analysis

- Sync Gradle with the configured JDK. Inspect affected Kotlin and Java sources and any relevant Kotlin DSL. Exclude generated output. Trace nullable overrides, Java platform types, and possibly unused callbacks to their consumers before applying fixes. Account for reflective or runtime registration when reviewing an unused finding.
- Rerun the same inspection scope when available, then run relevant Gradle checks and `git diff --check`. Report which checks ran and any blocker.

## Changes and Conventional Commits

- Keep changes focused and favor a compatible addition when it solves the task. Reuse existing code before introducing abstractions and require evidence for performance work. Keep unrelated cleanup and mechanical formatting separate. Explain the reason for the change and list affected modules, compatibility impact, and verification in the PR.
- If asked to commit, inspect `git diff --cached` and use `<type>(<scope>): <imperative summary>`, with scope when useful. For incompatible changes, include `!` and a `BREAKING CHANGE:` footer that explains impact and migration.

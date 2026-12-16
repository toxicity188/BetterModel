---
name: java-code-style
description: Use when writing or reviewing Java code and public APIs, especially record-based data models, Stream transformations, functional composition, nullability, Javadoc, focused tests, and Java-related Gradle or IntelliJ checks.
---

# Java Code Style

Read applicable repository instructions, neighboring models, and callers. Follow the project's Java baseline, annotation conventions, build tools, and documentation language.

## Formatting

Apply the shared [code formatting skill](../code-formatting/SKILL.md)
when writing, reviewing, or modifying Java sources.

This skill defines Java-specific language, API, and implementation
conventions. Shared formatting rules belong to the code-formatting skill.

## Data Models and Accessors

- Prefer records for fixed groups of values with predictable equality. Use sealed interfaces with record implementations for a closed set of variants when the Java baseline supports them. Keep implementation visibility as narrow as callers allow. Use `var` for locals when the initializer makes the type clear and local style permits it.
- Declare classes `final` when inheritance is unintended. Prefer composition for reuse. When a singleton is required, consider an enum if its lifecycle and API fit.
- Let the canonical constructor enforce invariants that apply to every instance. Keep construction from distinct representations explicit with focused factories such as `parse(String)` or `load(Path)`. Share validation and conversion across overloads. Consider a builder only when optional combinations make call sites hard to read.
- Prefer `of(...)` for direct value construction when it matches local conventions. Put an interface-based API's factory on the interface when practical. Prefer existing primitive-specialized collections for primitive keys or values when their contracts fit.
- Override a generated record accessor using its component name and `@Override` when callers need a stable default or a defensive copy. Keep the override small. For example, a nullable input component `options` can expose an empty collection through `options()` when missing and empty have the same meaning to readers. Document the stored input on the record component and the effective result on the accessor. Use `getX()` when an existing interface or framework requires it.
- Choose where normalization belongs. Normalize during construction when equality, hashing, and reconstruction from accessor values should observe the normalized value. If an accessor exposes a default while the backing component keeps its original value, verify the effect on generated equality, hashing, serialization, and reconstruction. Preserve the distinction between absent and malformed input.
- Define ownership of arrays and collections on input and output. For snapshots, test that caller mutations cannot change the stored value. For a live view, document which backing changes are visible. Records provide shallow immutability, so check mutable components separately.

## Streams and Function Composition

- Put data conversion on the source type when it owns the conversion. Build clear Stream stages with `filter` for selection, `map` for one-to-one conversion, and `flatMap` for nested or recursive values. Prefer named methods and method references when they improve readability. Use a loop when the operation centers on ordered mutation, checked failures, or coordinated state.
- Choose the terminal operation to match the contract. Preserve encounter order where observable. Make duplicate-key handling explicit when collecting a map. Check the result's null and mutability guarantees. Keep transformations free of incidental side effects. Use a terminal action or an explicit loop for effects the caller depends on.
- Represent behavior as a functional interface when callers supply an operation evaluated later. Give it one descriptive abstract method, accept the runtime context explicitly, and put composable operations in default methods where useful. A default `map` operation can return a new function that evaluates the source and applies the transformation to its result. Keep factory methods close to the contract and reuse standard functional interfaces when their signatures fit.
- Represent constant behavior with a record when it has value semantics. Evaluate constant inputs early only when the operator is pure and moving evaluation preserves failure timing and numeric behavior. Reuse a shared identity or constant when the contract permits it. Use primitive functional types when the codebase already supports them and boxing matters.

## Nullability and Annotations

- Read the parent declaration, documentation, and implementation together. An override must accept all inputs allowed by the parent and uphold its return guarantees. Follow local annotation syntax and distinguish nullability of a container from nullability of its contents.
- Use contracts only for properties the implementation guarantees. Account for side effects when declaring purity. Distinguish mutable results, unmodifiable views, and independent snapshots. Treat asynchronous completion and the returned operation as separate nullability and failure contracts.
- Where JetBrains annotations are used, reserve `@Contract` for proven relations, purity, or mutation behavior. Match `@Unmodifiable` and `@UnmodifiableView` to whether the result is an unmodifiable value or a view of mutable backing state. A pure method can still return a mutable value.
- For an annotation-only change, verify guarantees against the implementation, overrides, and callers. Preserve signatures, algorithms, and runtime behavior. Run relevant compilation, tests, Javadoc, and `git diff --check`. Report discrepancies and unresolved contracts.
- Reuse explicit exception types for known failures. Preserve the cause when wrapping a failure and record useful context when recovering at a boundary.

## Public API Javadoc

- Start with caller-visible behavior. Document input constraints, absence, ownership, mutability, and thread safety when the signature leaves them unclear. Use `@param` on the record to document its components and `@return` to describe non-void public results. Use `@throws` for failures during the call and describe asynchronous failures on the returned operation.
- Preserve introduction versions and follow the project's `@since` policy for new declarations. For a bulk audit, establish the affected declarations and release baseline before editing. Compile representative consumer examples and run the configured Javadoc task for changed public docs.

## Tests

- Use the existing test framework. Reproduce defects through the normal entry point. Cover the changed contract with focused cases, such as defaults, duplicate keys, ordering, mutable input, or deferred evaluation. Use parameterized tests when cases differ only in input. Await asynchronous results with a timeout.
- Run affected module tests first. Compile representative consumers of changed public APIs and verify environment-dependent behavior with the built artifact where feasible.
- If relevant tests are unavailable, run the closest build or static analysis check and report the verification limit. Keep any regression fixtures focused and reuse the existing test framework.

## Gradle Dependencies, Packaging, and CI

- Reuse the Wrapper, version management, and build conventions. In a Java Library build, use `api` for dependencies consumers need to compile, `implementation` for internal dependencies, and `compileOnly` for dependencies needed only at compile time. Consider `compileOnlyApi` when consumers need the dependency at compile time and the runtime provides it.
- Reuse the JDK and existing libraries before adding a dependency. When adding one, justify its purpose, scope, size, and maintenance cost. Use the project's existing centralized version management.
- For packaging changes, inspect the intended distribution with `jar tf` and check required classes, metadata, and accidental copies of runtime dependencies. For publication or CI changes, keep the project's Java baseline, release triggers, credentials handling, and verification tasks. Validate local artifacts before publishing and publish remotely only with explicit authorization.

## IntelliJ IDEA Static Analysis

- Sync the build with the configured JDK. Inspect the affected production, test, and build sources. Exclude generated output. Trace findings through callers and overrides, including entry points reached through reflection or runtime registration.
- Rerun the same inspection scope when available, then run relevant build checks and `git diff --check`. Report checks that ran and blockers separately.

## Changes and Conventional Commits

- Keep changes focused and favor a compatible addition when it solves the task. Reuse existing code before introducing abstractions and require evidence for performance work. Keep unrelated cleanup and mechanical formatting separate. Explain the reason for the change and list affected modules, compatibility impact, and verification in the PR.
- If asked to commit, inspect `git diff --cached` and use `<type>(<scope>): <imperative summary>` where Conventional Commits apply. For an incompatible change, use `!` and a `BREAKING CHANGE:` footer that explains impact and migration.

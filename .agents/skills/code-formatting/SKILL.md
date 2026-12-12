---
name: code-formatting
description: Use when writing, modifying, reviewing, or reformatting source code and build scripts. Defines shared conventions for whitespace, indentation, line wrapping, declarations, expressions, blocks, member separation, and imports across Java, Kotlin, and other applicable languages.
---

# Code Formatting

Follow explicit repository formatting requirements and respect the language's grammar and idioms. Use these defaults where they apply.

## General Layout

- Use UTF-8, LF line endings, and a final newline. Remove trailing whitespace from source layout.
- Indent blocks and continuations by four spaces per level. Use spaces instead of tabs where the language permits.
- Wrap at meaningful boundaries as complexity warrants. Enforce a maximum line length only when the project specifies one.
- Avoid deep continuation indentation, excessive wrapping, and padding to align variable names, assignments, or arguments with an opening delimiter or first argument.

## Declarations and Delimited Lists

Put each field on its own line in declarations that define multiple independent fields, such as Java records and Kotlin primary constructors with properties. Keep short, simple parameter and argument lists on one line when readable.

When wrapping a list, keep the opening delimiter on the declaration or call line. Give each item its own line with one continuation level. Put the closing delimiter on a separate line aligned with the construct that opened the list. Keep any syntactically attached suffix on the closing line. Follow language grammar and project policy for trailing commas.

Apply the same item layout to multiline parameters, call and factory arguments, collection elements, enum constants, annotation arguments, and complex generic lists. For lists without delimiters, use the language's own syntax.

```java
public record CanvasDefinition(
    Integer width,
    Integer height,
    List<Node> elements
) {}

return new CanvasDefinition(
    width,
    height,
    elements
);
```

```kotlin
data class CanvasDefinition(
    val width: Int,
    val height: Int,
    val elements: List<Node>
)
```

## Compound Expressions

Wrap long conditions, loop tests, predicates, return expressions, arithmetic, and assignments at meaningful subexpressions. Start continuation lines with the logical or other binary operator where the grammar permits. Keep short, closely related terms together.

```java
if (layout.kind == Kind.CONFIRMATION && buttons.size() != 2
    || layout.kind == Kind.NOTICE && buttons.size() > 1
    || layout.kind == Kind.MULTI_ACTION && buttons.isEmpty()) {
    throw new IllegalArgumentException("Invalid layout button count");
}
```

## Token Spacing

- Use a space after commas when the next token is on the same line. Use spaces around binary and assignment operators and lambda or branch arrows. Put a space before a block's opening brace and between a control-flow keyword and its opening parenthesis.
- Omit padding inside parentheses and generic delimiters. Omit spaces between a function name and its call parenthesis, between a unary operator and its operand, and around member-access operators.
- In Java, use a space after a cast and on both sides of ternary `?` and `:` and the enhanced `for` colon.
- In Kotlin, use a space after the type-annotation colon and on both sides of a supertype colon. Use spaces around `as`, `as?`, `is`, `!is`, `in`, and `!in`. Keep the nullable suffix `?` attached to its type and omit padding around `?.` and `!!`.
- Treat whitespace inside strings, regular expressions, text blocks, and raw strings as data.

## Control Flow and Bodies

- Use braces where the language uses brace-delimited blocks if a control-flow condition or body wraps, or if the body contains multiple statements. Expand braced control flow across lines. Allow a short, clear guard with a single early return or throw on one line where the language permits it.
- Expand nonempty block bodies of functions, constructors (including compact constructors), initializers, accessors, and nested types. Put each statement on its own line, including in multi-statement lambdas. Use the same layout for multi-statement DSL blocks.
- Keep empty types, empty blocks, and no-op lambdas compact when appropriate. Keep concise native expressions, including expression-bodied functions and accessors, expression-based control flow, and simple lambdas. Indent nested DSL blocks to show their hierarchy.

```java
if (closed) return;
if (maxLength < 1 || maxLength > 1024) {
    throw new IllegalArgumentException("Invalid input length");
}
```

```kotlin
fun canvas(scene: CanvasLayout) = canvas(scene, emptyMap())

val isReady: Boolean
    get() = renderer.isReady

dependencies {
    implementation(libs.example)
    testImplementation(libs.junit)
}
```

## Member Separation

Separate independent functions, methods, constructors, and nested types with one blank line. Group related fields and properties. Keep related overloads and other closely related members adjacent. Use blank lines to distinguish member groups and remove repeated blank lines. Keep annotations attached to their declarations.

## Chains and Lambdas

Break complex method chains, builders, and transformation pipelines into meaningful stages. Start each wrapped stage with its member-access operator when the grammar permits. Keep short chains on one line.

```kotlin
return groups.values
    .filterNotNull()
    .map { group ->
        validate(group)
        group.flatten()
    }
    .toList()
```

## Imports

- Import names used in source instead of spelling out qualified names when resolution stays the same. Use qualified names or import aliases when needed to resolve collisions.
- Remove unused and duplicate imports. Follow project grouping, ordering, and wildcard import policy. Use static imports when the symbol's origin is clear.
- Check that changes preserve symbol binding, including overload and extension function resolution.

## Comments and Documentation

Keep comments close to the code they describe and match the surrounding indentation. Attach documentation comments directly to their declarations or annotations. Format paragraphs and lists consistently and retain multiline structure where it aids reading. Preserve license headers, tool directives, embedded examples, markup, and meaningful whitespace. Follow language-specific guidance for documentation content and API contracts.

## Preserve Semantics

Preserve evaluation order, operator precedence, short-circuit behavior, initialization order, name resolution, exception behavior, side effects, literal values, public signatures, and serialization contracts. Keep declarations in their original order where order affects execution. Keep formatting changes separate from redesigns. Leave abstractions, dependencies, data structures, and implementation strategies intact during formatting.

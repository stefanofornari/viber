# Coding Standard

## Purpose
This document defines the coding conventions for the Viber project.

## General Principles
- Prefer clear, readable, and maintainable code.
- Use OOP to model the domain and behaviour
- Keep components small and focused.
- Favor composition over duplication.
- Write code that is easy to test.
- Keep UI logic separated from configuration and navigation logic where practical.

## Java Conventions
- Follow standard Java naming conventions for classes, methods, fields, and packages.
- Use descriptive names for public APIs.
- Keep methods short and single-purpose.
- Prefer immutable data where practical.
- Use explicit types when it improves readability.
- Use final variables by default
- Write class and method javadocs
- Use modern fieldName() and fieldName(value) instead of getFieldName() and setFieldName()
  for getters and setters of fields
- Use lazyjava library (see library/lazyjava/getting-started.md):
  - Use annotations to validate parameters at runtime
  - Use `Safe` from `lazyjava-core` for null-safe utilities and validation when it preserves behavior and makes the code clearer. Its helpers are default instance methods: classes that use them should `implement Safe` and call the methods directly; do not use static imports.
  - Prefer `safe(value, consumer)` or `ifNotNull(value, runnable)` for simple work guarded by a null check. Use `requireNonNull`, `requireFullyNonNull`, `requireNonEmpty`, or `requireNonBlank` only when their validation and exception behavior matches the intended contract.
  - Keep explicit null checks for early returns, value/default selection, compound conditions, checked-exception handling, or other control flow that `Safe` would obscure or cannot express.

## JavaFX Conventions
- Keep UI construction separate from business logic when possible.
- Prefer reusable components for embeddable UI parts.
- Avoid hard-coding provider-specific behavior into the core component.
- Ensure UI state changes are predictable and testable.

## Testing Conventions
- Use JUnit 5 for tests.
- Use AssertJ with BDD style assertions via `then()` rather than `assertThat()`.
- Use TestFX for JavaFX UI testing.
- Support headless test execution.
- Test names must use snake_case format.
- Prefer behavior-focused test names.
- Use snake_case naming only for test method names.

## Documentation Conventions
- Keep scope and framework documents aligned with implementation decisions.
- Document public component behavior and configuration expectations.

## Static Methods and Classes
- Avoid static methods unless for specific needs (e.g. a singleton)
- If some logic makes sense to be implemented as a standalone function, prefer
  using an interface with default methods rather than static methods.

## Checking for null and safely running code on variables

Use `ste.lazyjava.safe.Safe` (from `lazyjava-core`, see library/lazyjava/getting-started.md) as described in the lazyjava conventions above. Its helpers are default methods: `implement Safe` and call them directly, without static imports.

- `ifNotNull(obj, () -> { ... })` — runs the Runnable if `obj` is **not null**.
- `ifNull(obj, () -> { ... })` — runs the Runnable if `obj` is **null**.
- `ifNull(obj, () -> { ... }, () -> { ... })` — runs the first Runnable if `obj` is **null**, otherwise the second.
- `safe(obj, (val) -> { ... })` — runs the Consumer with `obj` only if `obj` is **not null**.

For argument validation:
- `requireNonNull(obj, paramName)` — throws `IllegalArgumentException` with `paramName` if `obj` is **null**.
- `requireFullyNonNull(array|list, paramName)` — throws if the collection or any of its elements is **null**.
- `requireNonEmpty(str, paramName)` — throws if `str` is **null or empty**.
- `requireNonBlank(str, paramName)` — throws if `str` is **null, empty, or whitespace-only**.

### Keywords
- coding-standard
- java
- javafx
- testing

# Development Framework

## Purpose
This document defines the development framework and workflow for the Viber project.

## Technology Stack
- Java
- JavaFX
- CommonsFX (`org.commonsfx`)
- AtlantaFX
- Maven
- JUnit 5
- TestFX
- AssertJ

## JavaFX
- use fxml descriptors whenever possible

## TDD Development Workflow
- Follow a TDD workflow.
  1. Write failing tests before implementation and check they fail
  2. Write the minimal production code to pass the test
  3. Run the test and refactor the code until it passes
  4. Check the scope is satisfied and if not reiterate from 1
- Use JUnit 5 for unit and integration tests.
- Use TestFX for JavaFX UI tests.
- Support headless execution for automated test runs.
- Use AssertJ BDD assertions with `then()`.

## Web access and web access mocking
- Whenever an HTTP client is needed to fetch a URL, prefer JDK HttpClient over otehr libraries and implementations
- If mocking a URL is needed and JDK HTTP Client is used, use xtest's mocking capabilities as described in library/xtest/HOWTOStubHttpClient.md

## Build and Execution
- Use Maven as the build tool.
- Keep the project build reproducible and automation-friendly.
- Ensure tests can run in CI without a graphical desktop session.

### Keywords
- development-framework
- tech-stack
- maven
- tdd

# Project Name: Simple Calculator
**Version:** 0.1.0

## Overall Description
A cross-platform desktop calculator application built with JavaFX. The application allows users to input mathematical expressions via a graphical button grid or keyboard. It evaluates basic arithmetic expressions supporting operator precedence and grouping via parentheses. The application follows a "single-line expression" model where the user builds a string and triggers the calculation via the ENTER key or a "=" button.

**Key Decisions:**
- **Evaluation**: The app will use a standard mathematical expression evaluator (supporting `+`, `-`, `*`, `/`, and `()`).
- **Error Handling**: Division by zero or syntax errors (e.g., `((1+2)`) will display a "Simple Error" message in the result area.
- **Interaction**: Hybrid input (UI buttons + Keyboard).

## In-Scope Capabilities
* **User Interface (JavaFX)**:
  - [ ] A modern, clean layout containing an expression display area and a button grid.
  - [ ] Responsive layout that works across Windows, macOS, and Linux.
  - [ ] Visual feedback for button presses.
* **Expression Input**:
  - [ ] Support for digits `0-9` and decimal points.
  - [ ] Support for basic operators: addition (`+`), subtraction (`-`), multiplication (`*`), and division (`/`).
  - [ ] Support for grouping using open `(` and close `)` parentheses.
  - [ ] Ability to input via on-screen buttons.
  - [ ] Ability to input via physical keyboard.
  - [ ] Real-time update of the "current expression" display as the user inputs.
* **Calculation & Logic**:
  - [ ] Expression evaluation triggered by the ENTER key or the `=` button.
  - [ ] Adherence to standard mathematical order of operations (BODMAS/PEMDAS).
  - [ ] Display of the final result in the expression area or a dedicated result field.
* **Error Handling**:
  - [ ] Detection of unbalanced parentheses.
  - [ ] Detection of division by zero.
  - [ ] Display of a concise error message (e.g., "Error") when an invalid expression is evaluated.

## Out-of-Scope / Future Enhancements
* **Advanced Math**: Trigonometry, logarithms, or square roots.
* **Memory Functions**: M+, M-, MR, MC.
* **History**: A log of previous calculations.
* **Variable Support**: Ability to define and reuse variables.
* **Scientific Notation**: Handling of very large/small numbers via `e` notation.

## Technical Context & Infrastructure
* **Development Toolchain**: Java JDK (compatible with JavaFX), Maven or Gradle.
* **Target Systems/Platforms**: Windows, macOS, Linux.
* **Project Reference Docs**:
  - Coding Standard: `TBD`
  - Development Framework: JavaFX

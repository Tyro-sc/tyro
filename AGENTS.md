# AGENTS.md

Context and working guidelines for AI coding agents working on **Tyro** (`Tyro-sc/tyro`).

## Project Overview

**Tyro** is an open-source (Apache 2.0) functional web UI testing framework written in **Groovy** targeting **Java 17+**. It models web UIs as semantic, technology-independent components (`Button`, `Form`, `Field`, `Dropdown`, `ListBox`, `DataGrid`, etc.) with an expressive Groovy DSL and Hamcrest matchers.

Companion repository: `Tyro-sc/documentation` (AsciiDoc reference documentation with executable Groovy test snippets).

## Module Architecture & Design Boundaries

Multi-module Maven project (`sc.tyro:tyro`):

- **`core` (`tyro-core`)** — Technology-agnostic core API.
  - **MUST remain 100% WebDriver / Selenium independent.** Never add Selenium dependencies or imports to `core`.
  - `sc.tyro.core.Tyro`: Intentionally the single static DSL/factory facade (`import static sc.tyro.core.Tyro.*`). Do not split its public static entry-point surface into separate classes.
  - `sc.tyro.core.component.*`: Abstract semantic UI components (`Component`, `Button`, `Form`, `Item`, `DataGrid`, `Field`, etc.).
  - `sc.tyro.core.support.*`: Capability and state interfaces (`Checkable`, `Selectable`, `LabelSupport`, `ValueSupport`, etc.).
  - `sc.tyro.core.hamcrest.*`: Hamcrest `StateMatcher` and `PropertyMatcher` implementations (including `CollectionPropertyMatcher` base class).
  - `sc.tyro.core.internal.*`: Groovy extension methods (`GroovyExtensions`) and polling (`Wait`).
  - `sc.tyro.core.Config`: Global configuration and `ClassGraph` package scanning (`Config.scan(...)` → `Config.componentTypes`).
- **`web` (`tyro-web`)** — Selenium WebDriver adapter and HTML5 bundle.
  - `sc.tyro.web.*`: `SeleniumProvider`, `WebBundle`, `KeyConverter`, `CssIdentifier`, `SeleniumScreenshotProvider`.
  - `sc.tyro.bundle.html5.*`: Concrete HTML5 component implementations annotated with `@CssIdentifier`.
  - **Do not use `ClassGraph` directly in `tyro-web`**; `SeleniumProvider` resolves component selectors from `Config.componentTypes`.

## Functional UI Modeling Guidelines

- **Business & user-facing value first:** Only model UI elements, states, properties, and actions that a real user can see, interact with, or assert on in functional UI tests. Do **not** implement non-visual or purely technical HTML elements with no business value (e.g. `input[type=hidden]`, `<head>`, `<meta>`, `<link>`, `<script>`, `<style>`, `<template>`, `<slot>`).
- **UI domain abstractions over raw HTML:** Model structural HTML sub-elements under their parent UI abstraction rather than as standalone components (for example, `<caption>`, `<thead>`, `<tbody>`, `<tfoot>`, `<colgroup>`, `<col>` belong under the `DataGrid` / `Table` umbrella).
- **Documentation sync:** When adding, renaming, or changing HTML5 components, states, properties, or actions in `tyro-web`, keep `src/docs/asciidoc/html5-core.adoc` in `Tyro-sc/documentation` up to date.

## Tech Stack & Compatibility Rules

- **Java:** Targets **Java 17** (`maven.compiler.source=17`; CI runs Liberica JDK 17). Do **not** upgrade dependencies to versions requiring Java 21/25+ (for example, ClassGraph `6.x` targets Java 25 — stay on `5.x`).
- **Groovy:** `6.0.1` (`org.apache.groovy:*`), compiled with `gmavenplus-plugin` (invokedynamic enabled).
- **Selenium:** `4.55.0` (scoped to `tyro-web`).
- **Testing & Quality:** JUnit 6, Hamcrest, Mockito, Javalin + WebDriverManager (Dockerized Chrome/Firefox in `tyro-web` integration tests), JaCoCo (configured in parent `pom.xml`), CodeNarc, and `license-maven-plugin`.

## Codebase Gotchas

- **Apache 2.0 license headers:** Every new `.groovy` file (main and test) must include the standard Apache 2.0 license header; `license-maven-plugin` enforces this during the build.
- **Explicit Groovy assertions:** Always use `assert`, Hamcrest `assertThat`, or `should { ... }` in tests — bare `==` expressions in Groovy do not fail tests.
- **Groovy non-static inner classes:** `Component.asType(Class)` uses `clazz.metaClass.invokeConstructor()` rather than Java's `getDeclaredConstructor().newInstance()`, because tests and user code define domain components as non-static Groovy inner classes.
- **Hamcrest `TypeSafeMatcher` type erasure:** Generic `PropertyMatcher<S>` subclasses must pass the concrete `Class<S>` to `super(expectedType)` so Hamcrest's runtime type check does not erase to `Object`.
- **Stateless matchers:** Matchers are retried by `Wait.waitUntil` and may be reused across components — keep expectations immutable (defensive copy) and do not cache per-component evaluation results across calls.
- **ClassGraph 5.x:** Requires explicit `.enableClassLoaders(...)` and `.enableNonSystemModules()`, uses `getAllSubclasses(...)`, and returns metadata only (no `loadClasses()`). `Config.scan()` collects caller/context/module-layer loaders via `StackWalker` and loads classes with `Class.forName(name, false, loader)`.

## Common Commands

- **Build & run all `core` unit tests (fast, no browser/Docker required):**
  ```bash
  ./mvnw clean package -pl core
  ```
- **Compile all modules + run license and CodeNarc checks:**
  ```bash
  ./mvnw test-compile license:check codenarc:codenarc -pl .,core,web
  ```
- **Run specific test class(es) across modules:**
  ```bash
  ./mvnw test -pl .,core,web -Dtest="ConfigTest,KeyConverterTest" -Dsurefire.failIfNoSpecifiedTests=false
  ```
- **Full build including browser tests (requires Docker or local Chrome/Firefox):**
  ```bash
  ./mvnw clean package
  ```

## Git & PR Conventions

- Use **Conventional Commits** (`feat:`, `fix:`, `refactor:`, `chore:`, `test:`, `docs:`) — releases are managed by `release-please`.
- Always create a feature branch off `main` and open a pull request; never push directly to `main`.
- Verify `license:check` and unit tests pass before pushing.

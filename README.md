<div align="center">

[![Chrome Tests](https://github.com/Tyro-sc/tyro/actions/workflows/chrome.yml/badge.svg)](https://github.com/Tyro-sc/tyro/actions/workflows/chrome.yml)
[![Firefox Tests](https://github.com/Tyro-sc/tyro/actions/workflows/firefox.yml/badge.svg)](https://github.com/Tyro-sc/tyro/actions/workflows/firefox.yml)
[![codecov](https://codecov.io/gh/Tyro-sc/tyro/graph/badge.svg?token=0PDV6IIKR5)](https://codecov.io/gh/Tyro-sc/tyro)
[![Maven Central](https://img.shields.io/maven-central/v/sc.tyro/tyro-web.svg)](https://central.sonatype.com/artifact/sc.tyro/tyro-web)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-blue.svg)](https://adoptium.net/)
[![Groovy 6](https://img.shields.io/badge/Groovy-6.0.1-4298B8.svg)](https://groovy-lang.org/)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-green.svg)](./LICENSE)

# Tyro

**An expressive, Groovy-based functional web UI testing framework targeting Java 17+.**

[Documentation](https://doc.tyro.sc) · [Starter Templates](https://github.com/Tyro-sc/tyro-starters) · [Changelog](./CHANGELOG.md)

</div>

---

## Overview

**Tyro** lets you write readable, resilient functional UI tests by modeling web interfaces as **semantic, technology-independent components** (`Form`, `Field`, `Dropdown`, `Button`, `DataGrid`, `ListBox`, etc.) rather than brittle CSS/XPath selectors.

- **Expressive Groovy DSL:** Natural actions and expectations (`visit`, `fill ... with ...`, `on ... select ...`, `should { ... }`) imported from a single facade (`sc.tyro.core.Tyro`).
- **Built-in waiting & Hamcrest matchers:** Assertions automatically poll until conditions are met or the configured timeout expires.
- **Technology-agnostic core:** `tyro-core` has zero Selenium dependencies, keeping domain components and specifications decoupled from the underlying driver.
- **HTML5 & Selenium ready:** `tyro-web` ships a Selenium WebDriver adapter and a comprehensive HTML5 component bundle out of the box.
- **Extensible:** Easily add custom domain components, matchers, or design-system bundles.

---

## Quick Example

```groovy
import org.openqa.selenium.chrome.ChromeDriver
import sc.tyro.web.WebBundle
import static sc.tyro.core.Tyro.*

var webDriver = new ChromeDriver()
try {
    WebBundle.init(webDriver)

    visit 'https://tyro-sc.github.io/tyro-starters/'

    heading('Login Form').should { be visible }

    var email = field('Email')
    var password = field('Password')
    var languages = dropdown('Language')

    fill email with 'my@email.org'
    fill password with '123456'
    on languages select 'FR'

    email.should { have value('my@email.org') }
    password.should { have value('123456') }
    languages.should { have selectedItem('FR') }
} finally {
    webDriver.quit()
}
```

---

## Installation

Tyro requires **Java 17+** and **Groovy 6**. Add `sc.tyro:tyro-web` (which brings in `tyro-core`, Selenium WebDriver support, and the built-in HTML5 bundle) to your test dependencies:

### Maven (`pom.xml`)

```xml
<dependency>
    <groupId>sc.tyro</groupId>
    <artifactId>tyro-web</artifactId>
    <version>1.8.0</version>
    <scope>test</scope>
</dependency>
```

### Gradle (`build.gradle`)

```groovy
testImplementation 'sc.tyro:tyro-web:1.8.0'
```

> **Tip:** If you are authoring a technology-agnostic domain layer or a custom non-WebDriver bundle, depend on `sc.tyro:tyro-core` directly.

### Quick Start with Templates

Want a working test suite in minutes? Check out **[Tyro Starters](https://github.com/Tyro-sc/tyro-starters)** for ready-to-run Maven templates with **JUnit 6**, **Cucumber 8**, and **WebDriverManager**.

---

## Modules

| Module | Artifact | Description |
| :--- | :--- | :--- |
| [`core`](./core) | `sc.tyro:tyro-core` | Technology-agnostic API: `Tyro` DSL facade, semantic components, capability/state interfaces, Hamcrest matchers, and polling (`Wait`). |
| [`web`](./web) | `sc.tyro:tyro-web` | Selenium WebDriver adapter (`SeleniumProvider`, `WebBundle`) and the built-in HTML5 component bundle (`sc.tyro.bundle.html5.*`). |

---

## Building & Testing

This repository bundles the Maven Wrapper (`./mvnw` / `mvnw.cmd`) — no local Maven installation is required.

- **Prerequisites:** JDK 17+ (and Docker or a local Chrome/Firefox browser for `tyro-web` browser tests).

```bash
# Run core unit tests only (fast, no browser or Docker required)
./mvnw clean package -pl core

# Compile all modules and run license header + CodeNarc checks
./mvnw prepare-package license:check -DskipTests -pl .,core,web

# Full build including browser integration tests (Chrome by default)
./mvnw clean package

# Full build using Firefox
browser=firefox ./mvnw clean package
```

---

## Ecosystem

- **[Tyro Documentation](https://doc.tyro.sc)** ([`Tyro-sc/documentation`](https://github.com/Tyro-sc/documentation)) — Full user guide, component reference, and extension guide with executable examples.
- **[Tyro Starters](https://github.com/Tyro-sc/tyro-starters)** — Ready-to-use JUnit 6 and Cucumber 8 project templates.

---

## About & License

Tyro is created and maintained by [David Avenante](https://github.com/altus34) and licensed under the [Apache License 2.0](./LICENSE).

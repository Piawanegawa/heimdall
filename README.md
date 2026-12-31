# Heimdall

**The Guardian on the Bridge ... between your AI agent and the real world.**

Heimdall is planned as model-independent, harness-independent, and IDE-independent infrastructure for deterministic control of AI agent interactions with development environments and other external systems. The initial target platform is Windows 10 and Windows 11.

## Development status

This repository currently contains the Kotlin/JVM build and quality infrastructure only. It does not yet implement application functionality. Planned capabilities include an MCP server, a deterministic rule engine, configurable validation pipelines, and controlled system access.

## Prerequisites

- JDK 25. The Gradle Wrapper downloads and runs the pinned Gradle distribution; a global Gradle installation is not needed.
- Windows PowerShell for the commands below. The repository also includes the Unix `gradlew` wrapper script.
- IntelliJ IDEA with Kotlin support for IDE import and test discovery.

## Toolchain versions

| Component | Version |
| --- | --- |
| Java toolchain and JVM target | 25 |
| Kotlin | 2.5.0 |
| Gradle Wrapper | 9.9.4 |
| ktlint Gradle plugin | 15.0.1 |
| ktlint engine | 1.8.0 |
| detekt | 2.0.0-alpha.8 |
| Dokka | 2.3.1 |
| JaCoCo | 0.8.16 |
| JUnit Jupiter / Platform | 6.0.2 |

Versions are pinned in `gradle/libs.versions.toml`. detekt 2.0.0-alpha.8 is a prerelease because detekt 1.x does not support the Kotlin 2.5.0 toolchain. The alpha release documents testing with Gradle 9.9.4 and JDK 25; it carries the normal compatibility risk of prerelease analysis tooling. Dokka 2.3.1 is currently marked Beta by its publisher.

## Build and test

Run the complete clean build:

```powershell
.\gradlew.bat clean build
```

The convenience batch files run the common tasks from any working directory:

```powershell
.\build.bat
.\test.bat
.\coverage.bat
.\detekt.bat
.\ktlint.bat
.\dokka.bat
.\all.bat
```

`ktlint.bat` applies formatting. `all.bat` runs ktlint formatting, build, coverage, detekt, and Dokka in that order, stopping and returning a failure code if any step fails.

Run the quality gate without assembling distributable archives:

```powershell
.\gradlew.bat clean check
```

Run tests alone:

```powershell
.\gradlew.bat test
```

The test task uses `kotlin.test` with JUnit Platform and Jupiter. Test HTML and XML reports are written under `build/reports/tests/test/`.

## Code style

Check Kotlin source, test, and Gradle Kotlin script formatting:

```powershell
.\gradlew.bat ktlintCheck
```

Apply ktlint formatting explicitly when desired:

```powershell
.\gradlew.bat ktlintFormat
```

The check task never formats or modifies source files. Human-readable console output and machine-readable Checkstyle XML reports are generated under `build/reports/ktlint/`.

## Static analysis

Run detekt directly:

```powershell
.\gradlew.bat detekt
```

Detekt analyzes production and test Kotlin with type resolution and a version-controlled configuration layered over the default rules. HTML and SARIF reports are written under `build/reports/detekt/`. Findings and invalid configuration fail the task; no baseline or blanket suppressions are used. KDoc completeness rules for public classes, functions, and properties are enabled.

## API documentation

Generate HTML API documentation:

```powershell
.\gradlew.bat dokkaGenerate
```

Dokka output is written to `build/dokka/html/`. Public and protected production declarations are included, and undocumented visible declarations or other Dokka warnings fail generation. Test sources are excluded.

## Code coverage

Generate HTML and XML coverage reports:

```powershell
.\gradlew.bat jacocoTestReport
```

Verify coverage thresholds:

```powershell
.\gradlew.bat jacocoTestCoverageVerification
```

JaCoCo measures production classes and requires at least 90% line coverage and 80% branch coverage. The thresholds are defined near the JaCoCo configuration in `build.gradle.kts`. HTML and XML reports are written under `build/reports/jacoco/test/`. Coverage reporting runs after tests and is part of the build; coverage verification is part of `check`.

## Quality gate tasks

| Task | Purpose |
| --- | --- |
| `check` | Kotlin compilation, ktlint, detekt, Dokka documentation verification, tests, and coverage verification |
| `ktlintCheck` | Verify Kotlin source, test, and Kotlin Gradle script style |
| `ktlintFormat` | Explicitly format supported Kotlin files |
| `detekt` | Analyze production and test Kotlin with configured rules and type resolution |
| `dokkaGenerate` | Generate and verify HTML API documentation |
| `test` | Compile and run tests on JUnit Platform; generate JaCoCo reports afterward |
| `jacocoTestReport` | Generate HTML and XML production coverage reports |
| `jacocoTestCoverageVerification` | Enforce line and branch coverage thresholds |
| `build` | Run `check` and assemble project outputs |

All generated reports and build outputs live under `build/` and are excluded from version control.

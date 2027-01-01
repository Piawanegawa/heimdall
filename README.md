# Heimdall

**The Guardian on the Bridge ... between your AI agent and the real world.**

Heimdall is planned as model-independent, harness-independent, and IDE-independent infrastructure for deterministic control of AI agent interactions with development environments and other external systems. The initial target platform is Windows 10 and Windows 11.

## Development status

The repository implements a local MCP server that exposes a `ping` tool over STDIO. Planned capabilities include a deterministic rule engine, configurable validation pipelines, and controlled system access.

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
| ArchUnit | 1.5.1 |
| Konsist | 0.18.1 |

Versions are pinned in `gradle/libs.versions.toml`. detekt 2.0.0-alpha.8 is a prerelease because detekt 1.x does not support the Kotlin 2.5.0 toolchain. The alpha release documents testing with Gradle 9.9.4 and JDK 25; it carries the normal compatibility risk of prerelease analysis tooling. Dokka 2.3.1 is currently marked Beta by its publisher.

ArchUnit 1.5.1 is the stable release documented by its maintainers. Konsist 0.18.1 is selected over the available 1.0.0-beta.1 because the stable line supports Kotlin 2.0+ and Java 17+, which covers this Kotlin 2.5.0 and Java 25 project without adding a prerelease dependency. Both libraries are test-scoped.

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
| `architectureTest` | Verify PlantUML component dependencies and Kotlin production source structure |
| `ktlintCheck` | Verify Kotlin source, test, and Kotlin Gradle script style |
| `ktlintFormat` | Explicitly format supported Kotlin files |
| `detekt` | Analyze production and test Kotlin with configured rules and type resolution |
| `dokkaGenerate` | Generate and verify HTML API documentation |
| `test` | Compile and run tests on JUnit Platform; generate JaCoCo reports afterward |
| `jacocoTestReport` | Generate HTML and XML production coverage reports |
| `jacocoTestCoverageVerification` | Enforce line and branch coverage thresholds |
| `build` | Run `check` and assemble project outputs |

## Architecture verification

Heimdall uses deterministic architecture tests to check internal component dependencies in compiled production classes and structural rules in production Kotlin sources. Architecture verification supports design reviews; it does not prove runtime security or complete architectural correctness.

The authoritative component diagram is [`docs/architecture/architecture.puml`](docs/architecture/architecture.puml). ArchUnit evaluates the diagram's dependency arrows against the production class directories. Konsist checks that production Kotlin files declare packages in the `heimdall` namespace and that each package matches its source directory under `src/main/kotlin`.

The initial diagram represents only the current one-component implementation. It is expected to evolve through approved architecture work; the current package mapping does not endorse every existing dependency as a long-term decision. The present rules verify internal component dependencies and leave third-party library restrictions for future explicit architecture decisions.

Run the architecture checks independently:

```powershell
.\gradlew.bat architectureTest
```

`architectureTest` is part of both `check` and `build`. Its HTML report is written to `build/reports/tests/architectureTest/index.html`; its JUnit XML report is written under `build/test-results/architectureTest/`. Architecture tests run separately from functional tests and do not contribute to functional JaCoCo coverage.

Add Kotlin structural constraints to `KonsistArchitectureTest` using the production-only Konsist scope. For a change to permitted components or dependency directions, get developer authorization, update the authoritative PlantUML diagram, and adjust verification tests to cover the approved change. Do not copy the diagram or dependency matrix into another configuration file.

ArchUnit's public PlantUML rule verifies relationships but does not check ownership for classes that have no internal dependencies. The architecture test therefore reads component stereotype lines from the same diagram and uses ArchUnit's `PackageMatcher` to require exactly one matching component for every imported production class. Dependency directions are still evaluated directly by ArchUnit. Because ArchUnit accepts some unrecognized diagram lines silently and does not expose its diagram model publicly, the ownership precheck validates a small PlantUML subset: bracket components with one package stereotype, optional aliases, direct arrows, comments, and a title. Other diagram constructs require extending that reader and its tests. Kotlin source checks do not analyze Java source structure, while ArchUnit covers compiled Java and Kotlin production classes. Reflection and runtime-created dependencies are outside bytecode dependency verification.

All generated reports and build outputs live under `build/` and are excluded from version control.

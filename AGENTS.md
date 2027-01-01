# Heimdall agent instructions

## Authority and scope

The human developer owns product vision, architecture, module boundaries, public contracts, acceptance criteria, delegation scope, and final acceptance. The AI may propose architectural changes; changes outside the accepted task scope require explicit approval. Do not add speculative abstractions, frameworks, dependencies, or infrastructure.

Implement exactly one explicitly selected ticket at a time. Do not choose the next ticket, implement an entire specification automatically, parallelize implementation across tickets, refactor unrelated code, or expand scope.

## Architecture

Apply separation of concerns, single responsibility, dependency inversion, information hiding, explicit contracts, minimal public APIs, deterministic behavior where practical, composition over inheritance, and small independently testable components. Separate application logic from external adapters. Keep the application core independent of AI models, agent harnesses, IDEs, MCP infrastructure, transport protocols, and UI frameworks. Do not impose a package structure or design pattern without a requirement.

## Architecture verification

- `docs/architecture/architecture.puml` is authoritative for permitted internal component dependencies; ArchUnit checks compiled production dependencies against it.
- Architecture tests are authoritative for structural constraints. The developer retains architectural authority; architecture changes require explicit authorization.
- Ordinary implementation tasks must comply with the approved architecture. Resolve implementation-caused violations in the implementation; do not weaken package mappings, add exclusions, or disable verification to bypass them.
- Report conflicts between an approved requirement and the existing architecture to the developer before changing architecture constraints.
- These repository instructions guide agent workflow and are not a technical security boundary.

## Sources of truth

- Product purpose: `README.md`
- Domain terminology: `GLOSSARY.md`
- Significant architectural decisions: `docs/adr/`
- Technical contracts: Kotlin interfaces and public APIs
- Executable behavior: tests
- Quality requirements: Gradle configuration
- Planned work: reviewed specifications and GitHub issues
- Implementation details: source code

Keep one authoritative representation for each kind of information. Avoid duplicating code behavior in prose; read existing code before documenting it.

## Development modes

Standard mode is specification-driven development with TDD: clarify requirements; agree on boundaries and acceptance criteria; write a concise specification; split it into vertical tickets; implement one selected ticket using red-green-refactor; run deterministic quality checks; review the actual diff; present it for human acceptance. Small, unambiguous work may skip unnecessary specification steps. Use the installed engineering skills when appropriate.

MicroTDD is restricted production-code implementation. The developer supplies architecture, target class or method, public contract, tests, and exact modification scope. Follow `.agents/skills/microtdd/SKILL.md`. Do not modify tests, contracts, signatures, unrelated production code, build configuration, quality rules, coverage thresholds, or validation infrastructure. Report conflicts instead of expanding scope. Prefer MicroTDD for authorization, permission enforcement, filesystem access control, process execution, sandbox boundaries, validation bypass prevention, and acceptance of external modifications.

The developer explicitly selects either mode.

## Testing and quality

Prefer externally observable behavioral tests; use integration or end-to-end tests when meaningful, and focused unit tests for isolated logic and edge cases. Implement one behavioral increment at a time. Do not weaken tests or duplicate implementation details in tests. Avoid mocks when lightweight real implementations are practical.

Use the Gradle Wrapper. The mandatory Windows acceptance command is:

```powershell
.\gradlew.bat clean check
```

Available focused tasks include `test`, `ktlintCheck`, `detekt`, `dokkaGenerate`, `jacocoTestReport`, and `jacocoTestCoverageVerification`; `ktlintFormat` changes files and must be run only when formatting is in scope. `check` includes compilation, ktlint, detekt, Dokka verification, tests, and coverage verification. Existing Gradle quality configuration is authoritative. Never disable checks, lower thresholds, conceal findings with suppressions, or add artificial coverage. Report success only after execution; distinguish failure from inability to execute.

## Review and version control

Review every implementation's acceptance criteria, architecture, scope, behavior, failure handling, security implications, test effectiveness, complexity, and impact on existing functionality. Prefer an independent review context when available. Resolve material findings within scope before presenting the result.

Do not automatically commit, push, merge, open pull requests, publish issues, or change remote settings. Each requires explicit developer authorization. Review uncommitted changes before acceptance.

## Communication and documentation

Repository documentation and code use English. Communicate with the user in German. Do not invent domain terminology, architecture decisions, or product requirements. Record architecture decisions only when established.

## Agent skills

Engineering skills are installed under `.agents/skills/`. Their Heimdall-specific adaptations and update procedure are documented in `docs/agents/skills-maintenance.md`. In conflicts, these repository instructions and the developer's current task scope take precedence.

### Issue tracker

GitHub Issues for `Piawanegawa/heimdall` are authoritative. See `docs/agents/issue-tracker.md`.

### Domain docs

Single-context: root `GLOSSARY.md` and `docs/adr/`. See `docs/agents/domain.md`.

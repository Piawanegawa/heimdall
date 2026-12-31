---
name: microtdd
description: Implement explicitly scoped production code using existing tests and the mandatory Heimdall quality gate.
---

# MicroTDD

Use only when the developer explicitly selects MicroTDD and supplies the architecture, target class or method, public contract, tests, and permitted production-code scope. If any are missing or conflict, report the gap and do not infer permission to widen scope.

## Workflow

1. Restate the authorized production files and target class/method. Treat the allowed scope as exact. Inspect the target, public contract, and existing relevant tests before editing.
2. Run the relevant existing tests before implementation. Record whether they pass or fail. If the target already satisfies the contract and tests, report that and make no change. Distinguish a pre-existing failure from a regression.
3. Implement only the production code needed to satisfy the supplied contract and tests. Do not modify tests, public contracts, signatures, unrelated production code, build configuration, quality rules, coverage thresholds, or validation infrastructure.
4. Run the relevant tests again. Report their outcome and compare with the baseline.
5. Run the mandatory Windows quality gate:

   ```powershell
   .\gradlew.bat clean check
   ```

   Report a failure as failure and an unavailable execution as not run.
6. Inspect the complete final diff, including untracked files, for scope violations. If a violation exists, revert only the unauthorized change you made when safe; otherwise stop and report it. Do not expand scope to fix unrelated failures.
7. Report the implementation, tests and quality-gate results, scope review, and remaining issues. Never commit, push, merge, publish issues, or open a pull request automatically.

---
name: implement
description: "Implement a piece of work based on a spec or set of tickets."
disable-model-invocation: true
---

Implement the work described by the user in the spec or tickets.

## Heimdall workflow adaptation

Implement exactly one explicitly selected ticket. Do not select or start a subsequent ticket. Preserve the developer's stated scope and architectural authority. Do not commit, push, merge, open a pull request, or publish issues unless the developer explicitly authorizes that operation. Review the actual uncommitted diff before reporting completion; the developer performs final acceptance.

If the user passes a ticket reference, fetch it (and its spec, if any) from the issue tracker and state its title before starting. If the reference is ambiguous, ask.

Before you change behaviour, call the Skill tool with "tdd".

Run typechecking regularly, single test files regularly, and the full test suite once at the end.

Once done, call the Skill tool with "code-review" to review the uncommitted changes against the selected ticket and repository standards. Address material findings within scope, then present the diff and verification results for human acceptance.

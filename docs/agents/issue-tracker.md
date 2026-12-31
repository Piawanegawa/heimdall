# Issue tracker: GitHub

GitHub Issues for `Piawanegawa/heimdall` are the authoritative tracker. Use the `gh` CLI for issue operations.

## Conventions

- Create issues with `gh issue create`.
- Read issues with `gh issue view`.
- Use GitHub issue dependencies for blocking edges when available; otherwise record blockers in the issue body.
- PRs are not a request surface.
- Before an authorized remote write, verify the target with `gh repo view --json nameWithOwner`.

When a skill asks to publish an issue, create a GitHub issue only after explicit developer authorization.

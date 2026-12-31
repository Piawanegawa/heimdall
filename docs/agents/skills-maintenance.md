# Engineering skills maintenance

## Installed source

The eleven requested Matt Pocock engineering skills under `.agents/skills/` are physical repository-local copies from [`mattpocock/skills`](https://github.com/mattpocock/skills), commit `558baad362af1352fb24c7998d758ba15ed8d581`. `skills-lock.json` records those paths, commit, installation mode, and content hashes. The `grilling` skill is also copied from that same commit because `grill-with-docs` directly invokes it; its source is `skills/productivity/grilling/SKILL.md`. The upstream repository is MIT licensed; its copyright and permission notice is preserved in `.agents/skills/UPSTREAM-LICENSE-MIT.txt`. Heimdall's own `LICENSE` remains unchanged.

Installed skills: `setup-matt-pocock-skills`, `grill-with-docs`, `grilling` (required dependency), `domain-modeling`, `codebase-design`, `to-spec`, `to-tickets`, `implement`, `tdd`, `code-review`, `diagnosing-bugs`, and `improve-codebase-architecture`. Supporting files and agent metadata shipped with the requested skills remain alongside their `SKILL.md` files. No unrelated skill was installed.

## Local adaptations

- `implement`: works on one developer-selected ticket, reviews uncommitted changes, and never commits automatically.
- `to-spec`: drafts specifications and requires explicit authorization before issue publication or label changes.
- `to-tickets`: drafts tickets, requires explicit authorization for issue/label/blocking-link writes, and leaves ticket selection to the developer.
- `setup-matt-pocock-skills`: use explicit developer-provided setup choices without repeating its interactive confirmation; Heimdall requires a repository-local `AGENTS.md`.
- `grilling`: installed as the direct dependency of `grill-with-docs`; no local changes.
- Setup choices are fixed here: GitHub Issues, one domain context, root `GLOSSARY.md`, `docs/adr/`, `docs/agents/`, English repository content, and German user communication.
- No triage skill is installed, so no triage-label vocabulary or labels were added.

These adaptations preserve the upstream skill files' intent while enforcing Heimdall's authority, scope, and uncommitted-review workflow. Do not overwrite adapted files during an upstream refresh.

## Update procedure

1. Review the upstream repository and select a specific commit SHA.
2. Read its license, skill manifests, and referenced supporting files; identify dependencies before copying anything.
3. Compare upstream content with local copies. Update only the eleven listed skills and their required support files; retain the Heimdall adaptations above and the MIT notice.
4. Update `skills-lock.json` with the exact source SHA and hashes produced by the installer. Preserve physical copies for Windows portability.
5. Validate every skill reference and run:

   ```powershell
   .\gradlew.bat clean check
   ```

Do not use a floating branch or an update process that overwrites local adaptations silently. Do not install globally or alter global agent settings.

## Typical invocations

- Standard mode: “Use `/to-spec` to draft a concise specification from this discussion. Do not publish it yet.” Then “Use `/to-tickets` to draft vertical tickets from that reviewed spec.” Then “Use `/implement` on ticket <number> only in standard mode; review the uncommitted diff and run the quality gate.”
- Design: “Use `/grill-with-docs` to clarify this design and update the domain docs only for decisions we establish.”
- MicroTDD: “Use `/microtdd` in MicroTDD mode. Target <class or method>; contract <contract>; tests <paths>; modify only <production paths>.”
- Review: “Use `/code-review` on the uncommitted changes against <spec or ticket>.”

The developer chooses one ticket and the development mode for each implementation request.

# AI-assisted development

Model and tools: Claude Code (CLI and JetBrains plugin), with IntelliJ's MCP server.

## Setup in this repo

- **Layered instructions:** `CLAUDE.md` (shared API contract and working rules), `api/CLAUDE.md` (Spring conventions), `web/CLAUDE.md` (Vue conventions). Each folder's file loads only when Claude works in that folder.
- **Commands** (`.claude/commands/`), one per workflow step:
  - `/plan` turns the brief into `docs/contract.md` and a plan, then stops for approval.
  - `/backend` builds the API to the contract in a background subagent.
  - `/design` makes a static HTML mockup for review; `/frontend` builds the approved mockup in Vue on mock data.
  - `/join` switches the frontend to the real API using generated types.
  - `/smoke` and `/review` verify; `/save` commits and pushes a step; `/ship` finishes docs and checks.
- **Backend subagent** (`.claude/agents/backend.md`): builds the API and tests to the contract while I work on the design.
- **Reviewer subagent** (`.claude/agents/reviewer.md`): a read-only reviewer with a Spring, Vue and security checklist. The session that wrote the code is not its only reviewer.
- **Guardrails** (`.claude/settings.json` hooks): web files are formatted after every AI edit, Java is formatted at the end of each turn, and CI enforces tests, lint and formatting on every push.
- **Typed contract:** frontend types are generated from the API's OpenAPI spec (`make gen-api`), so a changed endpoint breaks the frontend build, not the browser.

## Workflow

1. **Plan:** `/plan <brief>` writes the contract; I correct it before any code exists.
2. **Build in parallel:** `/backend` runs in the background while I critique the `/design` mockup, then `/frontend` builds it.
3. **Join:** `/join` connects the two halves; type errors show any drift from the contract.
4. **Verify and review:** `/smoke`, trying the app by hand, then `/review`. I check each finding myself and fix the real ones.
5. **Ship:** `/ship`. Each step ends with `/save`, so the history shows the process.

## Log

| # | Step | What AI produced | What I changed and why |
|---|---|---|---|
| 1 | | | |

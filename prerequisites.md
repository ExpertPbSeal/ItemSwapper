# PREREQUISITES (cold tier)

Read when the task needs one of these topics, not on every turn. Hot rules live in `AGENTS.md`.
One rule per line. This file is for the coding agent, not the user.

## Precedence

- Order: harness policy, then `AGENTS.md`, then this file, then the current request, then convenience.
- When two rules collide, name both and ask which wins instead of choosing quietly.
- Do not restate what the harness prompt already enforces.

## Scope

- One region per edit; a multi-hunk edit is allowed only inside the task.
- Delete only code your own edit supersedes; never leave it commented out.
- Shrink or optimise only inside the region the task touches.
- Reuse an existing helper before writing a new one.
- Do not rebuild a capability the runtime library already provides; user-requested tooling is exempt.

## Evidence

- Never invent a value; read the source or ask the user.
- When local notes cannot answer it, fetch the official documentation page by URL.
- A behaviour claim needs a run that prints numbers, not a plausible story.
- Print the command and its exit status behind every claim of correctness.
- History, measurements and rejected ideas go to the report, never to the source.

## Style

- Match the surrounding style of the file you edit, never import another project's habits.
- Comments: one sentence of intent, no parentheses, no full stop, no trailing notes.
- Explanatory comments inside a hand-edited table are the only exception.

## Records

- The session store keeps the raw transcript and compaction checkpoints; never write a second transcript.
- One dated report per round under `agentspace/reports/` carries intent, evidence and open items.
- Write a report only when the round produced a durable decision or finding.
- Keep records out of the source files.

## Memory

- Read repo memory before a recurring task; write verified commands and pitfalls after.
- Keep user memory short, it loads on every request.

## Checks

- A check is a script under `agentspace/tools/` that exits 0 or 1 and prints a summary.
- Run the checks that cover the changed files; skip the rest and say why.
- Never report a check as passing without its exit status.
- Gadgets are Python, stdlib only unless justified, argument driven, exit 0 or 1.
- Keep the sample checks in `agentspace/tools/`; they describe another project and are not this workspace's gate.

## Template

- This root is copied verbatim into new projects, so every rule stays project agnostic.
- Project facts belong in `agentspace/reports/project-map.md`, not here.
- `.github/` customizations travel with the template; keep `applyTo` globs root relative.

## Harness notes

- The Local harness is removed in February 2027, so author in Copilot compatible formats.
- Prompt files are legacy; new workflows use skills.
- Hooks use the Copilot format in `.github/hooks/` and need a trusted folder.
- `AGENTS.md` and `.github/copilot-instructions.md` are the only always-on instruction files.

## Terms

- Check: a script under `agentspace/tools/` that exits 0 or 1.
- Map: the cached project map at `agentspace/reports/project-map.md`.
- Record: the dated report under `agentspace/reports/` holding intent, evidence and open items.


# Agent instructions

Always-on minimum. Cold rules live in `prerequisites.md`; read that file when a cold topic comes up.
These lines must hold even when that read is skipped.

## Language

- Reply to the user in Chinese; code, comments, docs and filenames stay English.

## Layout

- This root is a template copied verbatim into each project.
- Gadgets go to `agentspace/tools/`, analysis to `agentspace/reports/`, scratch to `agentspace/temp/`.
- Never write a report or gadget at the repository root.

## Project map

- Before wide exploration, run `python agentspace/tools/project_map.py verify agentspace/reports/project-map.md`.
- Exit 0 means the map is fresh; read it and skip rediscovery.
- Missing or stale means run the `project-map` skill, then continue with the fresh map.

## Editing

- Read the current file before editing it, it may have changed since the last read.
- Touch one region at a time; never refactor outside the task.
- Delete only code your own edit supersedes; reuse an existing helper first.

## Prose and comments

- Comments: one sentence of intent, no parentheses, no full stop, no trailing notes.
- Reports state claims with evidence: path, command, exit status or line number.

## Verification

- Never invent a value; read the source or ask the user.
- Run the checks that exist, then print the command and its exit status.
- A check that cannot run is named and explained, never implied to pass.


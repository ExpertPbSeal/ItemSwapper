---

applyTo: 'agentspace/reports/**/*.md'
-------------------------------------

# Reports

- One H1 that names the subject, then a one line scope statement and the date.
- Sections in this order: Context, Findings, Evidence, Options, Next actions.
- Every finding carries evidence: a path with line numbers, a command with its exit status, or a quoted value.
- State what could not be verified and why, in its own bullet.
- Separate observation from recommendation; recommendations go under Options.
- No duplication of rules the agent runtime already enforces, such as formatting or patch channels.
- Keep a report under 200 lines; move raw data to `agentspace/temp/` and link it.
- `project-map.md` is a cache entry: it carries `generated`, `verified` and `fingerprint` instead of a date prefix.


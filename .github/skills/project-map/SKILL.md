---

name: project-map
description: Build or refresh the cached project map under agentspace/reports. Use when starting in an unfamiliar project, when the map is missing, or when the fingerprint check reports a stale map.
------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

# Project map

Keep one cheap cache entry per project so a fresh session does not rediscover everything.

## Probe first

1. Run `python agentspace/tools/project_map.py verify agentspace/reports/project-map.md`.
2. Exit 0 means the map matches the current layout; read the map and stop here.
3. Exit 1 means missing or stale; continue.

## Explore

1. List the project root one level deep and record each entry with a one line role.
2. For every file in `agentspace/tools/`, read the module docstring and the `main` usage, then record its purpose and invocation.
3. Record each runnable check and mark the ones that need missing inputs.
4. Inventory `.github/instructions`, `.github/skills` and `.github/hooks` by name and trigger.
5. Mark anything undetermined under Unknowns instead of guessing.

## Write

1. Run `python agentspace/tools/project_map.py fingerprint` and copy the printed digest.
2. Write `agentspace/reports/project-map.md` in this format.

```md
# Project map

generated: YYYY-MM-DD
verified: YYYY-MM-DD
scope: <absolute project root>
fingerprint: <digest>

## Top level
| path | role |

## AI area
| path | purpose | how to run |

## Checks
| check | covers | runnable now |

## Conventions
- <rule a newcomer cannot infer from file names>

## Unknowns
- <question> - <why it is unresolved>
```

3. Keep the map under 80 lines and one row per path.
4. Report the map path in the reply.

## Rules

- Never invent a role; derive every row from a file you read.
- Never edit the map without refreshing the fingerprint.
- Leave `agentspace/temp` out of the map.


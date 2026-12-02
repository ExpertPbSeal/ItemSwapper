---

applyTo: 'tools/**/*.py'
------------------------

# Python check scripts

- Resolve the project root as `Path(__file__).resolve().parents[2]` and the agentspace root as `parents[1]`.
- Never hardcode an absolute path or a project name that this workspace does not contain.
- Use `argparse` for commands and options; keep `main(argv)` returning an exit code.
- Print one line per finding: `ok`, `WARN`, `ERROR`, plus a final summary line.
- Exit 0 when there is no error, 1 when there is at least one error, 2 on usage error.
- Keep network probing out of check scripts; a separate probe script may use `urllib` with a timeout.
- Prefer the standard library; document any third-party import in the module docstring.
- The module docstring states the invariant the script checks and its inputs.


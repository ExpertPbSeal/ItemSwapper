#!/usr/bin/env python3
"""Deny tool calls that would write artifacts directly into the project root."""

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ALLOWED = {"agents.md", "prerequisites.md", "readme.md", "modify_record.md", ".gitignore"}
SUFFIXES = {".md", ".py", ".ipynb", ".json", ".csv", ".txt", ".ps1"}
PATH_KEYS = ("path", "file", "target", "destination", "dest", "uri", "filename")
GLOB_CHARS = set("*?[]{}")


def values(node, key=""):
    if isinstance(node, dict):
        for name, value in node.items():
            yield from values(value, name)
    elif isinstance(node, list):
        for item in node:
            yield from values(item, key)
    elif isinstance(node, str) and any(token in key.lower() for token in PATH_KEYS):
        yield node


def offending(value):
    text = value.strip().strip('"').replace("\\", "/")
    if not text or any(char in GLOB_CHARS for char in text):
        return None
    path = Path(text)
    if not path.is_absolute():
        path = ROOT / path
    try:
        path = path.resolve()
    except OSError:
        return None
    if path.parent != ROOT:
        return None
    if path.suffix.lower() not in SUFFIXES:
        return None
    if path.name.lower() in ALLOWED:
        return None
    return path.name


def read_event():
    text = sys.stdin.read().lstrip("\ufeff")
    return json.loads(text)


def main():
    try:
        event = read_event()
    except ValueError as error:
        print(f"guard: unreadable hook payload: {error}", file=sys.stderr)
        print("{}")
        return 0
    args = event.get("toolArgs")
    if isinstance(args, str):
        try:
            args = json.loads(args)
        except ValueError:
            args = {}
    for value in values(args or {}):
        name = offending(value)
        if name:
            reason = f"Root level artifact {name} is not allowed; write to agentspace/reports or agentspace/tools."
            print(json.dumps({"permissionDecision": "deny", "permissionDecisionReason": reason}))
            return 0
    print("{}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

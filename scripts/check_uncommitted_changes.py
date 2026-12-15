#!/usr/bin/env python3
"""Check that there are no uncommitted changes in the working tree.

Usage:
    python scripts/check_uncommitted_changes.py

Exits nonzero if git status shows modified, untracked, or staged changes
(beyond expected untracked files like scripts/).
"""

import subprocess
import sys
from pathlib import Path

# Files/directories that are expected to be untracked (new tooling)
EXPECTED_UNTRACKED = {
    "AGENTS.md",
    "rules_baseline.json",
    "scripts/",
}


def is_expected_untracked(path: str) -> bool:
    p = Path(path)
    for expected in EXPECTED_UNTRACKED:
        ep = Path(expected)
        if ep.is_dir():
            try:
                p.relative_to(ep)
                return True
            except ValueError:
                pass
        elif p == ep:
            return True
    return False


def main() -> int:
    try:
        result = subprocess.run(
            ["git", "status", "--porcelain"],
            capture_output=True,
            text=True,
            encoding="utf-8",
        )
    except FileNotFoundError:
        print("git not found; cannot check working tree status.")
        return 1

    lines = result.stdout.strip().splitlines() if result.stdout.strip() else []

    # Filter out expected untracked files
    unexpected = []
    for line in lines:
        # porcelain format: XY path or XY -> path (rename)
        parts = line.split()
        if len(parts) < 2:
            continue
        status = parts[0]
        filepath = parts[-1]

        # Skip renamed files (R) - just check the dest path
        if status.startswith("R"):
            filepath = parts[-1]

        if status.startswith("??"):
            if not is_expected_untracked(filepath):
                unexpected.append(f"untracked: {filepath}")
        elif status.startswith(("M", "A", "D", "!")):
            unexpected.append(f"modified/staged: {filepath}")

    if unexpected:
        print(f"Found {len(unexpected)} unexpected uncommitted change(s):")
        for u in unexpected:
            print("  " + u)
        return 1

    print("Working tree is clean (no unexpected uncommitted changes).")
    return 0


if __name__ == "__main__":
    sys.exit(main())

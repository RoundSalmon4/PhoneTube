#!/usr/bin/env python3
"""Check that AGENTS.md is not tracked by git.

Usage:
    python scripts/check_agents_not_tracked.py [AGENTS.md path]

Exits nonzero if AGENTS.md appears in git's tracked files (git ls-files).
"""

import subprocess
import sys
from pathlib import Path


def main(agents_path: Path) -> int:
    try:
        result = subprocess.run(
            ["git", "ls-files", str(agents_path)],
            capture_output=True,
            text=True,
            encoding="utf-8",
        )
    except FileNotFoundError:
        print("git not found; cannot check tracking status.")
        return 1

    tracked = result.stdout.strip()
    if tracked:
        print(f"FAIL: {agents_path} is tracked by git: {tracked}")
        print("  Run: git rm --cached {agents_path}")
        return 1

    print(f"{agents_path} is not tracked by git.")
    return 0


if __name__ == "__main__":
    path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("AGENTS.md")
    sys.exit(main(path))

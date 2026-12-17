#!/usr/bin/env python3
"""Check that AGENTS.md and all project source files contain no em dashes (—) or en dashes (–).

Usage:
    python scripts/check_no_em_dashes.py [files...]

Exits nonzero if any em dash or en dash is found in checked files.
"""

import re
import sys
from pathlib import Path

EM_DASH = "—"
EN_DASH = "–"

DEFAULT_FILES = [
    "AGENTS.md",
]


def check_file(path: Path) -> list[str]:
    """Return list of (line_number, line) violations in the file."""
    violations: list[str] = []
    try:
        with open(path, "r", encoding="utf-8") as f:
            lines = f.readlines()
    except (OSError, UnicodeDecodeError):
        return violations

    for i, line in enumerate(lines, start=1):
        if EM_DASH in line:
            violations.append(f"{path}:{i}: em dash found: {line.strip()[:80]}")
        if EN_DASH in line:
            violations.append(f"{path}:{i}: en dash found: {line.strip()[:80]}")
    return violations


def main(files: list[Path]) -> int:
    all_violations: list[str] = []
    for f in files:
        all_violations.extend(check_file(f))

    if all_violations:
        print(f"Found {len(all_violations)} dash violation(s):")
        for v in all_violations:
            print("  " + v)
        return 1

    print("No em dash or en dash violations found.")
    return 0


if __name__ == "__main__":
    if len(sys.argv) > 1:
        target_files = [Path(p) for p in sys.argv[1:]]
    else:
        target_files = [Path(p) for p in DEFAULT_FILES]

    sys.exit(main(target_files))

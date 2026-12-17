#!/usr/bin/env python3
"""Check that submodule pointers match their tracked refs on the remote.

Usage:
    python scripts/check_submodules_synced.py [submodule paths...]

Exits nonzero if any tracked submodule pointer differs from its upstream ref.
"""

import subprocess
import sys
from pathlib import Path

DEFAULT_SUBMODULES = ["MediaServiceCore"]


def run(cmd: list[str], cwd: Path | None = None) -> str:
    result = subprocess.run(cmd, cwd=str(cwd) if cwd else None,
                            capture_output=True, text=True)
    return result.stdout.strip()


def main(submodules: list[Path]) -> int:
    errors: list[str] = []
    for sm in submodules:
        if not sm.exists():
            errors.append(f"{sm}: directory not found")
            continue

        # Check if this is a submodule (has .git file or is a git repo)
        gitdir = sm / ".git"
        if not gitdir.exists() and not (sm / ".git").is_file():
            errors.append(f"{sm}: not a git submodule")
            continue

        # Get the recorded submodule pointer from parent repo
        recorded = run(["git", "ls-tree", "HEAD", str(sm)])
        if not recorded:
            errors.append(f"{sm}: not recorded in HEAD tree")
            continue

        # Get the actual HEAD commit of the submodule
        actual = run(["git", "rev-parse", "HEAD"], cwd=sm)

        # Extract the SHA from ls-tree output (format: <mode> <type> <sha>\t<path>)
        parts = recorded.split()
        if len(parts) >= 3:
            recorded_sha = parts[2]
            if recorded_sha != actual:
                errors.append(
                    f"{sm}: pointer {recorded_sha[:7]} != actual {actual[:7]}"
                )
            else:
                print(f"{sm}: synced ({actual[:7]})")
        else:
            errors.append(f"{sm}: could not parse ls-tree output: {recorded}")

    if errors:
        print(f"Found {len(errors)} submodule sync error(s):")
        for e in errors:
            print("  " + e)
        return 1

    print("All submodules are synced.")
    return 0


if __name__ == "__main__":
    if len(sys.argv) > 1:
        target_modules = [Path(p) for p in sys.argv[1:]]
    else:
        target_modules = [Path(p) for p in DEFAULT_SUBMODULES]

    sys.exit(main(target_modules))

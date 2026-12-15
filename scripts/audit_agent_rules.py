#!/usr/bin/env python3
"""Audit AGENTS.md for prose-only rules.

Scans AGENTS.md files for behavioral rules and verifies that each rule carries
either a gate marker ([gate: path/to/check]) or an advisory marker ([advisory]).
Rules with neither marker are prose-only defects. Gate paths must exist on disk.

Usage:
    python scripts/audit_agent_rules.py [AGENTS.md files...]

Exits nonzero if any rule lacks a marker or any gate path is missing.
"""

import hashlib
import json
import re
import sys
from pathlib import Path

# A behavioral rule is an imperative statement telling an agent what to do or not do.
# It starts with a bullet or number and contains an imperative verb phrase.
RULE_BULLET_RE = re.compile(r"^(\s*(?:-|\d+\.)\s+(.+))$", re.MULTILINE)

# Imperative verb patterns that indicate a behavioral rule.
# Covers positive imperatives (use, write, run, check...) and prohibitions (never, do not, no...).
IMPERATIVE_RE = re.compile(
    r"\b(never|always|must|shall|should|do not|do\\s+not|avoid|refrain|"
    r"require|ensure|verify|confirm|use|do not use|never use|keep|maintain|"
    r"re-sync|resync|re-evaluate|present|write|make|open|read|check|run|"
    r"untrack|remove|delete|sync|fetch|pull|push|commit|approve|no)\b",
    re.IGNORECASE,
)

# Section headers and code fences are not rules
SECTION_HEADER_RE = re.compile(r"^#{1,6}\s", re.MULTILINE)

# Lines that are informational references (not behavioral rules).
# Matches tips/hints that reference commands in backticks (e.g. "Run single test: `./gradlew ...`")
# or factual statements (e.g. "No instrumented tests configured").
INFORMATIONAL_RE = re.compile(
    r"(Run single test:|No instrumented|Location:|Version catalog|Gradle wrapper at root|"
    r"Author:|Entry point:|Player:|YouTube data:|Database:|Settings:|"
    r"SponsorBlock:|Casting:|DI:|Images:|Network:|Serialization:|Navigation:)"
)

# Lines with backtick-enclosed command paths (like `./gradlew ...`) are references, not rules.
BACKTICK_COMMAND_RE = re.compile(r"`\s*(\./|git |npm |pip |cargo |make |gradle )")

GATE_MARKER_RE = re.compile(r"\[gate:\s*([^\]]+)\]")
ADVISORY_MARKER_RE = re.compile(r"\[advisory\]")

# Strip inline code spans (backtick-quoted) before matching markers, so example
# text like `` `[gate: <path>]` `` is not mistaken for a real marker.
INLINE_CODE_RE = re.compile(r"`[^`]*`")


def load_baseline(baseline_path: Path) -> dict:
    if baseline_path.exists():
        with open(baseline_path, "r", encoding="utf-8") as f:
            return json.load(f)
    return {}


def normalize_rule_text(text: str) -> str:
    """Normalize rule text for baseline hashing - strip whitespace, lowercase."""
    return " ".join(text.strip().lower().split())


def rule_hash(text: str) -> str:
    return hashlib.sha256(normalize_rule_text(text).encode("utf-8")).hexdigest()[:16]


def is_section_header(line: str) -> bool:
    return bool(SECTION_HEADER_RE.match(line.strip()))


def is_informational(line_text: str) -> bool:
    """Exclude informational statements that are not behavioral rules."""
    stripped = line_text.strip()
    # Skip if it references a command in backticks (e.g. `./gradlew ...`)
    if BACKTICK_COMMAND_RE.search(stripped):
        return True
    # Skip known informational patterns
    if INFORMATIONAL_RE.search(stripped):
        return True
    return False


def is_behavioral_rule(line_text: str) -> bool:
    """Determine if a bullet line is a behavioral rule (imperative) vs informational."""
    stripped = line_text.strip()
    # Skip if it looks like a section header
    if is_section_header(stripped):
        return False
    # Skip if it looks like a repository URL or dependency list item
    if re.match(r"^(https?://|[A-Z][a-z]+:)", stripped):
        return False
    # Skip informational references
    if is_informational(stripped):
        return False
    # Must contain an imperative verb
    if not IMPERATIVE_RE.search(stripped):
        return False
    return True


def audit_agents_files(agents_files: list[Path], baseline_path: Path) -> tuple[int, int, list[str]]:
    """Returns (total_rules, errors, error_messages)."""
    errors: list[str] = []
    baseline = load_baseline(baseline_path)
    total_rules = 0

    for agents_file in agents_files:
        if not agents_file.exists():
            errors.append(f"AGENTS.md not found: {agents_file}")
            continue

        with open(agents_file, "r", encoding="utf-8") as f:
            content = f.read()

        lines = content.splitlines()

        for i, line in enumerate(lines):
            m = RULE_BULLET_RE.match(line)
            if not m:
                continue

            full_line = m.group(1).strip()
            line_text = m.group(2).strip()

            # Skip section headers
            if is_section_header(full_line):
                continue
            # Must be a behavioral rule (not informational)
            if not is_behavioral_rule(full_line):
                continue

            total_rules += 1

            # Strip inline code spans so example gate text in backticks is ignored
            clean_line = INLINE_CODE_RE.sub("", full_line)

            # Check for gate or advisory marker
            gate_match = GATE_MARKER_RE.search(clean_line)
            advisory_match = ADVISORY_MARKER_RE.search(clean_line)

            if not gate_match and not advisory_match:
                # Check baseline - is this rule grandfathered?
                h = rule_hash(full_line)
                if h in baseline:
                    continue  # Grandfathered, skip
                errors.append(
                    f"{agents_file}:{i+1}: rule has no [gate:] or [advisory] marker: {full_line[:90]}"
                )
                continue

            if gate_match:
                gate_path = Path(gate_match.group(1).strip())
                if not gate_path.exists():
                    errors.append(
                        f"{agents_file}:{i+1}: gate path does not exist: {gate_path} "
                        f"(rule: {full_line[:60]})"
                    )

    return total_rules, len(errors), errors


def main():
    agents_files = [Path(p) for p in ["AGENTS.md"]]
    baseline_path = Path("rules_baseline.json")

    total, error_count, errors = audit_agents_files(agents_files, baseline_path)

    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    print(f"AGENTS.md rule audit: {total} behavioral rules checked")
    if error_count == 0:
        print("  All rules have [gate:] or [advisory] markers. All gate paths exist.")
        return 0

    print(f"  {error_count} error(s) found:")
    for e in errors:
        print("  - " + e)
    return 1


if __name__ == "__main__":
    sys.exit(main())

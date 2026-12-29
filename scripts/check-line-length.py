#!/usr/bin/env python3
"""Check handwritten source; resource data and bundled/generated assets are excluded."""

import subprocess
import sys
from pathlib import Path

LIMITS = dict.fromkeys((".go", ".py", ".sh", ".sql", ".swift", ".yml", ".yaml", ".toml"), 120)
LIMITS.update({".kt": 100, ".kts": 100})
ROOT = Path(__file__).resolve().parent.parent


def main():
    if len(sys.argv) > 1:
        paths = [Path(value) for value in sys.argv[1:]]
    else:
        names = (
            subprocess.check_output(["git", "ls-files", "-co", "--exclude-standard", "-z"], cwd=ROOT)
            .decode()
            .split("\0")
        )
        paths = [ROOT / name for name in names if name]
    failures = []
    checked = 0
    for path in sorted(set(paths)):
        limit = LIMITS.get(path.suffix)
        if limit is None or not path.is_file():
            continue
        checked += 1
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            width = len(line.expandtabs(4))
            if width > limit:
                failures.append(f"{path}:{number}: {width} columns (limit {limit})")
    if failures:
        print("\n".join(failures), file=sys.stderr)
        return 1
    print(f"Line lengths passed for {checked} source files.")
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Build both release jars whenever the working tree changes.

Run from any directory with: python3 scripts/watch-releases.py
The initial build runs immediately. Generated build output and Git internals are
excluded from monitoring to avoid build loops.
"""

import argparse
import os
from pathlib import Path
import subprocess
import sys
import time


EXCLUDED_DIRS = {
    ".git",
    ".gradle",
    "build",
    "__pycache__",
    ".idea",
    ".vscode",
}


def tree_snapshot(root: Path):
    snapshot = []
    for current, dirs, files in os.walk(str(root)):
        dirs[:] = sorted(d for d in dirs if d not in EXCLUDED_DIRS)
        for name in files:
            path = Path(current) / name
            try:
                stat = path.stat()
            except OSError:
                continue
            snapshot.append((str(path.relative_to(root)), stat.st_size, stat.st_mtime_ns))
    return tuple(sorted(snapshot))


def build(root: Path) -> int:
    if os.name == "nt":
        command = [str(root / "gradlew.bat"), "buildReleases", "--no-daemon"]
    else:
        wrapper = root / "gradlew"
        if os.access(str(wrapper), os.X_OK):
            command = [str(wrapper), "buildReleases", "--no-daemon"]
        else:
            command = ["bash", str(wrapper), "buildReleases", "--no-daemon"]

    print("\n[release-watch] Building client and server releases...", flush=True)
    result = subprocess.run(command, cwd=str(root))
    if result.returncode == 0:
        print("[release-watch] Releases are in build/releases/", flush=True)
    else:
        print("[release-watch] Build failed (exit %d); waiting for the next change." % result.returncode, flush=True)
    return result.returncode


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--interval", type=float, default=0.5, help="poll interval in seconds (default: 0.5)")
    parser.add_argument("--debounce", type=float, default=1.5, help="quiet period before building (default: 1.5)")
    args = parser.parse_args()

    root = Path(__file__).resolve().parent.parent
    baseline = tree_snapshot(root)
    build(root)

    pending_since = None
    observed = baseline
    print("[release-watch] Watching the working tree. Press Ctrl+C to stop.", flush=True)
    try:
        while True:
            current = tree_snapshot(root)
            if current != observed:
                observed = current
                pending_since = time.monotonic()
            elif pending_since is not None and time.monotonic() - pending_since >= args.debounce:
                build_snapshot = current
                build(root)
                observed = build_snapshot
                pending_since = None
            time.sleep(args.interval)
    except KeyboardInterrupt:
        print("\n[release-watch] Stopped.", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())

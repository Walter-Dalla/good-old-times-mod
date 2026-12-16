#!/usr/bin/env python3
"""Repeats a gametest run, to look for a test that only fails sometimes.

Usage (from any folder):
    python3 -I tools/repeat-gametest.py <GameTestClass|all> <n> [--busy <k>]

Runs `./gradlew runGameTest -q` n times, only the named class unless `all`.
--busy <k> keeps k processes spinning meanwhile, to run under CPU load.
The whole output of each red run goes to build/repeat-gametest/<i>.log; a green
run leaves nothing, and a red one is never retried. The last line is
`runs: <n>, red: <r>`. Exit: 0 all green, 1 some run red, 2 wrong usage.

It calls Gradle directly: scripts/gw would skip a repeated green run.
"""

import argparse
import os
import signal
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOG_DIR = ROOT / "build/repeat-gametest"
DEFAULT_JDK = Path.home() / ".jdks/jdk-25.0.5.1+2"


def positive(text):
    value = int(text)
    if value < 1:
        raise ValueError(text)
    return value


def natural(text):
    value = int(text)
    if value < 0:
        raise ValueError(text)
    return value


def run_all(test_class, runs):
    """Runs the gametests `runs` times and returns how many runs were red."""
    command = ["./gradlew", "runGameTest", "-q"]
    if test_class != "all":
        command.append(f"-Pgametest={test_class}")
    env = dict(os.environ)
    env.setdefault("JAVA_HOME", str(DEFAULT_JDK))
    LOG_DIR.mkdir(parents=True, exist_ok=True)
    for old in LOG_DIR.glob("*.log"):
        old.unlink()
    red = 0
    for i in range(1, runs + 1):
        log = LOG_DIR / f"{i}.log"
        with log.open("wb") as out:
            status = subprocess.run(command, cwd=ROOT, env=env, stdin=subprocess.DEVNULL,
                                    stdout=out, stderr=subprocess.STDOUT).returncode
        if status == 0:
            log.unlink()
            print(f"run {i}: green", flush=True)
        else:
            red += 1
            print(f"run {i}: red (exit {status}), {log}", flush=True)
    return red


def main():
    parser = argparse.ArgumentParser(description="Repeats a gametest run and keeps the output of each red one.")
    parser.add_argument("test_class", metavar="GameTestClass|all")
    parser.add_argument("runs", metavar="n", type=positive)
    parser.add_argument("--busy", metavar="k", type=natural, default=0, help="busy-loop processes during the runs")
    args = parser.parse_args()

    # A stop from outside must also pass through the finally below, or the busy processes stay.
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(143))
    busy = []
    try:
        for _ in range(args.busy):
            busy.append(subprocess.Popen([sys.executable, "-I", "-c", "while True: pass"]))
        red = run_all(args.test_class, args.runs)
    finally:
        for process in busy:
            process.kill()
        for process in busy:
            process.wait()
    print(f"runs: {args.runs}, red: {red}")
    return 1 if red else 0


if __name__ == "__main__":
    sys.exit(main())

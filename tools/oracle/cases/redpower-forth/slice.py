#!/usr/bin/env python3
"""Puts together the original computer of RedPower 2 (processor, monitor, disk drive), cut by the cases redpower-cpu and
redpower-bus, so that Compare.java can boot the original system disk in it beside ours in CpuCore, DisplayRule and
DiskRule. The two original programs are only copied, as bytes, to "original" beside the output folder, and ours to
"ours"; nothing of theirs is read here or kept. Stops when one of ours is not what its sources give. The sources of ours and their assembler go to "build", where Faults.java
changes them.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import shutil
import subprocess
import sys
from pathlib import Path

sys.dont_write_bytecode = True
here = Path(__file__).resolve()
named, out = Path(sys.argv[1]), Path(sys.argv[2])
work = out.parent
control = named / "RedPowerControl-2.0pr5b2/eloraam/control"
repo = here.parents[4]
data = repo / "src/main/resources/data/good-old-times/redpower"

forth = repo / "tools/redpower-forth"
for image, sources in (("boot.bin", ("boot.s",)), ("system_disk.img", ("system.s", "kernel.fs", "words.fs", "end.s"))):
    subprocess.run([sys.executable, "-I", str(repo / "tools/redpower-asm.py"), *(str(forth / each) for each in sources),
                    "--check", str(data / image)], check=True)

for case in ("redpower-bus", "redpower-cpu"):
    subprocess.run([sys.executable, "-I", str(here.parents[1] / case / "slice.py"), str(named), str(work / case / "src")],
                   check=True)
# The world and the search of the processor's case take the place of the other's, which only its own search needs.
shutil.copytree(work / "redpower-bus/src/eloraam/control", out / "eloraam/control", dirs_exist_ok=True)
shutil.copytree(work / "redpower-cpu/src", out, dirs_exist_ok=True)

for folder, files in (("original", (control / "rpcboot.bin", control / "redforth.img")),
                      ("ours", (data / "boot.bin", data / "system_disk.img"))):
    (work / folder).mkdir()
    for file, name in zip(files, ("boot.bin", "system_disk.img")):
        if file.is_file():
            shutil.copyfile(file, work / folder / name)

shutil.copytree(forth, work / "build/tools/redpower-forth")
(work / "build/tools/tables").mkdir()
for file in ("tools/redpower-asm.py", "tools/tables/redpower-opcodes.json"):
    shutil.copyfile(repo / file, work / "build" / file)

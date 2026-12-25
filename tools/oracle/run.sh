#!/usr/bin/env bash
# Runs our rule beside the original's own methods, cut out of .reference/ at run time.
#   tools/oracle/run.sh <case> <empty work folder> [--reference <dir>] [<argument of the case>...]
# <case>: a folder of tools/oracle/cases/. The original's code goes only to the work folder.
# --reference: default <repo>/.reference/ftb-retro; when it is absent, says so and exits 0.
# armor --faults, bees --faults, backpacks --faults, ee2-area --faults, ee2-armor --faults, ee2-blast --faults, ee2-charge --faults, ee2-collector --faults, ee2-condenser --faults, ee2-furnace --faults, ee2-mobs --faults, ee2-relay --faults, ee2-stone --faults, ee2-storage --faults, ee2-tablet --faults, microblocks --faults, portalgun-turret --faults, redpower-bench --faults, redpower-shrink --faults, wireless-bolt --faults, wireless-ether --faults, wireless-jam --faults, wireless-needle --faults: plants each wrong rule of the case and exits 0 only when all of them are caught.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; root="$(cd "$here/../.." && pwd)"
usage() { sed -n 2,6p "$0" >&2; exit 2; }
[ "$#" -ge 2 ] || usage
name="$1"; work="$2"; shift 2
reference="$root/.reference/ftb-retro"
args=()
while [ "$#" -gt 0 ]; do
  case "$1" in
    --reference) [ "$#" -ge 2 ] || usage; reference="$2"; shift 2;;
    *) args+=("$1"); shift;;
  esac
done
cases="$here/cases"
[ -d "$cases/$name" ] || { echo "oracle: no case $name in $cases" >&2; exit 2; }
if [ ! -d "$reference" ]; then echo "oracle: $reference is absent, $name not run"; exit 0; fi
if [ -d "$work" ] && [ -n "$(ls -A "$work")" ]; then echo "oracle: $work is not empty" >&2; exit 2; fi
named="$reference/decompiled-named"
: "${JAVA_HOME:=$(ls -d "$HOME"/.jdks/jdk-25* | sed -n 1p)}"

# compile <name of the class folder> <slice script> <our Java files>...
compile() {
  local out="$work/$1" slice="$2"; shift 2
  mkdir -p "$out/src" "$out/classes"
  python3 -I "$slice" "$named" "$out/src"
  "$JAVA_HOME/bin/javac" -nowarn -d "$out/classes" $(find "$out/src" -name '*.java') "$@"
}
# run <name of the class folder> <main class> <arguments>...
run() { local out="$work/$1"; shift; "$JAVA_HOME/bin/java" -Xss64m -cp "$out/classes" "$@"; }
# planted <our Java file> <other Java files of ours it needs>...: the case with a copy of our rule for each entry
# of its Faults.java, one text changed in each, against a sample; exits 0 only when all of them are caught.
planted() {
  local rule="$1" faults="$cases/$name/Faults.java" text old new rest fault count missed=0
  shift
  count="$("$JAVA_HOME/bin/java" "$faults" count)"; text="$(<"$rule")"
  for ((fault = 1; fault <= count; fault++)); do
    old="$("$JAVA_HOME/bin/java" "$faults" old "$fault")"; new="$("$JAVA_HOME/bin/java" "$faults" new "$fault")"
    rest="${text#*"$old"}"
    [[ "$rest" != "$text" && "$rest" != *"$old"* ]] || { echo "oracle: the text of fault $fault is not once in $rule" >&2; exit 2; }
    mkdir -p "$work/rule-$fault"; printf '%s\n' "${text/"$old"/"$new"}" >"$work/rule-$fault/${rule##*/}"
    compile "fault-$fault" "$cases/$name/slice.py" "$cases/$name/Compare.java" "$work/rule-$fault/${rule##*/}" "$@"
  done
  for ((fault = 1; fault <= count; fault++)); do
    { status=0; run "fault-$fault" Compare --sample >"$work/fault-$fault.txt" || status=$?; echo "exit=$status" >>"$work/fault-$fault.txt"; } &
  done
  wait
  for ((fault = 1; fault <= count; fault++)); do
    echo "fault $fault, $("$JAVA_HOME/bin/java" "$faults" what "$fault"): $(grep -m1 -oE 'differences=[1-9][0-9,]*' "$work/fault-$fault.txt" || echo "no difference")"
    # Caught = exit 1 with differences counted: a crash has no count.
    { grep -q '^exit=1$' "$work/fault-$fault.txt" && grep -q 'differences=[1-9]' "$work/fault-$fault.txt"; } || { echo "oracle: fault $fault was not caught" >&2; missed=1; }
  done
  exit "$missed"
}

case "$name" in
  microblocks | redpower-shrink | redpower-bench)
    micro="$root/src/main/java/com/goodoldtimes/redpower/micro"
    case "$name" in
      microblocks) rules=("$micro/Micro.java");;
      redpower-shrink) rules=("$micro"/{MicroGeometry,Micro}.java);;
      redpower-bench) rules=("$micro/BenchRefillRule.java");;
    esac
    if [ "${args[*]-}" = --faults ]; then planted "${rules[@]}"; fi
    compile case "$cases/$name/slice.py" "$cases/$name/Compare.java" "${rules[@]}"
    run case Compare ${args[@]+"${args[@]}"}
    ;;
  wireless-ether | wireless-jam | wireless-bolt | wireless-needle)
    ether="$root/src/main/java/com/goodoldtimes/wirelessredstone/ether"
    case "$name" in
      wireless-ether) rule="$ether/Ether.java";;
      wireless-jam) rule="$ether/JamRule.java";;
      wireless-bolt) rule="$ether/BoltRule.java";;
      wireless-needle) rule="$ether/NeedleRule.java";;
    esac
    if [ "${args[*]-}" = --faults ]; then planted "$rule"; fi
    compile case "$cases/$name/slice.py" "$cases/$name/Compare.java" "$rule"
    run case Compare ${args[@]+"${args[@]}"}
    ;;
  redpower-logic)
    compile logic "$cases/$name/build.py" "$cases/$name/Experiments.java" "$cases/$name/JacketMask.java"
    run logic Experiments
    run logic JacketMask
    # The fit rule needs the original CoverLib, cut by the microblocks case.
    compile covers "$cases/microblocks/slice.py" "$cases/$name/JacketFit.java"
    run covers JacketFit
    ;;
  armor)
    compile case "$cases/$name/slice.py" "$cases/$name"/*.java "$root/src/main/java/com/goodoldtimes/ic2/item/ArmorRule.java"
    if [ "${args[*]-}" = --faults ]; then
      for fault in 1 2 3 4; do
        { status=0; run case Compare --fault "$fault" >"$work/fault-$fault.txt" || status=$?; echo "exit=$status" >>"$work/fault-$fault.txt"; } &
      done
      wait
      missed=0
      for fault in 1 2 3 4; do
        out="$(<"$work/fault-$fault.txt")"
        echo "fault $fault: $(grep '^cases=' <<<"$out"), in what is left alone $(sed -n 's/^differences in what is left alone.*: //p' <<<"$out")"
        # Caught = exit 1 with a count (a crash has none), and seen also where only what is left differs.
        [[ "$out" == *cases=*exit=1 && "$out" != *"equal wear: 0"* ]] || { echo "oracle: fault $fault was not caught" >&2; missed=1; }
      done
      exit "$missed"
    else
      run case Compare ${args[@]+"${args[@]}"}
    fi
    ;;
  bees)
    rules="$root/src/main/java/com/goodoldtimes/forestry/apiculture"
    compile case "$cases/$name/slice.py" "$cases/$name"/*.java "$rules"/{BeeTables,Genome,ClimateRule,BreedingRule,BeeRule,FlowerRule}.java
    if [ "${args[*]-}" = --faults ]; then
      for fault in {1..11}; do
        { status=0; run case Compare --fault "$fault" >"$work/fault-$fault.txt" || status=$?; echo "exit=$status" >>"$work/fault-$fault.txt"; } &
      done
      wait
      missed=0
      for fault in {1..11}; do
        echo "fault $fault: $(grep '^cases=' "$work/fault-$fault.txt" || echo "no count")$(sed -n 's/^mutations.*; differences/, differences/p' "$work/fault-$fault.txt")"
        # Caught = exit 1 with differences counted: a crash has no count.
        { grep -q '^exit=1$' "$work/fault-$fault.txt" && grep -q '^cases=.* differences=[1-9]' "$work/fault-$fault.txt"; } || { echo "oracle: fault $fault was not caught" >&2; missed=1; }
      done
      exit "$missed"
    else
      run case Compare ${args[@]+"${args[@]}"}
    fi
    ;;
  backpacks)
    rules="$root/src/main/java/com/goodoldtimes/forestry/storage"
    compile case "$cases/$name/slice.py" "$cases/$name"/*.java "$rules"/{BackpackRule,ResupplyRule}.java
    if [ "${args[*]-}" = --faults ]; then
      for fault in {1..7}; do
        { status=0; run case Compare --fault "$fault" >"$work/fault-$fault.txt" || status=$?; echo "exit=$status" >>"$work/fault-$fault.txt"; } &
      done
      wait
      missed=0
      for fault in {1..7}; do
        echo "fault $fault: $(grep '^cases=' "$work/fault-$fault.txt" || echo "no count")"
        # Caught = exit 1 with differences counted: a crash has no count.
        { grep -q '^exit=1$' "$work/fault-$fault.txt" && grep -q '^cases=.* differences=[1-9]' "$work/fault-$fault.txt"; } || { echo "oracle: fault $fault was not caught" >&2; missed=1; }
      done
      exit "$missed"
    else
      run case Compare ${args[@]+"${args[@]}"}
    fi
    ;;
  ee2-charge)
    compile case "$cases/$name/slice.py" "$cases/$name"/*.java "$root/src/main/java/com/goodoldtimes/ee2/charge/ChargeRule.java"
    if [ "${args[*]-}" = --faults ]; then
      missed=0
      for fault in {1..5}; do
        { status=0; run case Compare --fault "$fault" >"$work/fault-$fault.txt" || status=$?; echo "exit=$status" >>"$work/fault-$fault.txt"; }
        echo "fault $fault: $(grep '^cases=' "$work/fault-$fault.txt" || echo "no count")"
        # Caught = exit 1 with differences counted: a crash has no count.
        { grep -q '^exit=1$' "$work/fault-$fault.txt" && grep -q '^cases=.* differences=[1-9]' "$work/fault-$fault.txt"; } || { echo "oracle: fault $fault was not caught" >&2; missed=1; }
      done
      exit "$missed"
    else
      run case Compare ${args[@]+"${args[@]}"}
    fi
    ;;
  ee2-stone)
    compile case "$cases/$name/slice.py" "$cases/$name"/*.java "$root/src/main/java/com/goodoldtimes/ee2/stone"/{StoneAreaRule,StoneExchangeRule}.java
    if [ "${args[*]-}" = --faults ]; then
      missed=0
      for fault in {1..7}; do
        { status=0; run case Compare --fault "$fault" >"$work/fault-$fault.txt" || status=$?; echo "exit=$status" >>"$work/fault-$fault.txt"; }
        echo "fault $fault: $(grep '^cases=' "$work/fault-$fault.txt" || echo "no count")"
        # Caught = exit 1 with differences counted: a crash has no count.
        { grep -q '^exit=1$' "$work/fault-$fault.txt" && grep -q '^cases=.* differences=[1-9]' "$work/fault-$fault.txt"; } || { echo "oracle: fault $fault was not caught" >&2; missed=1; }
      done
      exit "$missed"
    else
      run case Compare ${args[@]+"${args[@]}"}
    fi
    ;;
  portalgun-turret)
    compile case "$cases/$name/slice.py" "$cases/$name"/*.java "$root/src/main/java/com/goodoldtimes/portalgun/rule"/{TurretRule,ProjectileRule}.java
    run case Compare ${args[@]+"${args[@]}"}
    ;;
  *)
    # A case with a file "rules" (one repo-relative Java path of our rules per line, the one with the faults first)
    # is compiled with them; --faults then plants them, with Compare.java and these files alone.
    rules=()
    if [ -f "$cases/$name/rules" ]; then
      while IFS= read -r rule || [ -n "$rule" ]; do [ -z "$rule" ] || rules+=("$root/$rule"); done <"$cases/$name/rules"
      if [ "${args[*]-}" = --faults ]; then planted "${rules[@]}"; fi
    fi
    compile case "$cases/$name/slice.py" "$cases/$name"/*.java ${rules[@]+"${rules[@]}"}
    run case Compare ${args[@]+"${args[@]}"}
    ;;
esac

#!/usr/bin/env python3
"""Imports every device sound of the original Portal Gun into the mod's sounds folder.

The owner's decision (2026-12-14, docs/modpack/portal-gun.md): the sounds are the
original files, copied; the event names, the constants and the subtitles are ours.
The game plays only Ogg Vorbis, so each .ogg is copied byte for byte and each .wav is
converted with sox (quality 5). Python 3 standard library plus /usr/bin/sox.

Usage (from the repository root, or any folder):
    python3 -I tools/import-portalgun-sounds.py --source <folder>

<folder> is the parent of the original's `sound/` and `streaming/` folders, under
.reference/ftb-retro/original/mods/portalgun/resources/ of the main checkout (an agent
worktree has none, so pass the main checkout's absolute path; the default is that
folder of the main checkout of this repository).

It copies and converts the files into sounds/portalgun/, writes the events into
sounds.json after the last `portalgun.` event and prints, to paste, the constants of
PortalGunSounds, the subtitle lines of both lang files and the rows of
PortalGunSoundsDataTest.EVENTS. Running it again changes nothing.
"""

import argparse
import re
import shutil
import subprocess
import sys
from pathlib import Path

SOX = "/usr/bin/sox"
REPO = Path(__file__).resolve().parent.parent
ASSETS = REPO / "src/main/resources/assets/good-old-times"
TARGET = ASSETS / "sounds/portalgun"
SOUNDS_JSON = ASSETS / "sounds.json"
DEFAULT_SOURCE = Path.home() / "good-old-times/.reference/ftb-retro/original/mods/portalgun/resources"

# Sources: ("file", <stem>) one .ogg of sound/portalgun/; ("family", <prefix>) the files of
# sound/portalgun/turret/ named the prefix plus an optional "_" and a number (the count is
# checked); ("hum", <n>) heploop/energy_sing_<n>_loop.ogg; ("radio", <n>) radioloop<n>a.wav;
# ("stream", <source file under streaming/>, <our name>); ("existing", <sound name>).
# Volume: (constant, value) or None. Subtitle: (English, Portuguese) or None.

EFFECTS = [
    # name, source stems, volume constant, volume, English, Portuguese, when it plays
    ("plate_launch", ["afp_launch"], "VOLUME_PLATE_LAUNCH", "0.5F", "Launch Plate launches", "Plataforma de Salto lança",
     "A launch plate throws what stands on it."),
    ("pedestal_fire", ["apg_firing"], "VOLUME_PEDESTAL_FIRE", "0.4F", "Pedestal charges", "Pedestal carrega",
     "A gun pedestal charges to fire."),
    ("pedestal_turn", ["apg_turn"], "VOLUME_PEDESTAL_TURN", "0.2F", "Pedestal turns", "Pedestal gira",
     "A gun pedestal turns."),
    ("vent_open", ["dropper_iris_open_01", "dropper_iris_open_02"], "VOLUME_VENT_OPEN", "0.1F", "Vent opens", "Duto se abre",
     "A cube vent opens to drop a cube."),
    ("vent_close", ["dropper_iris_close_01"], "VOLUME_VENT_CLOSE", "0.1F", "Vent closes", "Duto se fecha",
     "A cube vent closes."),
    ("pellet_bounce", ["energy_bounce1", "energy_bounce2"], "VOLUME_PELLET_BOUNCE", "0.4F", "Energy Pellet bounces",
     "Esfera de Energia quica", "An energy pellet bounces off a surface."),
    ("pellet_burst", ["energy_sing_explosion1"], "VOLUME_PELLET_BURST", "0.4F", "Energy Pellet bursts",
     "Esfera de Energia estoura", "An energy pellet bursts; louder when it kills ({@link #VOLUME_PELLET_BURST_KILL})."),
    ("pellet_launch", ["energy_sing_flyby1", "energy_sing_flyby2"], "VOLUME_PELLET_LAUNCH", "0.5F",
     "Energy Pellet launches", "Esfera de Energia é lançada", "A pellet launcher fires a pellet."),
    ("pellet_caught", ["superphys_small_zap1", "superphys_small_zap2", "superphys_small_zap3", "superphys_small_zap4"],
     "VOLUME_PELLET_CAUGHT", "1.0F", "Energy Pellet is caught", "Esfera de Energia é capturada",
     "A pellet catcher takes a pellet."),
    ("field_start", ["fizzler_start_01"], "VOLUME_FIELD_START", "0.1F", "Dissolving Field powers up",
     "Campo de Desintegração liga", "A dissolving field turns on."),
    ("field_stop", ["fizzler_shutdown_01"], "VOLUME_FIELD_STOP", "0.3F", "Dissolving Field powers down",
     "Campo de Desintegração desliga", "A dissolving field turns off."),
    ("beam_start", ["laser_activation_01"], "VOLUME_BEAM_START", "0.1F", "Heat Beam ignites", "Feixe Térmico acende",
     "A heat beam emitter lights its beam."),
    ("beam_receiver_on", ["laser_node_power_on"], "VOLUME_BEAM_RECEIVER_ON", "0.3F", "Beam Receiver powers up",
     "Receptor de Feixe liga", "A beam receiver or sensor is hit by a beam."),
    ("beam_receiver_off", ["laser_node_power_off"], "VOLUME_BEAM_RECEIVER_OFF", "0.3F", "Beam Receiver powers down",
     "Receptor de Feixe desliga", "A beam receiver or sensor loses its beam."),
    ("beam_burn", ["pl_burnpain1", "pl_burnpain2", "pl_burnpain3"], "VOLUME_BEAM_BURN", "0.2F", "Heat Beam sears",
     "Feixe Térmico queima", "A heat beam burns a creature."),
    ("grab_start", ["object_use_start_01"], "VOLUME_GRAB_START", "0.3F", "Portal Gun grabs", "Arma de Portais agarra",
     "The player picks something up with the gun."),
    ("grab_stop", ["object_use_stop_01"], "VOLUME_GRAB_STOP", "0.3F", "Portal Gun lets go", "Arma de Portais solta",
     "The player lets go of what the gun holds."),
    ("grab_fail", ["object_use_failure_01"], "VOLUME_GRAB_FAIL", "0.3F", "Portal Gun grabs nothing",
     "Arma de Portais não agarra nada", "The grab key finds nothing to hold."),
    ("cube_bounce", ["phys_bouncy_cube_lg_01", "phys_bouncy_cube_lg_02", "phys_bouncy_cube_lg_03", "phys_bouncy_cube_lg_04"],
     "VOLUME_CUBE_BOUNCE", "0.2F", "Cube bounces", "Cubo quica", "A bouncing cube lands."),
]

# name, family prefix, count, volume constant, volume, English, Portuguese, when it plays
TURRET = [
    ("turret_deploy_move", "deploy", 1, "VOLUME_TURRET_DEPLOY_MOVE", "0.4F", "Turret opens", "Torreta se abre",
     "A turret opens its wings."),
    ("turret_retract_move", "retract", 1, "VOLUME_TURRET_RETRACT_MOVE", "0.4F", "Turret closes", "Torreta se fecha",
     "A turret closes its wings."),
    ("turret_shoot", "shoot", 3, "VOLUME_TURRET_SHOOT", "0.4F", "Turret fires", "Torreta atira", "A turret fires."),
    ("turret_ricochet", "ric", 5, "VOLUME_TURRET_RICOCHET", "0.05F", "Bullet ricochets", "Bala ricocheteia",
     "A turret bullet ricochets."),
    ("turret_bullet_pass", "bulletltor", 11, "VOLUME_TURRET_BULLET_PASS", "0.1F", "Bullet whizzes", "Bala zune",
     "A turret bullet flies past."),
    ("turret_bullet_hit", "flesh_impact_bullet", 5, "VOLUME_TURRET_BULLET_HIT", "0.05F", "Bullet hits", "Bala acerta",
     "A turret bullet hits a creature."),
]
VOICES = [
    ("turret_voice_active", "turret_active", 7, "A guard turret finds a target."),
    ("turret_voice_autosearch", "turret_autosearch", 5, "A guard turret searches on its own."),
    ("turret_voice_deploy", "turret_deploy", 5, "A guard turret opens."),
    ("turret_voice_disabled", "turret_disabled", 6, "A guard turret shuts down."),
    ("turret_voice_drowning", "turret_fizzler", 1, "A guard turret is under water."),
    ("turret_voice_onfire", "turret_onfire", 10, "A guard turret is on fire."),
    ("turret_voice_pickup", "turret_pickup", 10, "A guard turret is picked up."),
    ("turret_voice_retire", "turret_retire", 6, "A guard turret loses its target and closes."),
    ("turret_voice_search", "turret_search", 3, "A guard turret looks for a lost target."),
    ("turret_voice_shotat", "turret_shotat", 3, "A guard turret is shot at."),
    ("turret_voice_launched", "turretlaunched", 11, "A guard turret is thrown."),
    ("faulty_voice_deploy", "defective_deploy", 7, "A faulty turret opens."),
    ("faulty_voice_dryfire", "defective_dryfire", 9, "A faulty turret fires with nothing."),
    ("faulty_voice_around", "defective_entityaround", 5, "A faulty turret has something around it."),
    ("faulty_voice_intro", "defective_intro", 6, "A faulty turret is placed."),
    ("faulty_voice_lost", "defective_losttarget", 11, "A faulty turret loses its target."),
    ("faulty_voice_pickup", "defective_pickup", 5, "A faulty turret is picked up."),
    ("faulty_voice_retire", "defective_retire", 6, "A faulty turret closes."),
    ("faulty_voice_found", "defective_targetfound", 10, "A faulty turret finds a target."),
    ("singing_voice_death", "different_death", 1, "A singing turret is knocked over."),
    ("singing_voice_intro", "different_intro", 1, "A singing turret is placed."),
    ("singing_voice_chatter", "different_turret", 11, "A singing turret speaks."),
]
HUM_VOLUME = ("VOLUME_PELLET_HUM", "0.3F")
RADIO_VOLUME = ("VOLUME_RADIO", "0.4F")
VOICE_VOLUME = ("VOLUME_TURRET_VOICE", "0.4F")
HUM = ("Energy Pellet hums", "Esfera de Energia zumbe")
RADIO = ("Radio plays", "Rádio toca")
VOICE = ("Turret speaks", "Torreta fala")
SERENADE = ("turret_serenade", "turret_wife_serenade.ogg", "turret_song", ("Turrets sing", "Torretas cantam"))
DISC_RADIO = ("disc_radio_tune", "radioloop.ogg", "radio_tune")
DISC_CLOSING = ("disc_closing_song", "good-old-times:musicbox/still_alive")
DISC_SECOND = ("disc_second_closing_song", "good-old-times:musicbox/want_you_gone")

PREFIX = "good-old-times:portalgun/"


def sox_convert(source, target):
    if target.exists():
        return False
    subprocess.run([SOX, str(source), "-C", "5", str(target)], check=True)
    return True


def copy(source, target):
    if target.exists() and target.read_bytes() == source.read_bytes():
        return False
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(source, target)
    return True


def family(folder, prefix, count):
    """The stems of the folder's files named the prefix plus an optional '_' and a number, sorted by number."""
    pattern = re.compile(rf"^{re.escape(prefix)}(_?)(\d*)\.ogg$")
    found = []
    for path in folder.iterdir():
        match = pattern.match(path.name)
        if match and (match.group(2) or match.group(1) == ""):
            found.append((int(match.group(2) or 0), path.stem))
    found.sort()
    if len(found) != count:
        sys.exit(f"family {prefix}: {len(found)} files in {folder}, the plan says {count}")
    return [stem for _, stem in found]


def build(source):
    """The table: events as dicts in file order, and the copy jobs."""
    sound = source / "sound/portalgun"
    turret = sound / "turret"
    events, jobs = [], []

    def add(name, sounds, subtitle, volume=None, when="", stream=False, constant=True):
        events.append({"name": name, "sounds": sounds, "subtitle": subtitle, "volume": volume, "when": when,
                       "stream": stream, "constant": constant})

    for name, stems, vconst, value, english, portuguese, when in EFFECTS:
        for stem in stems:
            jobs.append(("copy", sound / f"{stem}.ogg", TARGET / f"{stem}.ogg"))
        add(name, [PREFIX + s for s in stems], (english, portuguese), (vconst, value), when)
    for n in range(1, 18):
        stem = f"energy_sing_{n}_loop"
        jobs.append(("copy", sound / "heploop" / f"{stem}.ogg", TARGET / f"{stem}.ogg"))
        add(f"pellet_hum_{n}", [PREFIX + stem], HUM, HUM_VOLUME, "A pellet hums in flight.", constant=False)
    for name, prefix, count, vconst, value, english, portuguese, when in TURRET:
        stems = family(turret, prefix, count)
        for stem in stems:
            jobs.append(("copy", turret / f"{stem}.ogg", TARGET / "turret" / f"{stem}.ogg"))
        add(name, [PREFIX + "turret/" + s for s in stems], (english, portuguese), (vconst, value), when)
    for name, prefix, count, when in VOICES:
        stems = family(turret, prefix, count)
        for stem in stems:
            jobs.append(("copy", turret / f"{stem}.ogg", TARGET / "turret" / f"{stem}.ogg"))
        add(name, [PREFIX + "turret/" + s for s in stems], VOICE, VOICE_VOLUME, when)
    for n in range(1, 23):
        stem = f"radioloop{n}a"
        jobs.append(("convert", sound / "radioloop" / f"{stem}.wav", TARGET / f"{stem}.ogg"))
        add(f"radio_{n}", [PREFIX + stem], RADIO, RADIO_VOLUME, "A radio plays a piece.", constant=False)
    streaming = source / "streaming/portalgun"
    name, original, ours, subtitle = SERENADE
    jobs.append(("copy", streaming / original, TARGET / "music" / f"{ours}.ogg"))
    add(name, [PREFIX + f"music/{ours}"], subtitle, None, "Four singing turrets sing the song.", stream=True)
    name, original, ours = DISC_RADIO
    jobs.append(("copy", streaming / original, TARGET / "music" / f"{ours}.ogg"))
    add(name, [PREFIX + f"music/{ours}"], None, None, "The radio tune disc plays in a jukebox.", stream=True)
    add(DISC_CLOSING[0], [DISC_CLOSING[1]], None, None, "The closing song disc plays in a jukebox.", stream=True)
    add(DISC_SECOND[0], [DISC_SECOND[1]], None, None, "The second closing song disc plays in a jukebox.", stream=True)
    return events, jobs


def json_block(events):
    lines = []
    for event in events:
        if event["stream"]:
            sounds = ", ".join('{ "name": "%s", "stream": true }' % s for s in event["sounds"])
            sounds = f"[ {sounds} ]"
        else:
            sounds = "[" + ", ".join(f'"{s}"' for s in event["sounds"]) + "]"
        body = f'\t\t"sounds": {sounds}'
        if event["subtitle"]:
            body += f',\n\t\t"subtitle": "subtitles.good-old-times.portalgun.{event["name"]}"'
        lines.append(f'\t"portalgun.{event["name"]}": {{\n{body}\n\t}}')
    return ",\n".join(lines)


def write_sounds_json(events):
    text = SOUNDS_JSON.read_text(encoding="utf-8")
    block = json_block(events)
    if block in text:
        return False
    first = '\t"portalgun.%s"' % events[0]["name"]
    if first in text:
        sys.exit("sounds.json holds some of these events but not exactly this block: fix by hand")
    marker = '\t"portalgun.reset": {\n\t\t"sounds": ["good-old-times:portalgun/wpn_portal_fizzler_shimmy_01"],\n' \
             '\t\t"subtitle": "subtitles.good-old-times.portalgun.reset"\n\t}'
    if marker not in text:
        sys.exit("the last portalgun. event of sounds.json is not where the script expects it")
    SOUNDS_JSON.write_text(text.replace(marker, marker + ",\n" + block), encoding="utf-8")
    return True


def java_constants(events):
    out = []
    for event in events:
        if not event["constant"]:
            continue
        const = event["name"].upper()
        out.append(f"\t/** {event['when']} */\n\tpublic static final SoundEvent {const} = register(\"{event['name']}\");")
    out.append("\t/** The pellet's hum pieces, played in order. */\n"
               "\tpublic static final List<SoundEvent> PELLET_HUM = registerAll(\"pellet_hum_\", 17);")
    out.append("\t/** The radio's pieces, played in order. */\n"
               "\tpublic static final List<SoundEvent> RADIO = registerAll(\"radio_\", 22);")
    out.append("")
    seen = set()
    for event in events:
        if not event["volume"]:
            continue
        const, value = event["volume"]
        if const in seen:
            continue
        seen.add(const)
        out.append(f"\t/** Volume of the sound when {event['when'][0].lower() + event['when'][1:].rstrip('.')}"
                   f"{' (every voice family)' if const == 'VOLUME_TURRET_VOICE' else ''}. */\n"
                   f"\tpublic static final float {const} = {value};")
        if const == "VOLUME_PELLET_BURST":
            out.append("\t/** Volume of a pellet bursting when it kills. */\n"
                       "\tpublic static final float VOLUME_PELLET_BURST_KILL = 1.0F;")
    return "\n".join(out)


def lang_lines(events, column):
    lines = []
    for event in events:
        if event["subtitle"]:
            value = event["subtitle"][column]
            lines.append(f'\t"subtitles.good-old-times.portalgun.{event["name"]}": "{value}",')
    return "\n".join(lines)


def test_rows(events):
    rows = []
    for event in events:
        names = event["sounds"]
        if len(names) > 1 and all(n.startswith(PREFIX) for n in names):
            files = "List.of(" + ", ".join(f'"{n[len(PREFIX):]}"' for n in names) + ")"
        else:
            files = "List.of(" + ", ".join(f'"{n[len(PREFIX):]}"' if n.startswith(PREFIX) else f'"{n}"' for n in names) + ")"
        if event["subtitle"]:
            rows.append(f'\t\t\tnew Event("{event["name"]}", {files}, "{event["subtitle"][0]}", "{event["subtitle"][1]}")')
        else:
            rows.append(f'\t\t\tnew Event("{event["name"]}", {files}, null, null)')
    return ",\n".join(rows)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--source", type=Path, default=DEFAULT_SOURCE,
                        help="the parent of the original's sound/ and streaming/ folders")
    parser.add_argument("--print-only", action="store_true", help="print the pasteable parts and change nothing")
    args = parser.parse_args()
    if not (args.source / "sound/portalgun").is_dir():
        print(f"missing source folder: {args.source / 'sound/portalgun'}", file=sys.stderr)
        return 1
    events, jobs = build(args.source)
    if not args.print_only:
        changed = 0
        for kind, source, target in jobs:
            if not source.is_file():
                sys.exit(f"missing source file: {source}")
            target.parent.mkdir(parents=True, exist_ok=True)
            changed += copy(source, target) if kind == "copy" else sox_convert(source, target)
        print(f"files written: {changed} of {len(jobs)}")
        print(f"sounds.json {'changed' if write_sounds_json(events) else 'unchanged'}")
    print("=== PortalGunSounds constants ===")
    print(java_constants(events))
    print("=== en_us.json subtitle lines ===")
    print(lang_lines(events, 0))
    print("=== pt_br.json subtitle lines ===")
    print(lang_lines(events, 1))
    print("=== PortalGunSoundsDataTest.EVENTS rows ===")
    print(test_rows(events))
    return 0


if __name__ == "__main__":
    sys.exit(main())

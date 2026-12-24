#!/usr/bin/env python3
"""Copies the original mods' sprites into the project's textures folder.

The owner's rule (docs/modpack/README.md, rule for the original material): the
original sprites are reused, adapted only as the 26.4 format needs. A 1.2.5
atlas (256 x 256, a 16 x 16 grid of tiles, index = row * 16 + column) is cut
into one PNG per block face, item or icon; a whole file is copied byte for byte
(a chest skin is the exception: its regions move, see CHEST_SKIN).
Each tile index comes from the original code that names it, never from the
picture. Python 3 standard library only (zipfile + zlib + struct, no PIL).

Usage (from the repository root, or any folder):
    python3 -I tools/cut-sprites.py --reference <dir>          write every sprite
    python3 -I tools/cut-sprites.py --reference <dir> --check  cut in memory; exit 1
                                                               if a committed file
                                                               differs or is missing

<dir> holds original/mods/ with the mod archives (default <repo>/.reference/ftb-retro;
an agent worktree has none, so pass the main checkout's folder).

To add a sprite, one of (a path given twice is an error):
- the field "sprite" or "sprites" of a row of a generator table, tools/tables/*.json
  (format: the header of tools/gen-simple.py);
- a row in a file of tools/tables/sprites/*.json, for a texture with no such table:
  {"<path under the textures folder>": {"from": <source>, "tile": n}},
  {"from": <source>, "whole": true}, or {"from": <source>, "tiles": [a, b, ...]} = the
  tiles stacked top to bottom in one PNG, the frames of an animated texture (its
  .png.mcmeta is written by hand), or {"from": <source>, "layers": [a, b, ...]} = the
  tiles drawn one over the other, later on top, each pixel opaque or transparent; <source> is the name of a constant below, as
  "IC2_ITEMS", or ["<archive>", "<entry inside it>"];
- a row in SPRITES: path -> (archive, entry inside it, WHOLE or a tile index).
"""

import argparse
import importlib.util
import json
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TEXTURES_DIR = ROOT / "src/main/resources/assets/good-old-times/textures"
DEFAULT_REFERENCE = ROOT / ".reference/ftb-retro"
TABLES_DIR = ROOT / "tools/tables"

WHOLE = "whole"
CHEST_SKIN = "chest_skin"  # a whole 1.2.5 chest skin, its regions moved as the 26.4 ChestModel needs

# Archives (or loose mod folders), relative to <reference>/original/mods/.
BC_CORE = "buildcraft-client-A-core-3.1.5.zip"
IC2 = "industrialcraft-2-client_1.95b.jar"
FORESTRY = "forestry-client-A-1.4.4.5-FTB.jar"
ENDER_STORAGE = "EnderStorage-Client 1.1.1.zip"
RP_WORLD = "RedPowerWorld-2.0pr5b2.zip"
RP_CORE = "RedPowerCore-2.0pr5b2.zip"
RP_LIGHTING = "RedPowerLighting-2.0pr5b2.zip"
LOGISTICS = "LogisticsPipes-BC3-0.2.5B.zip"
WR_CORE = "WR-CBE Core-Client 1.2.2.zip"
WR_ADDONS = "WR-CBE Addons-Client 1.2.2.zip"
PORTALGUN = "portalgun"  # a loose folder, not an archive

# Entries inside the archives.
_BC = "net/minecraft/src/buildcraft/"
BC_BLOCKS = (BC_CORE, _BC + "core/gui/block_textures.png")
BC_ITEMS = (BC_CORE, _BC + "core/gui/item_textures.png")
BC_TRIGGERS = (BC_CORE, _BC + "core/gui/trigger_textures.png")
IC2_TRIGGERS = (IC2, "ic2/sprites/bctriggers.png")
IC2_CABLES = (IC2, "ic2/sprites/block_cable.png")
IC2_ITEMS = (IC2, "ic2/sprites/item_0.png")
FORESTRY_ITEMS = (FORESTRY, "gfx/items/items.png")
FORESTRY_BLOCKS = (FORESTRY, "gfx/blocks/blocks.png")
FORESTRY_LIQUIDS = (FORESTRY, "gfx/items/liquids.png")
_ES = "codechicken/enderstorage/"
ENDER_POUCH = (ENDER_STORAGE, _ES + "EnderPouch.png")
RP_WORLD_BLOCKS = (RP_WORLD, "eloraam/world/world1.png")
RP_WORLD_ITEMS = (RP_WORLD, "eloraam/world/worlditems1.png")
RP_BASE_BLOCKS = (RP_CORE, "eloraam/base/base1.png")
RP_BASE_ITEMS = (RP_CORE, "eloraam/base/items1.png")
RP_LIGHTING_BLOCKS = (RP_LIGHTING, "eloraam/lighting/lighting1.png")
WR_CORE_ITEMS = (WR_CORE, "codechicken/wirelessredstone/core/wireless1.png")
WR_ADDONS_ITEMS = (WR_ADDONS, "codechicken/wirelessredstone/addons/addons1.png")
_LP = "net/minecraft/src/buildcraft/krapht/gui/"
_LP_PIPES = "net/minecraft/src/buildcraft/logisticspipes/"
LOGISTICS_ITEMS = (LOGISTICS, _LP + "item_textures.png")
LOGISTICS_TRIGGERS = (LOGISTICS, _LP + "actiontriggers_textures.png")
PORTALGUN_BLOCKS = (PORTALGUN, "portalgun/blocks.png")

# EnderStorage colour order (the wool order), index 0..15.
ENDER_COLOURS = (
    "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
    "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black",
)


def _whole(archive, entry):
    return (archive, entry, WHOLE)


def _tile(source, index):
    return (source[0], source[1], index)


SPRITES = {
    # Marks: BlockMarker's sprite; BlockPathMarker's plain and lit sprites (lit while it shows its path).
    "block/land_mark.png": _tile(BC_BLOCKS, 57),
    "block/path_mark.png": _tile(BC_BLOCKS, 58),
    "block/path_mark_active.png": _tile(BC_BLOCKS, 59),
    # Filler (BlockFiller): sides; top and bottom off while idle, on while working.
    "block/filler_side.png": _tile(BC_BLOCKS, 66),
    "block/filler_top.png": _tile(BC_BLOCKS, 65),
    "block/filler_bottom.png": _tile(BC_BLOCKS, 65),
    "block/filler_top_active.png": _tile(BC_BLOCKS, 64),
    "block/filler_bottom_active.png": _tile(BC_BLOCKS, 64),
    # Builder (BlockBuilder).
    "block/builder_top.png": _tile(BC_BLOCKS, 54),
    "block/builder_front.png": _tile(BC_BLOCKS, 55),
    "block/builder_side.png": _tile(BC_BLOCKS, 53),
    # Architect table (BlockArchitect): the top it draws, its front and its sides.
    "block/architect_table_top.png": _tile(BC_BLOCKS, 51),
    "block/architect_table_front.png": _tile(BC_BLOCKS, 52),
    "block/architect_table_side.png": _tile(BC_BLOCKS, 48),
    # Blueprint library (BlockBlueprintLibrary): top and bottom share one tile.
    "block/blueprint_library_top.png": _tile(BC_BLOCKS, 53),
    "block/blueprint_library_side.png": _tile(BC_BLOCKS, 56),
    # Template and blueprint items (ItemBptTemplate, ItemBptBluePrint): blank and written.
    "item/template.png": _tile(BC_ITEMS, 80),
    "item/template_used.png": _tile(BC_ITEMS, 81),
    "item/blueprint.png": _tile(BC_ITEMS, 82),
    "item/blueprint_used.png": _tile(BC_ITEMS, 83),
    # Builders screens.
    "gui/container/filler.png": _whole(BC_CORE, _BC + "builders/gui/filler.png"),
    "gui/container/builder.png": _whole(BC_CORE, _BC + "builders/gui/builder.png"),
    "gui/container/builder_blueprint.png": _whole(BC_CORE, _BC + "builders/gui/builder_blueprint.png"),
    "gui/container/architect_table.png": _whole(BC_CORE, _BC + "builders/gui/template_gui.png"),
    "gui/container/blueprint_library_r.png": _whole(BC_CORE, _BC + "builders/gui/library_r.png"),
    "gui/container/blueprint_library_rw.png": _whole(BC_CORE, _BC + "builders/gui/library_rw.png"),
    # Filler patterns: the tile each Filler* class names (block atlas).
    "gui/filler/pattern_fill.png": _tile(BC_BLOCKS, 67),
    "gui/filler/pattern_remove.png": _tile(BC_BLOCKS, 68),
    "gui/filler/pattern_flatten.png": _tile(BC_BLOCKS, 69),
    "gui/filler/pattern_walls.png": _tile(BC_BLOCKS, 70),
    "gui/filler/pattern_pyramid.png": _tile(BC_BLOCKS, 71),
    "gui/filler/pattern_stairs.png": _tile(BC_BLOCKS, 72),
    # Mark lasers (the red and blue kinds of the core's laser helper).
    "entity/builders/laser_red.png": _tile(BC_BLOCKS, 2),
    "entity/builders/laser_blue.png": _tile(BC_BLOCKS, 1),
    # Laser (BlockLaser): the face it points to, the opposite face, the four others.
    "block/buildcraft_laser_top.png": _tile(BC_BLOCKS, 46),
    "block/buildcraft_laser_bottom.png": _tile(BC_BLOCKS, 47),
    "block/buildcraft_laser_side.png": _tile(BC_BLOCKS, 45),
    # Assembly table (BlockAssemblyTable): its bottom reuses the laser's back tile.
    "block/assembly_table_top.png": _tile(BC_BLOCKS, 108),
    "block/assembly_table_bottom.png": _tile(BC_BLOCKS, 47),
    "block/assembly_table_side.png": _tile(BC_BLOCKS, 107),
    # Chipsets (ItemRedstoneChipset, one tile per old damage value).
    "item/redstone_chipset.png": _tile(BC_ITEMS, 34),
    "item/redstone_iron_chipset.png": _tile(BC_ITEMS, 35),
    "item/redstone_golden_chipset.png": _tile(BC_ITEMS, 36),
    "item/redstone_diamond_chipset.png": _tile(BC_ITEMS, 37),
    "gui/container/assembly_table.png": _whole(BC_CORE, _BC + "factory/gui/assembly_table.png"),
    # Energy laser beams, by power (64 x 32 each).
    "entity/silicon/energy_laser_1.png": _whole(BC_CORE, _BC + "core/gui/laser_1.png"),
    "entity/silicon/energy_laser_2.png": _whole(BC_CORE, _BC + "core/gui/laser_2.png"),
    "entity/silicon/energy_laser_3.png": _whole(BC_CORE, _BC + "core/gui/laser_3.png"),
    "entity/silicon/energy_laser_4.png": _whole(BC_CORE, _BC + "core/gui/laser_4.png"),
    # Pipe wire items.
    "item/red_pipe_wire.png": _tile(BC_ITEMS, 64),
    "item/blue_pipe_wire.png": _tile(BC_ITEMS, 65),
    "item/green_pipe_wire.png": _tile(BC_ITEMS, 66),
    "item/yellow_pipe_wire.png": _tile(BC_ITEMS, 67),
    # Gate items (ItemGate, one tile per old damage value).
    "item/buildcraft_gate.png": _tile(BC_ITEMS, 38),
    "item/iron_and_gate.png": _tile(BC_ITEMS, 39),
    "item/iron_or_gate.png": _tile(BC_ITEMS, 40),
    "item/gold_and_gate.png": _tile(BC_ITEMS, 41),
    "item/gold_or_gate.png": _tile(BC_ITEMS, 42),
    "item/diamond_and_gate.png": _tile(BC_ITEMS, 43),
    "item/diamond_or_gate.png": _tile(BC_ITEMS, 44),
    # Gate screens, by number of slots.
    "gui/container/gate_single.png": _whole(BC_CORE, _BC + "transport/gui/gate_interface_1.png"),
    "gui/container/gate_iron.png": _whole(BC_CORE, _BC + "transport/gui/gate_interface_2.png"),
    "gui/container/gate_gold.png": _whole(BC_CORE, _BC + "transport/gui/gate_interface_3.png"),
    "gui/container/gate_diamond.png": _whole(BC_CORE, _BC + "transport/gui/gate_interface_4.png"),
    # Wires and gates drawn on a pipe (the pipe's tile while drawing each part), unlit and lit.
    "entity/gates/wire_red.png": _tile(BC_BLOCKS, 5),
    "entity/gates/wire_red_lit.png": _tile(BC_BLOCKS, 6),
    "entity/gates/wire_blue.png": _tile(BC_BLOCKS, 7),
    "entity/gates/wire_blue_lit.png": _tile(BC_BLOCKS, 8),
    "entity/gates/wire_green.png": _tile(BC_BLOCKS, 9),
    "entity/gates/wire_green_lit.png": _tile(BC_BLOCKS, 10),
    "entity/gates/wire_yellow.png": _tile(BC_BLOCKS, 11),
    "entity/gates/wire_yellow_lit.png": _tile(BC_BLOCKS, 12),
    "entity/gates/gate_single.png": _tile(BC_BLOCKS, 140),
    "entity/gates/gate_single_lit.png": _tile(BC_BLOCKS, 141),
    "entity/gates/gate_iron_and.png": _tile(BC_BLOCKS, 103),
    "entity/gates/gate_iron_and_lit.png": _tile(BC_BLOCKS, 104),
    "entity/gates/gate_iron_or.png": _tile(BC_BLOCKS, 105),
    "entity/gates/gate_iron_or_lit.png": _tile(BC_BLOCKS, 106),
    "entity/gates/gate_gold_and.png": _tile(BC_BLOCKS, 132),
    "entity/gates/gate_gold_and_lit.png": _tile(BC_BLOCKS, 133),
    "entity/gates/gate_gold_or.png": _tile(BC_BLOCKS, 134),
    "entity/gates/gate_gold_or_lit.png": _tile(BC_BLOCKS, 135),
    "entity/gates/gate_diamond_and.png": _tile(BC_BLOCKS, 136),
    "entity/gates/gate_diamond_and_lit.png": _tile(BC_BLOCKS, 137),
    "entity/gates/gate_diamond_or.png": _tile(BC_BLOCKS, 138),
    "entity/gates/gate_diamond_or_lit.png": _tile(BC_BLOCKS, 139),
    # Trigger icons: the tile each original trigger class names in the trigger atlas.
    "gui/gate/trigger_redstone_active.png": _tile(BC_TRIGGERS, 0),
    "gui/gate/trigger_redstone_inactive.png": _tile(BC_TRIGGERS, 1),
    "gui/gate/trigger_machine_active.png": _tile(BC_TRIGGERS, 64),
    "gui/gate/trigger_machine_inactive.png": _tile(BC_TRIGGERS, 65),
    "gui/gate/trigger_inventory_empty.png": _tile(BC_TRIGGERS, 36),
    "gui/gate/trigger_inventory_contains.png": _tile(BC_TRIGGERS, 37),
    "gui/gate/trigger_inventory_space.png": _tile(BC_TRIGGERS, 38),
    "gui/gate/trigger_inventory_full.png": _tile(BC_TRIGGERS, 39),
    "gui/gate/trigger_liquid_empty.png": _tile(BC_TRIGGERS, 32),
    "gui/gate/trigger_liquid_contains.png": _tile(BC_TRIGGERS, 33),
    "gui/gate/trigger_liquid_space.png": _tile(BC_TRIGGERS, 34),
    "gui/gate/trigger_liquid_full.png": _tile(BC_TRIGGERS, 35),
    "gui/gate/trigger_pipe_empty.png": _tile(BC_TRIGGERS, 48),
    "gui/gate/trigger_pipe_items.png": _tile(BC_TRIGGERS, 49),
    "gui/gate/trigger_pipe_liquids.png": _tile(BC_TRIGGERS, 50),
    "gui/gate/trigger_pipe_energy.png": _tile(BC_TRIGGERS, 51),
    "gui/gate/trigger_red_signal_active.png": _tile(BC_TRIGGERS, 3),
    "gui/gate/trigger_red_signal_inactive.png": _tile(BC_TRIGGERS, 2),
    "gui/gate/trigger_blue_signal_active.png": _tile(BC_TRIGGERS, 5),
    "gui/gate/trigger_blue_signal_inactive.png": _tile(BC_TRIGGERS, 4),
    "gui/gate/trigger_green_signal_active.png": _tile(BC_TRIGGERS, 7),
    "gui/gate/trigger_green_signal_inactive.png": _tile(BC_TRIGGERS, 6),
    "gui/gate/trigger_yellow_signal_active.png": _tile(BC_TRIGGERS, 9),
    "gui/gate/trigger_yellow_signal_inactive.png": _tile(BC_TRIGGERS, 8),
    "gui/gate/trigger_engine_blue.png": _tile(BC_TRIGGERS, 16),
    "gui/gate/trigger_engine_green.png": _tile(BC_TRIGGERS, 17),
    "gui/gate/trigger_engine_yellow.png": _tile(BC_TRIGGERS, 18),
    "gui/gate/trigger_engine_red.png": _tile(BC_TRIGGERS, 19),
    # Action icons, same atlas: redstone output shares the active redstone tile.
    "gui/gate/action_redstone.png": _tile(BC_TRIGGERS, 0),
    "gui/gate/action_red_signal.png": _tile(BC_TRIGGERS, 3),
    "gui/gate/action_blue_signal.png": _tile(BC_TRIGGERS, 5),
    "gui/gate/action_green_signal.png": _tile(BC_TRIGGERS, 7),
    "gui/gate/action_yellow_signal.png": _tile(BC_TRIGGERS, 9),
    "gui/gate/action_on.png": _tile(BC_TRIGGERS, 66),
    "gui/gate/action_off.png": _tile(BC_TRIGGERS, 67),
    "gui/gate/action_loop.png": _tile(BC_TRIGGERS, 68),
    # IndustrialCraft 2 triggers. Capacitor, charge and discharge: IC2's own trigger atlas.
    "gui/gate/trigger_ic2_capacitor_empty.png": _tile(IC2_TRIGGERS, 0),
    "gui/gate/trigger_ic2_capacitor_has_energy.png": _tile(IC2_TRIGGERS, 1),
    "gui/gate/trigger_ic2_capacitor_has_room.png": _tile(IC2_TRIGGERS, 1),
    "gui/gate/trigger_ic2_capacitor_full.png": _tile(IC2_TRIGGERS, 2),
    "gui/gate/trigger_ic2_charge_empty.png": _tile(IC2_TRIGGERS, 16),
    "gui/gate/trigger_ic2_charge_partial.png": _tile(IC2_TRIGGERS, 17),
    "gui/gate/trigger_ic2_charge_full.png": _tile(IC2_TRIGGERS, 18),
    "gui/gate/trigger_ic2_discharge_empty.png": _tile(IC2_TRIGGERS, 21),
    "gui/gate/trigger_ic2_discharge_partial.png": _tile(IC2_TRIGGERS, 19),
    "gui/gate/trigger_ic2_discharge_full.png": _tile(IC2_TRIGGERS, 20),
    # Working: IC2 points at BuildCraft's machine tiles.
    "gui/gate/trigger_ic2_working.png": _tile(BC_TRIGGERS, 64),
    "gui/gate/trigger_ic2_not_working.png": _tile(BC_TRIGGERS, 65),
    # Energy flow: the detector cable's tiles in IC2's cable atlas.
    "gui/gate/trigger_ic2_energy_flowing.png": _tile(IC2_CABLES, 193),
    "gui/gate/trigger_ic2_energy_not_flowing.png": _tile(IC2_CABLES, 192),
    # Fuel: the filled and the empty fuel can's icons in IC2's first item atlas.
    "gui/gate/trigger_ic2_has_fuel.png": _tile(IC2_ITEMS, 52),
    "gui/gate/trigger_ic2_no_fuel.png": _tile(IC2_ITEMS, 51),
    # Forestry blocks: apatite ore (BlockResource), bog earth and its mature form (BlockSoil).
    "block/apatite_ore.png": _tile(FORESTRY_BLOCKS, 0),
    "block/bog_earth.png": _tile(FORESTRY_BLOCKS, 13),
    "block/bog_earth_mature.png": _tile(FORESTRY_BLOCKS, 15),
    # Forestry items: the tile each item's setSprite names in ConfigureItems.
    "item/apatite.png": _tile(FORESTRY_ITEMS, 0),
    "item/forestry_fertilizer.png": _tile(FORESTRY_ITEMS, 1),
    "item/forestry_wrench.png": _tile(FORESTRY_ITEMS, 6),
    "item/bronze_gear.png": _tile(FORESTRY_ITEMS, 7),
    "item/biomass_bucket.png": _tile(FORESTRY_ITEMS, 8),
    "item/sturdy_machine.png": _tile(FORESTRY_ITEMS, 9),
    "item/biofuel_bucket.png": _tile(FORESTRY_ITEMS, 14),
    "item/peat.png": _tile(FORESTRY_ITEMS, 16),
    "item/ash.png": _tile(FORESTRY_ITEMS, 17),
    # Forestry farms, harvesters: six faces from the tiles n..n+5 (the original's top, bottom, left, right, front, back = top, bottom, north, south, west, east).
    "block/logger_top.png": _tile(FORESTRY_BLOCKS, 48),
    "block/logger_bottom.png": _tile(FORESTRY_BLOCKS, 49),
    "block/logger_north.png": _tile(FORESTRY_BLOCKS, 50),
    "block/logger_south.png": _tile(FORESTRY_BLOCKS, 51),
    "block/logger_west.png": _tile(FORESTRY_BLOCKS, 52),
    "block/logger_east.png": _tile(FORESTRY_BLOCKS, 53),
    "block/combine_top.png": _tile(FORESTRY_BLOCKS, 32),
    "block/combine_bottom.png": _tile(FORESTRY_BLOCKS, 33),
    "block/combine_north.png": _tile(FORESTRY_BLOCKS, 34),
    "block/combine_south.png": _tile(FORESTRY_BLOCKS, 35),
    "block/combine_west.png": _tile(FORESTRY_BLOCKS, 36),
    "block/combine_east.png": _tile(FORESTRY_BLOCKS, 37),
    "block/pumpkin_harvester_top.png": _tile(FORESTRY_BLOCKS, 80),
    "block/pumpkin_harvester_bottom.png": _tile(FORESTRY_BLOCKS, 81),
    "block/pumpkin_harvester_north.png": _tile(FORESTRY_BLOCKS, 82),
    "block/pumpkin_harvester_south.png": _tile(FORESTRY_BLOCKS, 83),
    "block/pumpkin_harvester_west.png": _tile(FORESTRY_BLOCKS, 84),
    "block/pumpkin_harvester_east.png": _tile(FORESTRY_BLOCKS, 85),
    "block/turbary_top.png": _tile(FORESTRY_BLOCKS, 16),
    "block/turbary_bottom.png": _tile(FORESTRY_BLOCKS, 17),
    "block/turbary_north.png": _tile(FORESTRY_BLOCKS, 18),
    "block/turbary_south.png": _tile(FORESTRY_BLOCKS, 19),
    "block/turbary_west.png": _tile(FORESTRY_BLOCKS, 20),
    "block/turbary_east.png": _tile(FORESTRY_BLOCKS, 21),
    "block/cacti_harvester_top.png": _tile(FORESTRY_BLOCKS, 112),
    "block/cacti_harvester_bottom.png": _tile(FORESTRY_BLOCKS, 113),
    "block/cacti_harvester_north.png": _tile(FORESTRY_BLOCKS, 114),
    "block/cacti_harvester_south.png": _tile(FORESTRY_BLOCKS, 115),
    "block/cacti_harvester_west.png": _tile(FORESTRY_BLOCKS, 116),
    "block/cacti_harvester_east.png": _tile(FORESTRY_BLOCKS, 117),
    "block/mushroom_picker_top.png": _tile(FORESTRY_BLOCKS, 128),
    "block/mushroom_picker_bottom.png": _tile(FORESTRY_BLOCKS, 129),
    "block/mushroom_picker_north.png": _tile(FORESTRY_BLOCKS, 130),
    "block/mushroom_picker_south.png": _tile(FORESTRY_BLOCKS, 131),
    "block/mushroom_picker_west.png": _tile(FORESTRY_BLOCKS, 132),
    "block/mushroom_picker_east.png": _tile(FORESTRY_BLOCKS, 133),
    "block/sugar_cane_harvester_top.png": _tile(FORESTRY_BLOCKS, 144),
    "block/sugar_cane_harvester_bottom.png": _tile(FORESTRY_BLOCKS, 145),
    "block/sugar_cane_harvester_north.png": _tile(FORESTRY_BLOCKS, 146),
    "block/sugar_cane_harvester_south.png": _tile(FORESTRY_BLOCKS, 147),
    "block/sugar_cane_harvester_west.png": _tile(FORESTRY_BLOCKS, 148),
    "block/sugar_cane_harvester_east.png": _tile(FORESTRY_BLOCKS, 149),
    "block/infernal_combine_top.png": _tile(FORESTRY_BLOCKS, 160),
    "block/infernal_combine_bottom.png": _tile(FORESTRY_BLOCKS, 161),
    "block/infernal_combine_north.png": _tile(FORESTRY_BLOCKS, 162),
    "block/infernal_combine_south.png": _tile(FORESTRY_BLOCKS, 163),
    "block/infernal_combine_west.png": _tile(FORESTRY_BLOCKS, 164),
    "block/infernal_combine_east.png": _tile(FORESTRY_BLOCKS, 165),
    "block/rubber_harvester_top.png": _tile(FORESTRY_BLOCKS, 64),
    "block/rubber_harvester_bottom.png": _tile(FORESTRY_BLOCKS, 65),
    "block/rubber_harvester_north.png": _tile(FORESTRY_BLOCKS, 66),
    "block/rubber_harvester_south.png": _tile(FORESTRY_BLOCKS, 67),
    "block/rubber_harvester_west.png": _tile(FORESTRY_BLOCKS, 68),
    "block/rubber_harvester_east.png": _tile(FORESTRY_BLOCKS, 69),
    # Forestry farms: humus (BlockSoil) and the three germlings (BlockFirSapling.getSprite).
    "block/humus.png": _tile(FORESTRY_BLOCKS, 1),
    "block/sapling_germling.png": _tile(FORESTRY_BLOCKS, 15),
    "block/rubber_germling.png": _tile(FORESTRY_BLOCKS, 63),
    "block/mushroom_germling.png": _tile(FORESTRY_BLOCKS, 29),
    # Forestry farms: catalyst and the two charges (ConfigureItems, ItemMisc).
    "item/catalyst.png": _tile(FORESTRY_ITEMS, 54),
    "item/iodine_charge.png": _tile(FORESTRY_ITEMS, 40),
    "item/dissipation_charge.png": _tile(FORESTRY_ITEMS, 80),
    # Forestry farms: planter skins and mill parts (PackagesCultivation, RenderMill).
    "block/arboretum_base.png": _whole(FORESTRY, "gfx/blocks/arboretum_base.png"),
    "block/arboretum_ceiling.png": _whole(FORESTRY, "gfx/blocks/arboretum_ceiling.png"),
    "block/arboretum_terrarium.png": _whole(FORESTRY, "gfx/blocks/arboretum_terrarium.png"),
    "block/arboretum_showcase.png": _whole(FORESTRY, "gfx/blocks/arboretum_showcase.png"),
    "block/forestry_farm_base.png": _whole(FORESTRY, "gfx/blocks/farm_base.png"),
    "block/forestry_farm_ceiling.png": _whole(FORESTRY, "gfx/blocks/farm_ceiling.png"),
    "block/forestry_farm_terrarium.png": _whole(FORESTRY, "gfx/blocks/farm_terrarium.png"),
    "block/forestry_farm_showcase.png": _whole(FORESTRY, "gfx/blocks/farm_showcase.png"),
    "block/pumpkin_farm_base.png": _whole(FORESTRY, "gfx/blocks/pumpkinfarm_base.png"),
    "block/pumpkin_farm_ceiling.png": _whole(FORESTRY, "gfx/blocks/pumpkinfarm_ceiling.png"),
    "block/pumpkin_farm_terrarium.png": _whole(FORESTRY, "gfx/blocks/pumpkinfarm_terrarium.png"),
    "block/pumpkin_farm_showcase.png": _whole(FORESTRY, "gfx/blocks/pumpkinfarm_showcase.png"),
    "block/peat_bog_base.png": _whole(FORESTRY, "gfx/blocks/peatbog_base.png"),
    "block/peat_bog_ceiling.png": _whole(FORESTRY, "gfx/blocks/peatbog_ceiling.png"),
    "block/peat_bog_terrarium.png": _whole(FORESTRY, "gfx/blocks/peatbog_terrarium.png"),
    "block/peat_bog_showcase.png": _whole(FORESTRY, "gfx/blocks/peatbog_showcase.png"),
    "block/mushroom_farm_base.png": _whole(FORESTRY, "gfx/blocks/mushroomfarm_base.png"),
    "block/mushroom_farm_ceiling.png": _whole(FORESTRY, "gfx/blocks/mushroomfarm_ceiling.png"),
    "block/mushroom_farm_terrarium.png": _whole(FORESTRY, "gfx/blocks/mushroomfarm_terrarium.png"),
    "block/mushroom_farm_showcase.png": _whole(FORESTRY, "gfx/blocks/mushroomfarm_showcase.png"),
    "block/netherwart_farm_base.png": _whole(FORESTRY, "gfx/blocks/netherfarm_base.png"),
    "block/netherwart_farm_ceiling.png": _whole(FORESTRY, "gfx/blocks/netherfarm_ceiling.png"),
    "block/netherwart_farm_terrarium.png": _whole(FORESTRY, "gfx/blocks/netherfarm_terrarium.png"),
    "block/netherwart_farm_showcase.png": _whole(FORESTRY, "gfx/blocks/netherfarm_showcase.png"),
    "block/rubber_plantation_base.png": _whole(FORESTRY, "gfx/blocks/plantation_base.png"),
    "block/rubber_plantation_ceiling.png": _whole(FORESTRY, "gfx/blocks/plantation_ceiling.png"),
    "block/rubber_plantation_terrarium.png": _whole(FORESTRY, "gfx/blocks/plantation_terrarium.png"),
    "block/rubber_plantation_showcase.png": _whole(FORESTRY, "gfx/blocks/plantation_showcase.png"),
    "block/forester_pedestal.png": _whole(FORESTRY, "gfx/blocks/forester_pedestal.png"),
    "block/forester_extension.png": _whole(FORESTRY, "gfx/blocks/forester_extension.png"),
    "block/forester_blade1.png": _whole(FORESTRY, "gfx/blocks/forester_blade1.png"),
    "block/forester_blade2.png": _whole(FORESTRY, "gfx/blocks/forester_blade2.png"),
    "block/forester_column_0.png": _whole(FORESTRY, "gfx/blocks/forester_column_0.png"),
    "block/forester_column_1.png": _whole(FORESTRY, "gfx/blocks/forester_column_1.png"),
    "block/forester_column_2.png": _whole(FORESTRY, "gfx/blocks/forester_column_2.png"),
    "block/forester_column_3.png": _whole(FORESTRY, "gfx/blocks/forester_column_3.png"),
    "block/forester_column_4.png": _whole(FORESTRY, "gfx/blocks/forester_column_4.png"),
    "block/forester_column_5.png": _whole(FORESTRY, "gfx/blocks/forester_column_5.png"),
    "block/forester_column_6.png": _whole(FORESTRY, "gfx/blocks/forester_column_6.png"),
    "block/forester_column_7.png": _whole(FORESTRY, "gfx/blocks/forester_column_7.png"),
    "block/rainmaker_pedestal.png": _whole(FORESTRY, "gfx/blocks/rainmaker_pedestal.png"),
    "block/rainmaker_extension.png": _whole(FORESTRY, "gfx/blocks/rainmaker_extension.png"),
    "block/rainmaker_blade1.png": _whole(FORESTRY, "gfx/blocks/rainmaker_blade1.png"),
    "block/rainmaker_blade2.png": _whole(FORESTRY, "gfx/blocks/rainmaker_blade2.png"),
    "block/rainmaker_column_0.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_0.png"),
    "block/rainmaker_column_1.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_1.png"),
    "block/rainmaker_column_2.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_2.png"),
    "block/rainmaker_column_3.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_3.png"),
    "block/rainmaker_column_4.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_4.png"),
    "block/rainmaker_column_5.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_5.png"),
    "block/rainmaker_column_6.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_6.png"),
    "block/rainmaker_column_7.png": _whole(FORESTRY, "gfx/blocks/rainmaker_column_7.png"),
    "block/forestry_treetap_pedestal.png": _whole(FORESTRY, "gfx/blocks/treetap_pedestal.png"),
    "block/forestry_treetap_extension.png": _whole(FORESTRY, "gfx/blocks/treetap_extension.png"),
    "block/forestry_treetap_blade1.png": _whole(FORESTRY, "gfx/blocks/treetap_blade1.png"),
    "block/forestry_treetap_blade2.png": _whole(FORESTRY, "gfx/blocks/treetap_blade2.png"),
    "block/forestry_treetap_column_0.png": _whole(FORESTRY, "gfx/blocks/treetap_column_0.png"),
    "block/forestry_treetap_column_1.png": _whole(FORESTRY, "gfx/blocks/treetap_column_1.png"),
    "block/forestry_treetap_column_2.png": _whole(FORESTRY, "gfx/blocks/treetap_column_2.png"),
    "block/forestry_treetap_column_3.png": _whole(FORESTRY, "gfx/blocks/treetap_column_3.png"),
    "block/forestry_treetap_column_4.png": _whole(FORESTRY, "gfx/blocks/treetap_column_4.png"),
    "block/forestry_treetap_column_5.png": _whole(FORESTRY, "gfx/blocks/treetap_column_5.png"),
    "block/forestry_treetap_column_6.png": _whole(FORESTRY, "gfx/blocks/treetap_column_6.png"),
    "block/forestry_treetap_column_7.png": _whole(FORESTRY, "gfx/blocks/treetap_column_7.png"),
    "item/copper_gear.png": _tile(FORESTRY_ITEMS, 18),
    "item/compost.png": _tile(FORESTRY_ITEMS, 19),
    "item/tin_gear.png": _tile(FORESTRY_ITEMS, 38),
    "item/bituminous_peat.png": _tile(FORESTRY_ITEMS, 59),
    # Forestry fluids: the item-atlas tiles the biofuel and biomass liquids name.
    "block/biofuel_still.png": _tile(FORESTRY_ITEMS, 12),
    "block/biofuel_flow.png": _tile(FORESTRY_ITEMS, 12),
    "block/biomass_still.png": _tile(FORESTRY_ITEMS, 13),
    "block/biomass_flow.png": _tile(FORESTRY_ITEMS, 13),
    # Forestry engines (TileEngine renderers): base, piston and extension per kind; bronze burns biofuel, copper peat, tin is electrical.
    "block/biogas_engine_base.png": _whole(FORESTRY, "gfx/blocks/engine_bronze_base.png"),
    "block/biogas_engine_piston.png": _whole(FORESTRY, "gfx/blocks/engine_bronze_piston.png"),
    "block/biogas_engine_extension.png": _whole(FORESTRY, "gfx/blocks/engine_bronze_extension.png"),
    "block/peat_fired_engine_base.png": _whole(FORESTRY, "gfx/blocks/engine_copper_base.png"),
    "block/peat_fired_engine_piston.png": _whole(FORESTRY, "gfx/blocks/engine_copper_piston.png"),
    "block/peat_fired_engine_extension.png": _whole(FORESTRY, "gfx/blocks/engine_copper_extension.png"),
    "block/electrical_engine_base.png": _whole(FORESTRY, "gfx/blocks/engine_tin_base.png"),
    "block/electrical_engine_piston.png": _whole(FORESTRY, "gfx/blocks/engine_tin_piston.png"),
    "block/electrical_engine_extension.png": _whole(FORESTRY, "gfx/blocks/engine_tin_extension.png"),
    # Engine trunk by heat stage.
    "block/forestry_engine_trunk_low.png": _whole(FORESTRY, "gfx/blocks/engine_trunk_low.png"),
    "block/forestry_engine_trunk_medium.png": _whole(FORESTRY, "gfx/blocks/engine_trunk_medium.png"),
    "block/forestry_engine_trunk_high.png": _whole(FORESTRY, "gfx/blocks/engine_trunk_high.png"),
    "block/forestry_engine_trunk_highest.png": _whole(FORESTRY, "gfx/blocks/engine_trunk_highest.png"),
    # Bio generator: base, resource tank by fill level, product tank.
    "block/bio_generator_base.png": _whole(FORESTRY, "gfx/blocks/generator_base.png"),
    "block/bio_generator_tank_empty.png": _whole(FORESTRY, "gfx/blocks/generator_tank_resource_empty.png"),
    "block/bio_generator_tank_low.png": _whole(FORESTRY, "gfx/blocks/generator_tank_resource_low.png"),
    "block/bio_generator_tank_medium.png": _whole(FORESTRY, "gfx/blocks/generator_tank_resource_medium.png"),
    "block/bio_generator_tank_high.png": _whole(FORESTRY, "gfx/blocks/generator_tank_resource_high.png"),
    "block/bio_generator_tank_maximum.png": _whole(FORESTRY, "gfx/blocks/generator_tank_resource_maximum.png"),
    "block/bio_generator_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/generator_tank_product_empty.png"),
    # Forestry screens.
    "gui/container/peat_fired_engine.png": _whole(FORESTRY, "gfx/gui/peatengine.png"),
    "gui/container/biogas_engine.png": _whole(FORESTRY, "gfx/gui/bioengine.png"),
    "gui/container/bio_generator.png": _whole(FORESTRY, "gfx/gui/generator.png"),
    # Forestry liquids: the item-atlas tiles of seed oil, apple juice, honey, mead and milk.
    "block/seed_oil_still.png": _tile(FORESTRY_ITEMS, 74),
    "block/seed_oil_flow.png": _tile(FORESTRY_ITEMS, 74),
    "block/apple_juice_still.png": _tile(FORESTRY_ITEMS, 75),
    "block/apple_juice_flow.png": _tile(FORESTRY_ITEMS, 75),
    "block/honey_still.png": _tile(FORESTRY_ITEMS, 76),
    "block/honey_flow.png": _tile(FORESTRY_ITEMS, 76),
    "block/mead_still.png": _tile(FORESTRY_ITEMS, 77),
    "block/mead_flow.png": _tile(FORESTRY_ITEMS, 77),
    "block/milk_still.png": _tile(FORESTRY_ITEMS, 15),
    "block/milk_flow.png": _tile(FORESTRY_ITEMS, 15),
    # Forestry cans and capsules (liquids sheet): empty, then filled; wax has no lava, refractory has it.
    "item/forestry_can.png": _tile(FORESTRY_LIQUIDS, 0),
    "item/wax_capsule.png": _tile(FORESTRY_LIQUIDS, 1),
    "item/refractory_capsule.png": _tile(FORESTRY_LIQUIDS, 7),
    "item/forestry_can_water.png": _tile(FORESTRY_LIQUIDS, 16),
    "item/forestry_can_biomass.png": _tile(FORESTRY_LIQUIDS, 32),
    "item/forestry_can_biofuel.png": _tile(FORESTRY_LIQUIDS, 48),
    "item/forestry_can_oil.png": _tile(FORESTRY_LIQUIDS, 96),
    "item/forestry_can_fuel.png": _tile(FORESTRY_LIQUIDS, 112),
    "item/forestry_can_lava.png": _tile(FORESTRY_LIQUIDS, 128),
    "item/forestry_can_seed_oil.png": _tile(FORESTRY_LIQUIDS, 144),
    "item/forestry_can_honey.png": _tile(FORESTRY_LIQUIDS, 160),
    "item/forestry_can_juice.png": _tile(FORESTRY_LIQUIDS, 176),
    "item/wax_capsule_water.png": _tile(FORESTRY_LIQUIDS, 17),
    "item/wax_capsule_biomass.png": _tile(FORESTRY_LIQUIDS, 33),
    "item/wax_capsule_biofuel.png": _tile(FORESTRY_LIQUIDS, 49),
    "item/wax_capsule_oil.png": _tile(FORESTRY_LIQUIDS, 97),
    "item/wax_capsule_fuel.png": _tile(FORESTRY_LIQUIDS, 113),
    "item/wax_capsule_seed_oil.png": _tile(FORESTRY_LIQUIDS, 145),
    "item/wax_capsule_honey.png": _tile(FORESTRY_LIQUIDS, 161),
    "item/wax_capsule_juice.png": _tile(FORESTRY_LIQUIDS, 177),
    "item/refractory_capsule_water.png": _tile(FORESTRY_LIQUIDS, 23),
    "item/refractory_capsule_biomass.png": _tile(FORESTRY_LIQUIDS, 39),
    "item/refractory_capsule_biofuel.png": _tile(FORESTRY_LIQUIDS, 55),
    "item/refractory_capsule_oil.png": _tile(FORESTRY_LIQUIDS, 103),
    "item/refractory_capsule_fuel.png": _tile(FORESTRY_LIQUIDS, 119),
    "item/refractory_capsule_lava.png": _tile(FORESTRY_LIQUIDS, 135),
    "item/refractory_capsule_seed_oil.png": _tile(FORESTRY_LIQUIDS, 151),
    "item/refractory_capsule_honey.png": _tile(FORESTRY_LIQUIDS, 167),
    "item/refractory_capsule_juice.png": _tile(FORESTRY_LIQUIDS, 183),
    # Forestry machines (whole sheets, as the bio generator): base and the tank sheets that exist in the archive.
    "block/fermenter_base.png": _whole(FORESTRY, "gfx/blocks/fermenter_base.png"),
    "block/fermenter_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_resource_empty.png"),
    "block/fermenter_tank_resource_low.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_resource_low.png"),
    "block/fermenter_tank_resource_medium.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_resource_medium.png"),
    "block/fermenter_tank_resource_high.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_resource_high.png"),
    "block/fermenter_tank_resource_maximum.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_resource_maximum.png"),
    "block/fermenter_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_product_empty.png"),
    "block/fermenter_tank_product_low.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_product_low.png"),
    "block/fermenter_tank_product_medium.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_product_medium.png"),
    "block/fermenter_tank_product_high.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_product_high.png"),
    "block/fermenter_tank_product_maximum.png": _whole(FORESTRY, "gfx/blocks/fermenter_tank_product_maximum.png"),
    "block/still_base.png": _whole(FORESTRY, "gfx/blocks/still_base.png"),
    "block/still_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/still_tank_resource_empty.png"),
    "block/still_tank_resource_low.png": _whole(FORESTRY, "gfx/blocks/still_tank_resource_low.png"),
    "block/still_tank_resource_medium.png": _whole(FORESTRY, "gfx/blocks/still_tank_resource_medium.png"),
    "block/still_tank_resource_high.png": _whole(FORESTRY, "gfx/blocks/still_tank_resource_high.png"),
    "block/still_tank_resource_maximum.png": _whole(FORESTRY, "gfx/blocks/still_tank_resource_maximum.png"),
    "block/still_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/still_tank_product_empty.png"),
    "block/still_tank_product_low.png": _whole(FORESTRY, "gfx/blocks/still_tank_product_low.png"),
    "block/still_tank_product_medium.png": _whole(FORESTRY, "gfx/blocks/still_tank_product_medium.png"),
    "block/still_tank_product_high.png": _whole(FORESTRY, "gfx/blocks/still_tank_product_high.png"),
    "block/still_tank_product_maximum.png": _whole(FORESTRY, "gfx/blocks/still_tank_product_maximum.png"),
    # bottler: no sheet in the archive for tank_product_low, tank_product_medium, tank_product_high, tank_product_maximum.
    "block/bottler_base.png": _whole(FORESTRY, "gfx/blocks/bottler_base.png"),
    "block/bottler_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/bottler_tank_resource_empty.png"),
    "block/bottler_tank_resource_low.png": _whole(FORESTRY, "gfx/blocks/bottler_tank_resource_low.png"),
    "block/bottler_tank_resource_medium.png": _whole(FORESTRY, "gfx/blocks/bottler_tank_resource_medium.png"),
    "block/bottler_tank_resource_high.png": _whole(FORESTRY, "gfx/blocks/bottler_tank_resource_high.png"),
    "block/bottler_tank_resource_maximum.png": _whole(FORESTRY, "gfx/blocks/bottler_tank_resource_maximum.png"),
    "block/bottler_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/bottler_tank_product_empty.png"),
    # rain_tank: no sheet in the archive for tank_product_low, tank_product_medium, tank_product_high, tank_product_maximum.
    "block/rain_tank_base.png": _whole(FORESTRY, "gfx/blocks/raintank_base.png"),
    "block/rain_tank_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/raintank_tank_resource_empty.png"),
    "block/rain_tank_tank_resource_low.png": _whole(FORESTRY, "gfx/blocks/raintank_tank_resource_low.png"),
    "block/rain_tank_tank_resource_medium.png": _whole(FORESTRY, "gfx/blocks/raintank_tank_resource_medium.png"),
    "block/rain_tank_tank_resource_high.png": _whole(FORESTRY, "gfx/blocks/raintank_tank_resource_high.png"),
    "block/rain_tank_tank_resource_maximum.png": _whole(FORESTRY, "gfx/blocks/raintank_tank_resource_maximum.png"),
    "block/rain_tank_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/raintank_tank_product_empty.png"),
    # carpenter: no sheet in the archive for tank_product_low, tank_product_medium, tank_product_high, tank_product_maximum.
    "block/carpenter_base.png": _whole(FORESTRY, "gfx/blocks/carpenter_base.png"),
    "block/carpenter_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/carpenter_tank_resource_empty.png"),
    "block/carpenter_tank_resource_low.png": _whole(FORESTRY, "gfx/blocks/carpenter_tank_resource_low.png"),
    "block/carpenter_tank_resource_medium.png": _whole(FORESTRY, "gfx/blocks/carpenter_tank_resource_medium.png"),
    "block/carpenter_tank_resource_high.png": _whole(FORESTRY, "gfx/blocks/carpenter_tank_resource_high.png"),
    "block/carpenter_tank_resource_maximum.png": _whole(FORESTRY, "gfx/blocks/carpenter_tank_resource_maximum.png"),
    "block/carpenter_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/carpenter_tank_product_empty.png"),
    # moistener: no sheet in the archive for tank_product_low, tank_product_medium, tank_product_high, tank_product_maximum.
    "block/moistener_base.png": _whole(FORESTRY, "gfx/blocks/moistener_base.png"),
    "block/moistener_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/moistener_tank_resource_empty.png"),
    "block/moistener_tank_resource_low.png": _whole(FORESTRY, "gfx/blocks/moistener_tank_resource_low.png"),
    "block/moistener_tank_resource_medium.png": _whole(FORESTRY, "gfx/blocks/moistener_tank_resource_medium.png"),
    "block/moistener_tank_resource_high.png": _whole(FORESTRY, "gfx/blocks/moistener_tank_resource_high.png"),
    "block/moistener_tank_resource_maximum.png": _whole(FORESTRY, "gfx/blocks/moistener_tank_resource_maximum.png"),
    "block/moistener_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/moistener_tank_product_empty.png"),
    # forestry_centrifuge: no sheet in the archive for tank_resource_low, tank_resource_medium, tank_resource_high, tank_resource_maximum, tank_product_low, tank_product_medium, tank_product_high, tank_product_maximum.
    "block/forestry_centrifuge_base.png": _whole(FORESTRY, "gfx/blocks/centrifuge_base.png"),
    "block/forestry_centrifuge_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/centrifuge_tank_resource_empty.png"),
    "block/forestry_centrifuge_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/centrifuge_tank_product_empty.png"),
    # squeezer: no sheet in the archive for tank_resource_low, tank_resource_medium, tank_resource_high, tank_resource_maximum.
    "block/squeezer_base.png": _whole(FORESTRY, "gfx/blocks/squeezer_base.png"),
    "block/squeezer_tank_resource_empty.png": _whole(FORESTRY, "gfx/blocks/squeezer_tank_resource_empty.png"),
    "block/squeezer_tank_product_empty.png": _whole(FORESTRY, "gfx/blocks/squeezer_tank_product_empty.png"),
    "block/squeezer_tank_product_low.png": _whole(FORESTRY, "gfx/blocks/squeezer_tank_product_low.png"),
    "block/squeezer_tank_product_medium.png": _whole(FORESTRY, "gfx/blocks/squeezer_tank_product_medium.png"),
    "block/squeezer_tank_product_high.png": _whole(FORESTRY, "gfx/blocks/squeezer_tank_product_high.png"),
    "block/squeezer_tank_product_maximum.png": _whole(FORESTRY, "gfx/blocks/squeezer_tank_product_maximum.png"),
    # Forestry machine screens and the error icons (16 x 16 tiles, the screen picks one).
    "gui/container/forestry_factory/fermenter.png": _whole(FORESTRY, "gfx/gui/fermenter.png"),
    "gui/container/forestry_factory/still.png": _whole(FORESTRY, "gfx/gui/still.png"),
    "gui/container/forestry_factory/bottler.png": _whole(FORESTRY, "gfx/gui/bottler.png"),
    "gui/container/forestry_factory/rain_tank.png": _whole(FORESTRY, "gfx/gui/raintank.png"),
    "gui/container/forestry_factory/carpenter.png": _whole(FORESTRY, "gfx/gui/carpenter.png"),
    "gui/container/forestry_factory/moistener.png": _whole(FORESTRY, "gfx/gui/moistener.png"),
    "gui/container/forestry_factory/forestry_centrifuge.png": _whole(FORESTRY, "gfx/gui/centrifuge.png"),
    "gui/container/forestry_factory/squeezer.png": _whole(FORESTRY, "gfx/gui/squeezer.png"),
    "gui/container/forestry_factory/errors.png": _whole(FORESTRY, "gfx/gui/errors.png"),
    # Forestry farm screens.
    "gui/container/forestry_factory/arboretum.png": _whole(FORESTRY, "gfx/gui/arboretum.png"),
    "gui/container/forestry_factory/forestry_farm.png": _whole(FORESTRY, "gfx/gui/farm.png"),
    "gui/container/forestry_factory/pumpkin_farm.png": _whole(FORESTRY, "gfx/gui/pumpkinfarm.png"),
    "gui/container/forestry_factory/peat_bog.png": _whole(FORESTRY, "gfx/gui/peatbog.png"),
    "gui/container/forestry_factory/mushroom_farm.png": _whole(FORESTRY, "gfx/gui/mushroomfarm.png"),
    "gui/container/forestry_factory/netherwart_farm.png": _whole(FORESTRY, "gfx/gui/netherfarm.png"),
    "gui/container/forestry_factory/rubber_plantation.png": _whole(FORESTRY, "gfx/gui/plantation.png"),
    "gui/container/forestry_factory/forester.png": _whole(FORESTRY, "gfx/gui/forester.png"),
    # Forestry plain items: the tile each one names in ConfigureItems.
    "item/mulch.png": _tile(FORESTRY_ITEMS, 34),
    "item/mouldy_wheat.png": _tile(FORESTRY_ITEMS, 35),
    "item/decaying_wheat.png": _tile(FORESTRY_ITEMS, 36),
    "item/hardened_machine.png": _tile(FORESTRY_ITEMS, 39),
    "item/impregnated_stick.png": _tile(FORESTRY_ITEMS, 25),
    "item/wood_pulp.png": _tile(FORESTRY_ITEMS, 33),
    # Ender chest (TileEnderChestRenderer): the chest skin, the button colours and the pearl's map.
    "entity/ender_chest/chest.png": _whole(ENDER_STORAGE, _ES + "EnderChest.png"),
    "entity/ender_chest/buttons.png": _whole(ENDER_STORAGE, _ES + "buttons.png"),
    "entity/ender_chest/pearl.png": _whole(ENDER_STORAGE, _ES + "hedronmap.png"),
    # Ender pouch (ItemEnderPouch): closed and open bag, then one tile per button and colour (row b, column colour).
    "item/ender_pouch/closed.png": _tile(ENDER_POUCH, 0),
    "item/ender_pouch/open.png": _tile(ENDER_POUCH, 1),
    # RedPower ores (RedPowerWorld setSprite calls): ruby, sapphire, silver, tungsten, nikolite (emerald, tin and copper ore are not cut).
    "block/ruby_ore.png": _tile(RP_WORLD_BLOCKS, 32),
    "block/sapphire_ore.png": _tile(RP_WORLD_BLOCKS, 34),
    "block/silver_ore.png": _tile(RP_WORLD_BLOCKS, 35),
    "block/tungsten_ore.png": _tile(RP_WORLD_BLOCKS, 38),
    "block/nikolite_ore.png": _tile(RP_WORLD_BLOCKS, 39),
    # RedPower stone: marble, basalt, marble brick, basalt cobblestone, basalt brick.
    "block/marble.png": _tile(RP_WORLD_BLOCKS, 16),
    "block/basalt.png": _tile(RP_WORLD_BLOCKS, 17),
    "block/marble_brick.png": _tile(RP_WORLD_BLOCKS, 18),
    "block/basalt_cobblestone.png": _tile(RP_WORLD_BLOCKS, 19),
    "block/basalt_brick.png": _tile(RP_WORLD_BLOCKS, 20),
    # RedPower gem blocks, flax growth stages, the flax base and top, and the indigo flower.
    "block/ruby_block.png": _tile(RP_WORLD_BLOCKS, 80),
    "block/sapphire_block.png": _tile(RP_WORLD_BLOCKS, 82),
    "block/flax_stage0.png": _tile(RP_WORLD_BLOCKS, 64),
    "block/flax_stage1.png": _tile(RP_WORLD_BLOCKS, 65),
    "block/flax_stage2.png": _tile(RP_WORLD_BLOCKS, 66),
    "block/flax_stage3.png": _tile(RP_WORLD_BLOCKS, 67),
    "block/flax_bottom.png": _tile(RP_WORLD_BLOCKS, 68),
    "block/flax_top.png": _tile(RP_WORLD_BLOCKS, 69),
    "block/indigo_flower.png": _tile(RP_WORLD_ITEMS, 1),
    # RedPower athame (row 7, column 0) and the flax seeds (RedPowerWorld setSprite calls).
    "item/athame.png": _tile(RP_WORLD_ITEMS, 7 * 16),
    "item/flax_seeds.png": _tile(RP_WORLD_ITEMS, 3),
}
# Gem tools (RedPowerWorld): swords row 2, shovels 3, pickaxes 4, axes 5, hoes 6; column 0 ruby, 1 emerald, 2 sapphire.
for _row, _tool in ((2, "sword"), (3, "shovel"), (4, "pickaxe"), (5, "axe"), (6, "hoe")):
    for _column, _gem in enumerate(("ruby", "emerald", "sapphire")):
        SPRITES[f"item/{_gem}_{_tool}.png"] = _tile(RP_WORLD_ITEMS, _row * 16 + _column)
# Sickles (RedPowerWorld): row 1, columns 0 to 7.
for _column, _material in enumerate(("wooden", "stone", "iron", "diamond", "golden", "ruby", "emerald", "sapphire")):
    SPRITES[f"item/{_material}_sickle.png"] = _tile(RP_WORLD_ITEMS, 16 + _column)
# RedPower base items (RedPowerBase addItem indices): gems, nikolite, alloys, silicon, wires, nuggets, indigo dye, tools.
for _name, _index in (
    ("ruby", 48), ("sapphire", 50), ("nikolite", 54),
    ("red_alloy_ingot", 64), ("blue_alloy_ingot", 65), ("brass_ingot", 66),
    ("silicon_boule", 67), ("silicon_wafer", 68), ("blue_doped_wafer", 69), ("red_doped_wafer", 70),
    ("tinplate", 71), ("fine_copper_wire", 72), ("fine_iron_wire", 73),
    ("silver_nugget", 161), ("tin_nugget", 162), ("indigo_dye", 80),
    ("diamond_drawplate", 27), ("wool_card", 28), ("paint_brush", 22), ("paint_can", 23),
):
    SPRITES[f"item/{_name}.png"] = _tile(RP_BASE_ITEMS, _index)
# Lumar, paint cans and paint brushes by colour (ENDER_COLOURS order): lumar from 32, cans from 96, brushes from 112.
for _colour, _name in enumerate(ENDER_COLOURS):
    SPRITES[f"item/{_name}_lumar.png"] = _tile(RP_BASE_ITEMS, 32 + _colour)
    SPRITES[f"item/{_name}_paint_can.png"] = _tile(RP_BASE_ITEMS, 96 + _colour)
    SPRITES[f"item/{_name}_paint_brush.png"] = _tile(RP_BASE_ITEMS, 112 + _colour)
# Alloy furnace (RenderAlloyFurnace): 19 on top and bottom, 17 or 18 on the front (idle or burning), 16 elsewhere; its screen is a whole file.
SPRITES["block/alloy_furnace_side.png"] = _tile(RP_BASE_BLOCKS, 16)
SPRITES["block/alloy_furnace_front.png"] = _tile(RP_BASE_BLOCKS, 17)
SPRITES["block/alloy_furnace_front_lit.png"] = _tile(RP_BASE_BLOCKS, 18)
SPRITES["block/alloy_furnace_top.png"] = _tile(RP_BASE_BLOCKS, 19)
SPRITES["gui/container/alloy_furnace.png"] = _whole(RP_CORE, "eloraam/base/afurnacegui.png")
for _button in range(1, 4):
    for _colour, _name in enumerate(ENDER_COLOURS):
        SPRITES[f"item/ender_pouch/button_{_button}_{_name}.png"] = _tile(ENDER_POUCH, _button * 16 + _colour)


# Logistics Pipes: pipe faces, arm textures, tools, modules, gate statements, screens.
_LOGISTICS_PIPE_FACES = {
    "basic_logistics_pipe": "logisticspipe",
    "request_logistics_pipe": "logisticspiperequester",
    "provider_logistics_pipe": "logisticspipeprovider",
    "crafting_logistics_pipe": "logisticspipecrafter",
    "satellite_logistics_pipe": "logisticspipesatellite",
    "supplier_logistics_pipe": "logisticspipesupplier",
    "builder_supplier_logistics_pipe": "logisticspipebuildersupplier",
    "liquid_supplier_logistics_pipe": "logisticspipeliquidsupplier",
    "logistics_chassis_mk1": "logisticspipechassi1",
    "logistics_chassis_mk2": "logisticspipechassi2",
    "logistics_chassis_mk3": "logisticspipechassi3",
    "logistics_chassis_mk4": "logisticspipechassi4",
    "logistics_chassis_mk5": "logisticspipechassi5",
    "logistics_pipe_routed": "logisticspiperouted",
    "logistics_pipe_not_routed": "logisticspipenotrouted",
    "logistics_chassis_routed": "logisticspipechassirouted",
    "logistics_chassis_not_routed": "logisticspipechassinotrouted",
    "logistics_chassis_direction": "logisticspipechassidirection",
}
for _name, _source in _LOGISTICS_PIPE_FACES.items():
    SPRITES[f"block/{_name}.png"] = _whole(LOGISTICS, _LP + _source + ".png")

_LOGISTICS_ITEM_TILES = {
    "logistics_network_monitor": 0,
    "logistics_remote_orderer": 1,
    "logistics_module_blank": 32,
    "logistics_module_item_sink": 33,
    "logistics_module_passive_supplier": 34,
    "logistics_module_extractor": 35,
    "logistics_module_polymorphic_item_sink": 36,
    "logistics_module_quick_sort": 37,
    "logistics_module_terminus": 38,
    "logistics_module_extractor_mk2": 51,
    "logistics_module_provider": 80,
}
for _name, _index in _LOGISTICS_ITEM_TILES.items():
    SPRITES[f"item/{_name}.png"] = _tile(LOGISTICS_ITEMS, _index)
SPRITES["gui/gate/trigger_logistics_supplier_failed.png"] = _tile(LOGISTICS_TRIGGERS, 0)
SPRITES["gui/gate/action_logistics_disable_pipe.png"] = _tile(LOGISTICS_TRIGGERS, 16)

_LOGISTICS_SCREENS = {
    "logistics_crafting": _LP + "crafting.png",
    "logistics_stock": _LP + "suppliergui.png",
    "logistics_satellite": _LP + "satellitegui.png",
    "logistics_chassis_mk1": _LP_PIPES + "gui/pipechassi1.png",
    "logistics_chassis_mk2": _LP_PIPES + "gui/pipechassi2.png",
    "logistics_chassis_mk3": _LP_PIPES + "gui/pipechassi3.png",
    "logistics_chassis_mk4": _LP_PIPES + "gui/pipechassi4.png",
    "logistics_chassis_mk5": _LP_PIPES + "gui/pipechassi8.png",
    "logistics_item_sink": _LP_PIPES + "modules/gui/GuiItemSink.png",
    "logistics_extractor": _LP_PIPES + "modules/gui/GuiExtractor.png",
}
for _name, _entry in _LOGISTICS_SCREENS.items():
    SPRITES[f"gui/container/{_name}.png"] = _whole(LOGISTICS, _entry)

# Portal Gun: the rim drawn over the view through a linked portal (Portal_TileEntityPortalRenderer).
SPRITES["entity/portalgun/portal_rim_top.png"] = _tile(PORTALGUN_BLOCKS, 3)
SPRITES["entity/portalgun/portal_rim_bottom.png"] = _tile(PORTALGUN_BLOCKS, 4)

# Equivalent Exchange 2: the alchemical chest's skin (TileAlchChestRenderer draws the game's chest model with it).
SPRITES["entity/ee2/alchemical_chest.png"] = ("EE2ClientV1.4.6.7.jar", "ee/art/sprites/alchchest.png", CHEST_SKIN)


# ---------------------------------------------------------------- sprites of the tables

def _gen_simple():
    """tools/gen-simple.py as a module (its name is not importable), leaving no bytecode behind."""
    sys.dont_write_bytecode = True
    spec = importlib.util.spec_from_file_location("gen_simple", ROOT / "tools/gen-simple.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def _chest_skin(rows):
    """tools/import-original-textures.py's 1.2.5 -> 26.4 chest skin conversion."""
    sys.dont_write_bytecode = True
    spec = importlib.util.spec_from_file_location("import_original", ROOT / "tools/import-original-textures.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.chest_skin(rows)


def _unique(pairs):
    """A JSON object as a dict; a name given twice would silently lose the first."""
    out = {}
    for name, value in pairs:
        if name in out:
            raise ValueError(f"'{name}' is given twice")
        out[name] = value
    return out


def _source(where, source):
    """(archive, entry) of a sprite's "from"."""
    if isinstance(source, list):
        return tuple(source)
    value = globals().get(source)
    if not (isinstance(value, tuple) and len(value) == 2 and all(isinstance(one, str) for one in value)):
        raise ValueError(f"{where}: unknown source {source}: not an (archive, entry) constant of tools/cut-sprites.py")
    return value


class Layers(tuple):
    """The spec of a "layers" row: the indexes of the tiles composited in order."""


def _lists(generator, where, table, key):
    """The checked "tiles" or "layers" rows of a plain map: each tile is checked as the "tile" row it would be alone."""
    out = []
    for path, sprite in table.items():
        tiles = sprite[key]
        if not isinstance(tiles, list) or len(tiles) < 2:
            raise ValueError(f"{path}: {key} must be a list of two tiles or more")
        rest = {field: value for field, value in sprite.items() if field != key}
        for tile in tiles:
            generator.sprites_of(where, {"sprites": {path: {**rest, "tile": tile}}})
        out.append((path, sprite))
    return out


def _plain_map(generator, where, table):
    """The checked sprites of a file of sprites/: [(path under the textures folder, sprite)]."""
    if table == {}:
        return []
    if not isinstance(table, dict):
        return generator.sprites_of(where, {"sprites": table})
    strips = {path: sprite for path, sprite in table.items() if isinstance(sprite, dict) and "tiles" in sprite}
    layers = {path: sprite for path, sprite in table.items()
              if isinstance(sprite, dict) and "layers" in sprite and path not in strips}
    others = {path: sprite for path, sprite in table.items() if path not in strips and path not in layers}
    found = list(generator.sprites_of(where, {"sprites": others})) if others else []
    return found + _lists(generator, where, strips, "tiles") + _lists(generator, where, layers, "layers")


def _spec(sprite):
    """What Sources.sprite cuts for a sprite: WHOLE, a tile index, a tuple of indexes for a strip, or Layers."""
    if "whole" in sprite:
        return WHOLE
    if "layers" in sprite:
        return Layers(sprite["layers"])
    return tuple(sprite["tiles"]) if "tiles" in sprite else sprite["tile"]


def add_tables(sprites, folder=TABLES_DIR):
    """Adds to `sprites` the rows of <folder>/*.json (generator tables) and <folder>/sprites/*.json (plain maps).

    A JSON file of <folder> with no "rows" is some other tool's and is skipped. Raises ValueError on a bad row.
    """
    generator = _gen_simple()
    owner = dict.fromkeys(sprites, "SPRITES of tools/cut-sprites.py")
    for file in sorted(folder.glob("*.json")) + sorted(folder.glob("sprites/*.json")):
        name = file.relative_to(folder.parent).as_posix()
        try:
            table = json.loads(file.read_text(encoding="utf-8"), object_pairs_hook=_unique)
            if file.parent.name == "sprites":
                found = _plain_map(generator, name, table)
            elif isinstance(table, dict) and "rows" in table:
                rows = generator.expand(table)[0]["rows"]
                found = [one for row in rows for one in generator.sprites_of(f"row {row['id']}", row)]
            else:
                continue
        except (ValueError, KeyError, TypeError, generator.TableError) as error:
            raise ValueError(f"{name}: {error}") from error
        for path, sprite in found:
            if path in owner:
                raise ValueError(f"{path} is given twice: in {owner[path]} and in {name}")
            owner[path] = name
            sprites[path] = (*_source(f"{name}: {path}", sprite["from"]), _spec(sprite))


# ---------------------------------------------------------------- PNG reading

_SIGNATURE = b"\x89PNG\r\n\x1a\n"
_CHANNELS = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}


def _paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    return b if pb <= pc else c


def decode(data, name):
    """(width, height, rows of RGBA tuples) of an 8-bit, non-interlaced PNG."""
    if data[:8] != _SIGNATURE:
        raise ValueError(f"{name}: not a PNG")
    pos = 8
    idat = bytearray()
    palette = []
    alpha = b""
    header = None
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b"IHDR":
            header = struct.unpack(">IIBBBBB", body)
        elif kind == b"PLTE":
            palette = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif kind == b"tRNS":
            alpha = body
        elif kind == b"IDAT":
            idat += body
        elif kind == b"IEND":
            break
    width, height, depth, colour, _, _, interlace = header
    if depth != 8 or interlace != 0 or colour not in _CHANNELS:
        raise ValueError(f"{name}: unsupported PNG (depth {depth}, colour type {colour}, interlace {interlace})")
    channels = _CHANNELS[colour]
    stride = width * channels
    raw = zlib.decompress(bytes(idat))
    previous = bytearray(stride)
    rows = []
    for y in range(height):
        start = y * (stride + 1)
        kind = raw[start]
        line = bytearray(raw[start + 1:start + 1 + stride])
        for x in range(stride):
            left = line[x - channels] if x >= channels else 0
            up = previous[x]
            corner = previous[x - channels] if x >= channels else 0
            if kind == 1:
                line[x] = (line[x] + left) & 0xFF
            elif kind == 2:
                line[x] = (line[x] + up) & 0xFF
            elif kind == 3:
                line[x] = (line[x] + ((left + up) >> 1)) & 0xFF
            elif kind == 4:
                line[x] = (line[x] + _paeth(left, up, corner)) & 0xFF
            elif kind != 0:
                raise ValueError(f"{name}: bad filter type {kind}")
        previous = line
        row = []
        for x in range(width):
            p = line[x * channels:(x + 1) * channels]
            if colour == 6:
                row.append(tuple(p))
            elif colour == 2:
                row.append((p[0], p[1], p[2], 255))
            elif colour == 4:
                row.append((p[0], p[0], p[0], p[1]))
            elif colour == 0:
                row.append((p[0], p[0], p[0], 255))
            else:
                r, g, b = palette[p[0]]
                row.append((r, g, b, alpha[p[0]] if p[0] < len(alpha) else 255))
        rows.append(row)
    return width, height, rows


# ---------------------------------------------------------------- PNG writing

def _chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)


def encode(rows):
    """8-bit RGBA PNG of rows of RGBA tuples, no filter, zlib level 9."""
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for pixel in row:
            raw += bytes(pixel)
    header = struct.pack(">IIBBBBB", len(rows[0]), len(rows), 8, 6, 0, 0, 0)
    return _SIGNATURE + _chunk(b"IHDR", header) + _chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + _chunk(b"IEND", b"")


# ---------------------------------------------------------------- cutting

class Sources:
    """Reads the entries of archives and loose mod folders once; decodes each atlas once."""

    def __init__(self, reference):
        self.mods = Path(reference) / "original/mods"
        self.archives = {}
        self.entries = {}
        self.atlases = {}

    def entry(self, archive, entry):
        key = (archive, entry)
        if key not in self.entries:
            source = self.mods / archive
            if source.is_dir():
                self.entries[key] = (source / entry).read_bytes()
            else:
                if archive not in self.archives:
                    self.archives[archive] = zipfile.ZipFile(source)
                self.entries[key] = self.archives[archive].read(entry)
        return self.entries[key]

    def tile(self, archive, entry, index):
        """The rows of pixels of one tile."""
        key = (archive, entry)
        if key not in self.atlases:
            self.atlases[key] = decode(self.entry(archive, entry), f"{archive}!{entry}")
        width, height, rows = self.atlases[key]
        size = width // 16
        if width != height or width % 16 or not 0 <= index < 256:
            raise ValueError(f"{entry}: tile {index} outside a 16 x 16 grid of {width} x {height}")
        x0 = (index % 16) * size
        y0 = (index // 16) * size
        return [row[x0:x0 + size] for row in rows[y0:y0 + size]]

    def layered(self, archive, entry, indexes):
        """The tiles of one sheet composited in order: an opaque pixel covers the ones below, a transparent one shows them."""
        out = [list(row) for row in self.tile(archive, entry, indexes[0])]
        for index in indexes[1:]:
            for y, row in enumerate(self.tile(archive, entry, index)):
                for x, pixel in enumerate(row):
                    if pixel[3] not in (0, 255):
                        raise ValueError(f"{entry}: tile {index} has a half transparent pixel, a layer cannot hold it")
                    if pixel[3]:
                        out[y][x] = pixel
        return out

    def sprite(self, archive, entry, spec):
        if spec == CHEST_SKIN:
            return encode(_chest_skin(decode(self.entry(archive, entry), f"{archive}!{entry}")[2]))
        if spec == WHOLE:
            return self.entry(archive, entry)
        if isinstance(spec, Layers):
            return encode(self.layered(archive, entry, spec))
        tiles = spec if isinstance(spec, tuple) else (spec,)
        return encode([row for tile in tiles for row in self.tile(archive, entry, tile)])


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="compare with the committed files instead of writing")
    parser.add_argument("--reference", default=str(DEFAULT_REFERENCE), help="folder holding original/mods/")
    args = parser.parse_args(argv)

    try:
        add_tables(SPRITES)
    except ValueError as error:
        print(f"cut-sprites: nothing done. {error}", file=sys.stderr)
        return 2

    sources = Sources(args.reference)
    if not sources.mods.is_dir():
        print(f"no archives folder: {sources.mods}", file=sys.stderr)
        return 2

    stale = []
    for relative, (archive, entry, spec) in SPRITES.items():
        data = sources.sprite(archive, entry, spec)
        path = TEXTURES_DIR / relative
        if args.check:
            if not path.is_file() or path.read_bytes() != data:
                stale.append(relative)
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.is_file() or path.read_bytes() != data:
            path.write_bytes(data)
            print(f"wrote {path.relative_to(ROOT)}")

    if args.check:
        for relative in stale:
            print(f"differs: {relative}", file=sys.stderr)
        if stale:
            print("run: python3 -I tools/cut-sprites.py --reference <dir>", file=sys.stderr)
            return 1
        print(f"sprites OK: {len(SPRITES)}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

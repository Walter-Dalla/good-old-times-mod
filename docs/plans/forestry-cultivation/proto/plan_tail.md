Dependencies: wave 1 has no dependency (`shell` and `assets` create the empty area files and the sprites; the four `r…` lanes are pure rules, each with its spec doc). Wave 2: `soil` needs `rsoil`, `harvest` needs `rharvest`, both need `shell` and `assets`; `rgeom` needs nothing but runs here (wave 1 is full). Wave 3: `planters` needs `rplanter`, `soil` (germlings, holy tag), `harvest` (`FarmOutput`, the harvester list) and `rgeom`; `mills` needs `rmill`, `soil` (`FarmGrowth`) and `rgeom`. Wave 4: `client` needs `planters`, `mills` and `rgeom`; `closing` needs `planters`, `mills`, `harvest`, `soil`. Lanes of one wave own disjoint files (`plan_lint.sh`); a spec doc is owned by its rule lane and appended to (May touch) by the world lane of a later wave.

Acceptance at the tip: every command was run at master 19659eb7 on 2026-12-14 with `acceptance.py PLAN.md`: all red, none is a refactor (each starts with a file or text test that fails before the item, so no Gradle task ran).

## Names

Texts are ours (the original names are the starting point; nothing else of its texts is used). Keys: `block.good-old-times.<id>` for blocks (the item of a block uses the block's key), `item.good-old-times.<id>` for the three items, the tag key as written. Compared by equality in the lanes' data tests.

| Id | en_us | pt_br |
|---|---|---|
| `humus` | Humus | Húmus |
| `sapling_germling` | Farm Sapling | Muda de Fazenda |
| `mushroom_germling` | Farm Mushroom | Cogumelo de Fazenda |
| `rubber_germling` | Farm Rubber Tree Sapling | Muda de Seringueira de Fazenda |
| `arboretum` | Arboretum | Arboreto |
| `forestry_farm` | Farm | Fazenda |
| `pumpkin_farm` | Pumpkin Farm | Fazenda de Abóboras |
| `peat_bog` | Peat Bog | Fazenda de Turfa |
| `mushroom_farm` | Mushroom Farm | Fazenda de Cogumelos |
| `netherwart_farm` | Nether Wart Farm | Fazenda de Fungo do Nether |
| `rubber_plantation` | Rubber Plantation | Plantação de Seringueiras |
| `logger` | Logger | Lenhador |
| `combine` | Combine | Colheitadeira |
| `pumpkin_harvester` | Pumpkin Harvester | Colhedor de Abóboras |
| `turbary` | Turbary | Turfeira |
| `cacti_harvester` | Cacti Harvester | Colhedor de Cactos |
| `mushroom_picker` | Mushroom Picker | Colhedor de Cogumelos |
| `sugar_cane_harvester` | Sugar Cane Harvester | Colhedor de Cana-de-Açúcar |
| `infernal_combine` | Infernal Combine | Colheitadeira Infernal |
| `rubber_harvester` | Rubber Harvester | Colhedor de Borracha |
| `forester` | Forester | Silvicultor |
| `rainmaker` | Rainmaker | Fazedor de Chuva |
| `forestry_treetap` | Treetap Mill | Moinho de Seiva |
| `catalyst` | Catalyst | Catalisador |
| `iodine_charge` | Iodine Charge | Carga de Iodo |
| `dissipation_charge` | Dissipation Charge | Carga de Dissipação |
| `tag.item.good-old-times.planters` | Planters | Plantadores |

No `c:` tag is created by this run. The block tag `good-old-times:planter_holy` has no name key (no screen shows a block tag).

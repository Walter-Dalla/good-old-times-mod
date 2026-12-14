# storage-music: EnderStorage 1.1.1 and MusicBox 1.2.5v1 · 2026-12-13
Request: "Execução 30 `storage-music` do docs/PLANO-MESTRE.md: EnderStorage e MusicBox inteiros, cada mod em raias próprias. Pendências: pending/P-011-enderstorage.md e pending/P-014-musicbox.md." Enriched: two whole mods in their own packages (`com.goodoldtimes.enderstorage`, `com.goodoldtimes.musicbox`), whose four entry points already exist as empty stubs. EnderStorage = a 27-slot inventory per colour combination shared world-wide (saved data), a chest with three dye buttons and an animated lid, a pouch, 33 recipes, the original sprites and a block-entity and item renderer. MusicBox = a creative-only block that plays a jukebox song on a rising redstone edge, with a slotless screen to choose it and the three original audio files added to the game's songs. Pre-planned at `origin/master` f6c9341: union files are described in words; if `master` moved, the orchestrator sends `REFRESH`. Analysis: ANALYSIS.md. API sheet: api.md.
Decisions:
- D1 (owner, 2026-12-13): MusicBox lists the game's disc songs plus the three original files (`stillalive.ogg`, `wantyougone.ogg`, `OOT_Secret.wav` converted to Ogg), with three sound events and three jukebox-song entries; the owner accepts the third-party commercial audio. Recorded in `docs/modpack/musicbox.md`; `docs/modpack/README.md` is protected and its 2026-12-13 rule already covers original sounds, so no lane edits it.
- D2 (owner): MusicBox has no recipe, creative list only. D3 (owner): the chest is named "Ender Chest" / "Baú do Ender".
- Earlier (owner, 2026-12-11 and 2026-12-13): songs chosen by name on the block's screen; original sprites and sounds are reused, code and texts are ours. Earlier (enricher, owner may review): the ender inventory is world-wide; CodeChickenCore is not a separate part.
- Planner's, owner may review: the ender screen is the vanilla three-row chest menu with an empty title (the original drew none), so no menu type or screen of ours; one saved-data file `good-old-times:ender_storage` for all frequencies; the selection outline is the whole block; one music-box stream at a time and the game's jukeboxes untouched; song list sorted by id; names shown for the three original songs are ours; ids `ender_chest`, `ender_pouch`, `music_box`, component `ender_frequency`, recipe type `ender_chest_dye`.
- Not in this plan: EMC rows (the `ee2-transmutation` run is not merged); the closing docs of profile § Closing docs (the rows of `docs/OBJETIVO.md` and `docs/PLANO-MESTRE.md`, a visual-conference pending for both mods like P-015) belong to the close step of the executing session.

| Id | Item | Files (symbol) | Type (internal/contract) | Acceptance (command) |
|---|---|---|---|---|
| storage-music-1 | EnderStorage behaviour spec (ANALYSIS §4 ES-1…ES-11) | `docs/modpack/enderstorage.md` | internal | in `es-rules.md` |
| storage-music-2 | Frequency packing (§4 Shared vocabulary) | `EnderFrequency`, `EnderFrequencyTest` | contract | in `es-rules.md` |
| storage-music-3 | Dye-button geometry (§4 ES-6) | `EnderButtons`, `EnderButtonsTest` | internal | in `es-rules.md` |
| storage-music-4 | Lid rule (§4 ES-7) | `EnderLid`, `EnderLidTest` | internal | in `es-rules.md` |
| storage-music-5 | MusicBox behaviour spec (§4 MB-1…MB-5, D1) | `docs/modpack/musicbox.md` | internal | in `mb-core.md` |
| storage-music-6 | Redstone edge and list cycling (§4 MB-2, MB-4) | `MusicBoxRule`, `MusicBoxRuleTest` | internal | in `mb-core.md` |
| storage-music-7 | Music box block, entity, data, ids (§4 MB-1, MB-2) | `MusicBox`, `MusicBoxBlock`, `MusicBoxBlockEntity`, `MusicBoxData`, `MusicBoxDataTest`, `docs/modpack/ids.md`, lang | contract | in `mb-core.md` |
| storage-music-8 | Payloads, play on the edge, song choice on the server (§4 MB-3, MB-4) | `MusicBoxPayloads`, `MusicBoxBlockEntity`, `MusicBoxGameTests` | contract | in `mb-core.md` |
| storage-music-9 | Shared storage (§4 ES-1, ES-2) | `EnderStorageState`, `EnderInventory` | contract | in `es-chest.md` |
| storage-music-10 | Chest block, entity, item, component, data, ids (§4 ES-3, ES-4, ES-5) | `EnderStorage`, `EnderChestBlock`, `EnderChestBlockEntity`, `EnderStorageData`, `EnderStorageDataTest`, `docs/modpack/ids.md`, lang | contract | in `es-chest.md` |
| storage-music-11 | Lid, open count, unbreakable while open (§4 ES-2, ES-4, ES-7) | `EnderChestBlockEntity`, `EnderChestBlock.getDestroyProgress` | internal | in `es-chest.md` |
| storage-music-12 | Dye buttons (§4 ES-6) | `EnderChestBlock.useItemOn` | internal | in `es-chest.md` |
| storage-music-13 | Chest as the inventory for hoppers and pipes (§4 ES-9) | `EnderChestBlockEntity` (`Container`) | internal | in `es-chest.md` |
| storage-music-14 | The three original songs (D1) | `tools/import-musicbox-sounds.py`, `sounds/musicbox/`, `sounds.json`, `jukebox_song/`, `MusicBoxSounds`, `MusicBoxSoundsDataTest`, `Ic2SoundsDataTest` | contract | in `mb-client.md` |
| storage-music-15 | One music-box stream on the client (§4 MB-3, MB-5) | `MusicBoxPlayer`, `MusicBoxClient` | internal | in `mb-client.md` |
| storage-music-16 | Song screen (§4 MB-4) | `MusicBoxScreen`, `MusicBoxClient` | internal | in `mb-client.md` |
| storage-music-17 | Ender pouch (§4 ES-8) | `EnderPouchItem`, `EnderChestBlock.useItemOn`, `EnderStorage`, `docs/modpack/ids.md`, lang | contract | in `es-items.md` |
| storage-music-18 | Open-state message (§4 ES-8) | `EnderOpenPayload`, `EnderStorage.register` | contract | in `es-items.md` |
| storage-music-19 | Recolouring recipe type (§4 ES-10) | `EnderChestDyeRecipe`, `docs/modpack/ids.md` | contract | in `es-items.md` |
| storage-music-20 | 33 recipes as data (§4 ES-10) | `EnderStorageData`, `EnderStorageDataTest` | internal | in `es-items.md` |
| storage-music-21 | Import the original sprites (§3 Textures) | `tools/import-enderstorage-textures.py`, `textures/entity/ender_chest/`, `textures/item/ender_pouch/`, `EnderStorageTexturesTest` | internal | in `es-render.md` |
| storage-music-22 | Render geometry (§4 ES-11) | `EnderChestGeometry`, `EnderChestGeometryTest` | internal | in `es-render.md` |
| storage-music-23 | Chest renderer (§4 ES-11) | `EnderChestRenderer`, `EnderStorageClient` | internal | in `es-render.md` |
| storage-music-24 | Chest item drawn as the chest (§4 ES-11) | `EnderChestItemRenderer`, `EnderStorageData`, `EnderStorageModelsDataTest` | internal | in `es-models.md` |
| storage-music-25 | Open frequencies on the client, two pouch properties (§4 ES-8) | `EnderOpenFrequencies`, `EnderPouchModelProperties`, `EnderStorageClient` | internal | in `es-models.md` |
| storage-music-26 | Pouch item model (§4 ES-8) | `EnderStorageData`, `EnderStorageModelsDataTest`, `docs/modpack/ids.md` | internal | in `es-models.md` |

The Acceptance commands are in the lane files (one per item, under its heading); `acceptance.py <lane>.md <worktree>` runs them. All 26 were run at f6c9341 on 2026-12-13: every one exits non-zero (red), none is a refactor.

| Wave | Lane | Items | Port | Files (lines) | Kind | Estimate |
|---|---|---|---|---|---|---|
| W1 | es-rules | storage-music-1…4 | — | 7 new | structural | ~1.5 h |
| W1 | mb-core | storage-music-5…8 | — | 11 (ids.md 659, 3 stubs, 7 new) | structural | ~2 h |
| W2 | es-chest | storage-music-9…13 | — | 9 (ids.md 659, 3 stubs, 5 new) | structural | ~3 h |
| W2 | mb-client | storage-music-14…16 | — | 10 + 2 may touch (sounds.json 186, Ic2SoundsDataTest 269) | structural | ~1.5 h |
| W3 | es-items | storage-music-17…20 | — | 9 (3 new) | structural | ~2.5 h |
| W3 | es-render | storage-music-21…23 | — | 8 paths (53 PNG, 1 stub, 5 new) | structural | ~2.5 h |
| W4 | es-models | storage-music-24…26 | — | 6 (4 new) | structural | ~2 h |

Dependencies: `es-chest` needs `es-rules`; `mb-client` needs `mb-core`; `es-items` and `es-render` need `es-chest`; `es-models` needs both W3 lanes. The two mods share no file but the union ones and `docs/modpack/ids.md` (one owning lane per wave: `mb-core` in W1, `es-chest` in W2, `es-items` in W3; `mb-client` and `es-models` append one sentence each to their own mod's section). No lane is mechanical: the only data-only work (sprite and sound import) sits beside structural items of the same files.

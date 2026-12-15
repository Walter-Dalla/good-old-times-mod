
# Notes (planner, 2026-12-14)
- No `Level.getTimeOfDay` in 26.4: the sky angles are environment attributes. Server side: `level.environmentAttributes().getDimensionValue(EnvironmentAttributes.SUN_ANGLE)` (degrees; `MOON_ANGLE` likewise); the client draws `SkyRenderState.moonAngle`. Clock in a gametest: `docs/fabric-delta/26.4.md` line 133 (`level.clockManager().moveToTimeMarker(...)`, `ClockTimeMarkers`).
- `ServerEntityLevelChangeEvents` is the 26.4 name of the dimension-change events (`ServerEntityWorldChangeEvents` is ABSENT).
- `ModelLayerRegistry` is the Fabric class for entity model layers (`EntityModelLayerRegistry` is ABSENT).
- `Entity.fallDistance` is a public `double` field; `resetFallDistance()` clears it.
- An entity type with no renderer breaks a client that meets it: wave W2 registers `NoopRenderer::new` for each new type, wave W3 replaces it.
- Patterns already in `src/` (read them instead of looking the API up): entity type registration `PortalGun.PORTAL_PROJECTILE`; synced entity data and a simple entity renderer `PortalProjectileEntity`, `PortalProjectileRenderer`, `MiningLaserEntity`; payloads both ways `PortalGunActions`; keys `PortalGunInput`; block entity renderer `PortalRenderer`; armour without wear `Ic2Armor`; drawing an item model from a renderer: the classes of `src/client` that use `ItemModelResolver`; smelting and shapeless recipes in datagen: `SimpleCookingRecipeBuilder`, `ShapelessRecipeBuilder` users under `src/client/java/com/goodoldtimes/client/datagen/`.
- Jukebox song data shape: read `data/minecraft/jukebox_song/cat.json` from the game jar.

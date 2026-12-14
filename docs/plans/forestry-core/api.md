# API sheet · forestry-core · Minecraft 26.4 / Fabric (checked with scripts/mc-api.sh on 2026-12-13)
Only what the lanes call and `src/` does not use yet. Everything else has a use in `src/` to copy from (table at the end). Re-run `scripts/mc-api.sh show <Class> <regex>` if a signature here fails to compile.

## net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage
`InventoryStorage` is ABSENT in 26.4: this is its name now.
- `public static ContainerStorage of(net.minecraft.world.Container, net.minecraft.core.Direction)` (direction may be null for an unsided view)
- `public abstract List<SingleSlotStorage<ItemVariant>> getSlots()`
- `public default SingleSlotStorage<ItemVariant> getSlot(int)`

## net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
Class already used (`RefineryMenu`: `withConstant`); the slot-bound form is new here.
- `public static ContainerItemContext ofSingleSlot(SingleSlotStorage<ItemVariant>)`
- `public static ContainerItemContext withConstant(ItemStack)`
- `public static ContainerItemContext forPlayerInteraction(Player, InteractionHand)`

## net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
- `public static <T> long move(Storage<T> from, Storage<T> to, Predicate<T> filter, long maxAmount, TransactionContext transaction)`
- `public static <T> ResourceAmount<T> findExtractableContent(Storage<T>, TransactionContext)`
- `public static <T> ResourceAmount<T> findExtractableContent(Storage<T>, Predicate<T>, TransactionContext)`

## net.minecraft.core.particles.DustParticleOptions
- `public DustParticleOptions(int color, float scale)` (use in `src/main/java/com/goodoldtimes/ic2/TeslaBlockEntity.java`)

## net.minecraft.world.item.component.CookingFuel
- `public CookingFuel(ResolvableInt, ResolvableFloat)`; furnace fuel is this item component, there is no fuel registry event (`FuelValue*` classes: no match). Use: `Ic2Resources.RUBBER_SAPLING_ITEM`.

## net.minecraft.world.level.levelgen.placement.HeightRangePlacement
- `public static HeightRangePlacement uniform(VerticalAnchor, VerticalAnchor)` (use: the tin placed feature in `CoreData`)

## Already in src (copy the use, do not write from memory)
| Need | Where |
|---|---|
| Loot by block state (`LootItemBlockStatePropertyCondition` is ABSENT: `MatchBlock.blockMatches(blocks, block, StatePropertiesPredicate.Builder.properties().hasProperty(...))`) | `src/client/java/com/goodoldtimes/client/datagen/Ic2ResourcesData.java` |
| Random ticks (`.randomTicks()` on the properties, `protected void randomTick(BlockState, ServerLevel, BlockPos, RandomSource)`) | `src/main/java/com/goodoldtimes/ic2/Ic2Resources.java`, `FoamBlock.java` |
| Smelting recipe (`SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory, CookingBookCategory, result, xp, ticks)`) | `src/client/java/com/goodoldtimes/client/datagen/CoreData.java` |
| Ore feature, placed feature, biome modifier through the queues | `CoreData.java` (tin), `Ic2ResourcesData.worldgen()` |
| Redstone signal (`level.hasNeighborSignal(pos)`) | `src/main/java/com/goodoldtimes/buildcraft/EngineBlockEntity.java` |
| Fluid tank with snapshots, `FluidStorage.SIDED`, bucket interaction | `EngineBlockEntity.java`, `BuildCraftEnergy.java`, `RefineryBlock.java` |
| Non-placeable fluid, bucket, `FluidStorage.ITEM` both ways | `src/main/java/com/goodoldtimes/buildcraft/BuildCraftFluids.java` |
| Item lookup per face | `src/main/java/com/goodoldtimes/buildcraft/BuildCraftFactory.java` |
| EU sink / source, emit and its return | `src/main/java/com/goodoldtimes/ic2/ElectricMachineBlockEntity.java`, `GeneratorBlockEntity.java` |
| Renderer and screen registration, fluid sprite of a fluid never in the world | `src/client/java/com/goodoldtimes/client/buildcraft/BuildCraftClient.java` |

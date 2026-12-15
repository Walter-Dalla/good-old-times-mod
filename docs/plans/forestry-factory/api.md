# API sheet — forestry-factory

Read this first; call `/home/walter/good-old-times/scripts/mc-api.sh show <Class> [regex]` only for what it lacks. Signatures below were printed by `mc-api.sh` on 2026-12-14 (Minecraft 26.4). Part A: classes with no use in `src/` yet. Part B: classes this run calls that are already used in `src/`, with the line to copy.

# Part A: first use in this run

## net.minecraft.world.level.Level
```
public boolean isRaining();
public boolean isThundering();
public boolean isRainingAt(net.minecraft.core.BlockPos);
public net.minecraft.world.level.biome.Biome$Precipitation precipitationAt(net.minecraft.core.BlockPos);
```
`isRaining()` is already used (Part B); `precipitationAt` (the kind of precipitation at a block: none, rain or snow) is new.

## net.minecraft.world.level.biome.Biome
```
public boolean hasPrecipitation();
public net.minecraft.world.level.biome.Biome$Precipitation getPrecipitationAt(net.minecraft.core.BlockPos, int);
public boolean coldEnoughToSnow(net.minecraft.core.BlockPos, int);
public boolean warmEnoughToRain(net.minecraft.core.BlockPos, int);
public float getBaseTemperature();
```
The `int` is the sea level. Reached through `level.getBiome(pos).value()` (LevelReader: `getBiome(int, int, int)` and the `BlockPos` form, returning `Holder<Biome>`).

## net.minecraft.world.level.BlockAndLightGetter
```
public default int getBrightness(net.minecraft.world.level.LightLayer, net.minecraft.core.BlockPos);
public default int getRawBrightness(net.minecraft.core.BlockPos, int);
public default boolean canSeeSky(net.minecraft.core.BlockPos);
```
The 1.2.5 light the moistener reads (the larger of block light and darkened sky light) is `LevelReader.getMaxLocalRawBrightness(BlockPos)` today (Part B).

## net.minecraft.world.item.crafting.RecipeMap
```
public <I extends RecipeInput, T extends Recipe<I>> java.util.Collection<RecipeHolder<T>> byType(RecipeType<T>);
public <I extends RecipeInput, T extends Recipe<I>> java.util.stream.Stream<RecipeHolder<T>> getRecipesFor(RecipeType<T>, I, net.minecraft.world.level.Level);
public java.util.Collection<RecipeHolder<?>> values();
```
## net.minecraft.world.item.crafting.RecipeManager
```
public <I extends RecipeInput, T extends Recipe<I>> java.util.Optional<RecipeHolder<T>> getRecipeFor(RecipeType<T>, I, net.minecraft.world.level.Level);
public <I extends RecipeInput, T extends Recipe<I>> java.util.Optional<RecipeHolder<T>> getRecipeFor(RecipeType<T>, I, net.minecraft.world.level.Level, RecipeHolder<T>);
public java.util.Collection<RecipeHolder<?>> getRecipes();
```
Server side only, through `serverLevel.recipeAccess()` (Part B). A machine that needs "the first by recipe id" sorts what `getRecipes()`/`byType` returns by `RecipeHolder.id()`; the loop to copy is `src/main/java/com/goodoldtimes/buildcraft/AssemblyTableBlockEntity.java:244` (`server.recipeAccess().getRecipes()`, filtered by type).

## net.minecraft.world.item.component.Consumable$Builder
```
public Consumable$Builder consumeSeconds(float);
public Consumable$Builder animation(net.minecraft.world.item.ItemUseAnimation);
public Consumable$Builder sound(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>);
public Consumable$Builder soundAfterConsume(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>);
public Consumable$Builder hasConsumeParticles(boolean);
public Consumable$Builder onConsume(net.minecraft.world.item.consume_effects.ConsumeEffect);
public Consumable build();
```
## net.minecraft.world.item.component.Consumables
```
public static final Consumable DEFAULT_DRINK;
public static Consumable$Builder defaultFood();
public static Consumable$Builder defaultDrink();
```
## net.minecraft.world.food.FoodProperties$Builder
```
public FoodProperties$Builder nutrition(int);
public FoodProperties$Builder saturationModifier(float);
public FoodProperties$Builder alwaysEdible();
public FoodProperties build();
```
## net.minecraft.world.item.Item$Properties
```
public Item$Properties food(net.minecraft.world.food.FoodProperties);
public Item$Properties food(net.minecraft.world.food.FoodProperties, net.minecraft.world.item.component.Consumable);
public Item$Properties usingConvertsTo(net.minecraft.world.item.Item);
public <T> Item$Properties component(net.minecraft.core.component.DataComponentType<T>, T);
```
A drink of 32 ticks is `consumeSeconds(1.6F)`. The original drink leaves nothing behind (the can is gone): no `usingConvertsTo`.

## net.minecraft.world.item.ItemStackTemplate
```
public static final com.mojang.serialization.MapCodec<ItemStackTemplate> MAP_CODEC;
public static final com.mojang.serialization.Codec<ItemStackTemplate> CODEC;
public static final StreamCodec<RegistryFriendlyByteBuf, ItemStackTemplate> STREAM_CODEC;
public ItemStackTemplate(net.minecraft.world.item.Item);
public ItemStackTemplate(net.minecraft.world.item.Item, int);
public net.minecraft.world.item.ItemStack create();
public net.minecraft.core.Holder<net.minecraft.world.item.Item> item();
public int count();
```
Recipe results in a codec (15 uses in `src/`; `AssemblyRecipe` is the nearest).

## net.minecraft.world.item.crafting.Ingredient
```
public static final com.mojang.serialization.Codec<Ingredient> CODEC;
public static final StreamCodec<RegistryFriendlyByteBuf, Ingredient> CONTENTS_STREAM_CODEC;
public static final StreamCodec<RegistryFriendlyByteBuf, java.util.Optional<Ingredient>> OPTIONAL_CONTENTS_STREAM_CODEC;
public boolean test(net.minecraft.world.item.ItemStack);
public static Ingredient of(net.minecraft.world.level.ItemLike...);
```
## net.minecraft.world.item.crafting.ShapedRecipePattern
```
public static final com.mojang.serialization.MapCodec<ShapedRecipePattern> MAP_CODEC;
public static final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipePattern> STREAM_CODEC;
public static ShapedRecipePattern of(java.util.Map<Character, Ingredient>, String...);
public boolean matches(net.minecraft.world.item.crafting.CraftingInput);
public int width();
public int height();
public java.util.List<java.util.Optional<Ingredient>> ingredients();
```
## net.minecraft.world.item.crafting.CraftingInput
```
public static CraftingInput of(int, int, java.util.List<net.minecraft.world.item.ItemStack>);
public static CraftingInput$Positioned ofPositioned(int, int, java.util.List<net.minecraft.world.item.ItemStack>);
public net.minecraft.world.item.ItemStack getItem(int);
public int width();
public int height();
```
## net.minecraft.world.level.block.BucketPickup
```
public abstract net.minecraft.world.item.ItemStack pickupBlock(net.minecraft.world.entity.LivingEntity, net.minecraft.world.level.LevelAccessor, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState);
public abstract java.util.Optional<net.minecraft.sounds.SoundEvent> getPickupSound();
```

# Part B: already in `src/` (copy the use)

| Need | Line to copy |
|---|---|
| rain and biome precipitation | `src/main/java/com/goodoldtimes/ic2/GeneratorBlockEntity.java:295` |
| sky above a block, light at a block | `src/main/java/com/goodoldtimes/ic2/CropBlockEntity.java:459,464` |
| taking a fluid source block from the world | `src/main/java/com/goodoldtimes/ic2/PumpBlockEntity.java` (`BucketPickup`) |
| a drink item | `src/main/java/com/goodoldtimes/ic2/Ic2Brewing.java:82`, `FilledTinCanItem.java:21` |
| crafting-grid match on the server | `src/main/java/com/goodoldtimes/buildcraft/AutoWorkbenchBlockEntity.java:138-139` |
| a shaped pattern inside an own codec | `src/main/java/com/goodoldtimes/ic2/ElectricShapedRecipe.java:27` |
| data recipe type, serializer, registration | `src/main/java/com/goodoldtimes/buildcraft/AssemblyRecipe.java:41-57`, `BuildCraftSilicon.java:77-78` |
| fluid never in the world, its bucket storages, its name | `src/main/java/com/goodoldtimes/forestry/ForestryFluids.java` (`BioFluid`, `storages`) |
| item fluid storages (`FullItemFluidStorage`, `EmptyItemFluidStorage`, `ContainerItemContext`) | `src/main/java/com/goodoldtimes/forestry/ForestryFluids.java`, `BioGeneratorBlockEntity.java:194` |
| tank as a Fabric storage with snapshots, units of 81 droplets | `src/main/java/com/goodoldtimes/forestry/BioGeneratorBlockEntity.java` (`Tank`) |
| MJ receiver over an `MjBuffer`, saving the MJ | `src/main/java/com/goodoldtimes/buildcraft/FactoryMachine.java` (`receiver`, `saveMj`, `loadMj`) |
| menu with `ContainerData`, values above 16 bits in two halves | `src/main/java/com/goodoldtimes/forestry/BioGeneratorMenu.java:47-91` |
| block entity renderer with whole 64 x 32 sheets | `src/client/java/com/goodoldtimes/client/forestry/BioGeneratorRenderer.java` |
| screen gauge with a fluid sprite | `src/client/java/com/goodoldtimes/client/forestry/BiogasEngineScreen.java:80` |
| fluid model on the client | `src/client/java/com/goodoldtimes/client/forestry/ForestryClient.java:58` |
| renderer and screen registration | `src/client/java/com/goodoldtimes/client/forestry/ForestryClient.java:35` |
| save and load of a block entity, update tag | `docs/fabric-delta/26.4.md` (ValueInput/ValueOutput), `BioGeneratorBlockEntity.java` |

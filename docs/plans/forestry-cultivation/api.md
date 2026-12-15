# API sheet — forestry-cultivation

Signatures read with `scripts/mc-api.sh show <Class> [regex]` on 2026-12-14 (Minecraft 26.4, BASE 19659eb7), filtered to the members the lanes call. Only classes **not yet used in `src/`** (or used for other members) are here; devs read this first and call `/home/walter/good-old-times/scripts/mc-api.sh` only for what it lacks. `ABSENT` = the class does not exist in 26.4.

## Facts that differ from model memory
- `ConfiguredFeature`: **ABSENT**. A feature is a `Feature` with `place(WorldGenLevel, ChunkGenerator, RandomSource, BlockPos)`; registry keys are `ResourceKey<Feature>` (`TreeFeatures.OAK`). In-repo example of a feature class: `src/main/java/com/goodoldtimes/ic2/RubberTreeFeature.java:34-50`. The trees of this run are never world generation: they are placed by plain code on a `ServerLevel` (no registry entry).
- `ServerLevel.setWeatherParameters`: **not found** (`mc-api.sh show ServerLevel 'setWeather'` prints nothing). Weather is the `WeatherData` saved data of the level: `ServerLevel.getWeatherData()`.
- Bonemeal methods take a fourth/fifth argument `BonemealSource` (`INTERACTION`, `MOB`).
- Plants extend `VegetationBlock` (there is no `BushBlock`); farmland is `FarmlandBlock`.
- A redstone-style dust of any colour is `new DustParticleOptions(int rgb, float scale)`, type `ParticleTypes.DUST`.

## In-repo neighbours to copy (already on master, read with CodeGraph)
- MJ receiver store: `com.goodoldtimes.buildcraft.energy.MjBuffer` (`tick(long, Runnable)` runs the work when `stored >= minActivation`, `use(min, max, doUse)`, `receive`, `stored`/`setStored`) — `src/main/java/com/goodoldtimes/buildcraft/energy/MjBuffer.java:29,109,153,172,190`.
- MJ lookup registration: `BuildCraftEnergy.MJ.registerForBlockEntity((be, side) -> …, TYPE)` — `src/main/java/com/goodoldtimes/forestry/ForestryGenerator.java:56`.
- Block lying in the world with entity, not a full cube, any pickaxe: `ForestryGenerator.generatorProperties()` — `src/main/java/com/goodoldtimes/forestry/ForestryGenerator.java:64-71`; registration `CoreBlocks.register(id, factory, properties, CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY)` — same file `:35`.
- Pushing a stack into a neighbour pipe or inventory through `ItemStorage.SIDED.find` + `Transaction`: `src/main/java/com/goodoldtimes/buildcraft/FactoryMachine.java:150-200` (a pipe is `instanceof GenericPipeBlock`).
- Random-tick block with an integer property and a pure rule: `BogEarthBlock`/`BogEarthRule` — `src/main/java/com/goodoldtimes/forestry/BogEarthBlock.java:18-44`.
- Rubber wood states (`RESIN` = none/natural/wet/dry, `FACING`): `src/main/java/com/goodoldtimes/ic2/RubberWoodBlock.java:29-58`; rubber sapling, leaves, sticky resin, treetap: `src/main/java/com/goodoldtimes/ic2/Ic2Resources.java:57-110`.
- Menu opened with extra data (the kind of the block): the extended menu types in `src/main/java/com/goodoldtimes/buildcraft/BuildCraftBlueprints.java`.

## WeatherData
```
public final class net.minecraft.world.level.saveddata.WeatherData extends net.minecraft.world.level.saveddata.SavedData {
  public static final com.mojang.serialization.Codec<net.minecraft.world.level.saveddata.WeatherData> CODEC;
  public static final net.minecraft.world.level.saveddata.SavedDataType<net.minecraft.world.level.saveddata.WeatherData> TYPE;
  public net.minecraft.world.level.saveddata.WeatherData();
  public net.minecraft.world.level.saveddata.WeatherData(int, int, int, boolean, boolean);
  public int getClearWeatherTime();
  public void setClearWeatherTime(int);
  public boolean isThundering();
  public void setThundering(boolean);
  public int getThunderTime();
  public void setThunderTime(int);
  public boolean isRaining();
  public void setRaining(boolean);
  public int getRainTime();
  public void setRainTime(int);
}
```
## ServerLevel
```
  public void resetWeatherCycle();
  public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, double, double, double, int, double, double, double, double);
  public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, double, double, double, int, double, double, double, double, double, double);
  public net.minecraft.world.level.saveddata.WeatherData getWeatherData();
```
## Level
```
  public void playSound(net.minecraft.world.entity.Entity, net.minecraft.core.BlockPos, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource, float, float);
  public void setRainLevel(float);
  public boolean isThundering();
  public boolean isRaining();
  public boolean isRainingAt(net.minecraft.core.BlockPos);
```
## DustParticleOptions
```
public class net.minecraft.core.particles.DustParticleOptions extends net.minecraft.core.particles.ScalableParticleOptionsBase {
  public static final int REDSTONE_PARTICLE_COLOR;
  public static final net.minecraft.core.particles.DustParticleOptions REDSTONE;
  public static final com.mojang.serialization.MapCodec<net.minecraft.core.particles.DustParticleOptions> CODEC;
  public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.particles.DustParticleOptions> STREAM_CODEC;
  public net.minecraft.core.particles.DustParticleOptions(int, float);
  public net.minecraft.core.particles.ParticleType<net.minecraft.core.particles.DustParticleOptions> getType();
  public org.joml.Vector3f getColor();
}
```
## BonemealableBlock
```
public interface net.minecraft.world.level.block.BonemealableBlock {
  public abstract boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public abstract boolean isBonemealSuccess(net.minecraft.world.level.Level, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public abstract void performBonemeal(net.minecraft.server.level.ServerLevel, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public static boolean hasSpreadableNeighbourPos(net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState);
  public static java.util.Optional<net.minecraft.core.BlockPos> findSpreadableNeighbourPos(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState);
  public default net.minecraft.core.BlockPos getParticlePos(net.minecraft.core.BlockPos);
  public default net.minecraft.world.level.block.BonemealableBlock$Type getType();
}
```
## BonemealSource
```
public final class net.minecraft.world.level.block.BonemealSource extends java.lang.Enum<net.minecraft.world.level.block.BonemealSource> {
  public static final net.minecraft.world.level.block.BonemealSource INTERACTION;
  public static final net.minecraft.world.level.block.BonemealSource MOB;
  public static net.minecraft.world.level.block.BonemealSource[] values();
  public static net.minecraft.world.level.block.BonemealSource valueOf(java.lang.String);
}
```
## VegetationBlock
```
public abstract class net.minecraft.world.level.block.VegetationBlock extends net.minecraft.world.level.block.Block {
  protected net.minecraft.world.level.block.VegetationBlock(net.minecraft.world.level.block.state.BlockBehaviour$Properties);
  protected boolean mayPlaceOn(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
  protected net.minecraft.world.level.block.state.BlockState updateShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.LevelReader, net.minecraft.world.level.ScheduledTickAccess, net.minecraft.core.BlockPos, net.minecraft.core.Direction, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.util.RandomSource);
  protected boolean canSurvive(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos);
  protected boolean propagatesSkylightDown(net.minecraft.world.level.block.state.BlockState);
  protected boolean isPathfindable(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.pathfinder.PathComputationType);
}
```
## SaplingBlock
```
public class net.minecraft.world.level.block.SaplingBlock extends net.minecraft.world.level.block.VegetationBlock implements net.minecraft.world.level.block.BonemealableBlock {
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty STAGE;
  public static final int BRIGHTNESS_FOR_SAPLING_GROWTH;
  public static final int TICK_CHANCE_FOR_SAPLING_GROWTH;
  protected final net.minecraft.world.level.block.grower.TreeGrower treeGrower;
  public net.minecraft.world.level.block.SaplingBlock(net.minecraft.world.level.block.grower.TreeGrower, net.minecraft.world.level.block.state.BlockBehaviour$Properties);
  protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
  protected void randomTick(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
  public void advanceTree(net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.util.RandomSource);
  public boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public boolean isBonemealSuccess(net.minecraft.world.level.Level, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public void performBonemeal(net.minecraft.server.level.ServerLevel, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition$Builder<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.state.BlockState>);
}
```
## NetherWartBlock
```
public class net.minecraft.world.level.block.NetherWartBlock extends net.minecraft.world.level.block.VegetationBlock {
  public static final int MAX_AGE;
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty AGE;
  public net.minecraft.world.level.block.NetherWartBlock(net.minecraft.world.level.block.state.BlockBehaviour$Properties);
  protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
  protected boolean mayPlaceOn(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
  protected boolean isRandomlyTicking(net.minecraft.world.level.block.state.BlockState);
  protected void randomTick(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
  protected net.minecraft.world.item.ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, boolean);
  protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition$Builder<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.state.BlockState>);
}
```
## StemBlock
```
  public static final int MAX_AGE;
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty AGE;
```
## SugarCaneBlock
```
public class net.minecraft.world.level.block.SugarCaneBlock extends net.minecraft.world.level.block.Block {
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty AGE;
```
## CactusBlock
```
public class net.minecraft.world.level.block.CactusBlock extends net.minecraft.world.level.block.Block {
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty AGE;
  public static final int MAX_AGE;
```
## HugeMushroomBlock
```
public class net.minecraft.world.level.block.HugeMushroomBlock extends net.minecraft.world.level.block.Block {
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty NORTH;
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty EAST;
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty SOUTH;
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty WEST;
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty UP;
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty DOWN;
```
## MushroomBlock
```
public class net.minecraft.world.level.block.MushroomBlock extends net.minecraft.world.level.block.VegetationBlock implements net.minecraft.world.level.block.BonemealableBlock {
  public boolean growMushroom(net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.util.RandomSource);
  public boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public boolean isBonemealSuccess(net.minecraft.world.level.Level, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public void performBonemeal(net.minecraft.server.level.ServerLevel, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
```
## TreeFeatures
```
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> HUGE_BROWN_MUSHROOM;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> HUGE_RED_MUSHROOM;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> OAK;
```
## Feature
```
  public abstract boolean place(net.minecraft.world.level.WorldGenLevel, net.minecraft.world.level.chunk.ChunkGenerator, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos);
```
## Blocks
```
  public static final net.minecraft.world.level.block.Block OAK_SAPLING;
  public static final net.minecraft.world.level.block.Block OAK_LOG;
  public static final net.minecraft.world.level.block.Block OAK_LEAVES;
  public static final net.minecraft.world.level.block.Block WHEAT;
  public static final net.minecraft.world.level.block.Block FARMLAND;
  public static final net.minecraft.world.level.block.Block SNOW;
  public static final net.minecraft.world.level.block.Block CACTUS;
  public static final net.minecraft.world.level.block.Block SUGAR_CANE;
  public static final net.minecraft.world.level.block.Block SOUL_SAND;
  public static final net.minecraft.world.level.block.Block CARVED_PUMPKIN;
  public static final net.minecraft.world.level.block.Block BROWN_MUSHROOM_BLOCK;
  public static final net.minecraft.world.level.block.Block RED_MUSHROOM_BLOCK;
  public static final net.minecraft.world.level.block.Block MUSHROOM_STEM;
  public static final net.minecraft.world.level.block.Block PUMPKIN;
  public static final net.minecraft.world.level.block.Block MELON;
  public static final net.minecraft.world.level.block.Block ATTACHED_PUMPKIN_STEM;
  public static final net.minecraft.world.level.block.Block PUMPKIN_STEM;
  public static final net.minecraft.world.level.block.Block MELON_STEM;
  public static final net.minecraft.world.level.block.Block MYCELIUM;
  public static final net.minecraft.world.level.block.Block NETHER_WART;
```
## SoundEvents
```
  public static final net.minecraft.sounds.SoundEvent LIGHTNING_BOLT_THUNDER;
  public static final net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> TRIDENT_THUNDER;
```
## ParticleTypes
```
  public static final net.minecraft.core.particles.ParticleType<net.minecraft.core.particles.DustParticleOptions> DUST;
  public static final net.minecraft.core.particles.SimpleParticleType EXPLOSION;
  public static final net.minecraft.core.particles.SimpleParticleType POOF;
```
## BlockTags
```
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> SAPLINGS;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> LOGS;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> LEAVES;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> DIRT;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> OVERWORLD_NATURAL_LOGS;
```
## FarmlandBlock
```
public class net.minecraft.world.level.block.FarmlandBlock extends net.minecraft.world.level.block.Block {
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty MOISTURE;
  public static final int MAX_MOISTURE;
```

## Notes per class
- `WeatherData`: `setRaining(true)` + `setRainTime(ticks)` start rain; `setRaining(false)` stops it. Whether `setClearWeatherTime(0)` and `setDirty()` are also needed is **not proven here**: the rainmaker lane's gametest reads `getWeatherData().isRaining()` and `getRainTime()` after activation and `Level.isRaining()` some ticks later (the rain level ramps), and puts the weather back before it ends (the gametest world is shared).
- `ServerLevel.sendParticles(T, x, y, z, count, dx, dy, dz, speed)`: already used in `src/` (5 files); here with `new DustParticleOptions(0x00FF00, 1.0F)` (forester) and `ParticleTypes.POOF` (rainmaker).
- `SaplingBlock.advanceTree(ServerLevel, BlockPos, BlockState, RandomSource)`: stage 0 only raises the stage; stage 1 grows the tree. The forester calls it until the block is no longer that sapling, at most twice.
- `CropBlock`: `getStateForAge(getMaxAge())` is the fully grown wheat; `isMaxAge(state)` the harvest test.
- `NetherWartBlock.AGE` 0…3; `StemBlock.AGE` 0…7; `SugarCaneBlock`/`CactusBlock` are plain `Block`s stacked in a column.
- `HugeMushroomBlock`: six boolean faces; the trunk is the separate block `Blocks.MUSHROOM_STEM` (1.2.5 used one block id with metadata 10 for the trunk).

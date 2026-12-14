# API sheet · redpower-world (Minecraft 26.4, from scripts/mc-api.sh, 2026-12-13)

Read this first; call `/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>` only for what it lacks. Classes already used in `src/` are named with the file to copy from, not listed.

## net.minecraft.world.item.enchantment.Enchantment
```
  public net.minecraft.world.item.enchantment.Enchantment(net.minecraft.network.chat.Component, net.minecraft.world.item.enchantment.Enchantment$EnchantmentDefinition, net.minecraft.core.HolderSet<net.minecraft.world.item.enchantment.Enchantment>, net.minecraft.core.component.DataComponentMap);
  public static net.minecraft.world.item.enchantment.Enchantment$Cost constantCost(int);
  public static net.minecraft.world.item.enchantment.Enchantment$Cost dynamicCost(int, int);
  public static net.minecraft.world.item.enchantment.Enchantment$EnchantmentDefinition definition(net.minecraft.core.HolderSet<net.minecraft.world.item.Item>, net.minecraft.core.HolderSet<net.minecraft.world.item.Item>, int, int, net.minecraft.world.item.enchantment.Enchantment$Cost, net.minecraft.world.item.enchantment.Enchantment$Cost, int, net.minecraft.world.entity.EquipmentSlotGroup...);
  public static net.minecraft.world.item.enchantment.Enchantment$EnchantmentDefinition definition(net.minecraft.core.HolderSet<net.minecraft.world.item.Item>, int, int, net.minecraft.world.item.enchantment.Enchantment$Cost, net.minecraft.world.item.enchantment.Enchantment$Cost, int, net.minecraft.world.entity.EquipmentSlotGroup...);
  public int getAnvilCost();
  public int getMinCost(int);
  public int getMaxCost(int);
  public static net.minecraft.world.item.enchantment.Enchantment$Builder enchantment(net.minecraft.world.item.enchantment.Enchantment$EnchantmentDefinition);
  public net.minecraft.world.item.enchantment.Enchantment$EnchantmentDefinition definition();
```

## net.minecraft.world.item.enchantment.Enchantment$Builder
```
public class net.minecraft.world.item.enchantment.Enchantment$Builder {
  public net.minecraft.world.item.enchantment.Enchantment$Builder(net.minecraft.world.item.enchantment.Enchantment$EnchantmentDefinition);
  public net.minecraft.world.item.enchantment.Enchantment$Builder exclusiveWith(net.minecraft.core.HolderSet<net.minecraft.world.item.enchantment.Enchantment>);
  public <E> net.minecraft.world.item.enchantment.Enchantment$Builder withEffect(net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.ConditionalEffect<E>>>, E, net.minecraft.world.level.storage.loot.predicates.LootItemCondition$Builder);
  public <E> net.minecraft.world.item.enchantment.Enchantment$Builder withEffect(net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.ConditionalEffect<E>>>, E);
  public <E> net.minecraft.world.item.enchantment.Enchantment$Builder withEffect(net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.TargetedConditionalEffect<E>>>, net.minecraft.world.item.enchantment.EnchantmentTarget, net.minecraft.world.item.enchantment.EnchantmentTarget, E, net.minecraft.world.level.storage.loot.predicates.LootItemCondition$Builder);
  public <E> net.minecraft.world.item.enchantment.Enchantment$Builder withEffect(net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.TargetedConditionalEffect<E>>>, net.minecraft.world.item.enchantment.EnchantmentTarget, net.minecraft.world.item.enchantment.EnchantmentTarget, E);
  public net.minecraft.world.item.enchantment.Enchantment$Builder withEffect(net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect>>, net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect);
  public <E> net.minecraft.world.item.enchantment.Enchantment$Builder withSpecialEffect(net.minecraft.core.component.DataComponentType<E>, E);
  public net.minecraft.world.item.enchantment.Enchantment$Builder withEffect(net.minecraft.core.component.DataComponentType<net.minecraft.util.Unit>);
  public net.minecraft.world.item.enchantment.Enchantment build(net.minecraft.resources.Identifier);
}
```

## net.minecraft.world.item.enchantment.EnchantmentEffectComponents
```
  public static final net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.ConditionalEffect<net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect>>> DAMAGE_PROTECTION;
  public static final net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.ConditionalEffect<net.minecraft.world.item.enchantment.effects.DamageImmunity>>> DAMAGE_IMMUNITY;
  public static final net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.ConditionalEffect<net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect>>> DAMAGE;
  public static final net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.ConditionalEffect<net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect>>> SMASH_DAMAGE_PER_FALLEN_BLOCK;
  public static final net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.TargetedConditionalEffect<net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect>>> POST_ATTACK;
  public static final net.minecraft.core.component.DataComponentType<java.util.List<net.minecraft.world.item.enchantment.ConditionalEffect<net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect>>> ITEM_DAMAGE;
```

## net.minecraft.world.item.enchantment.LevelBasedValue
```
  public static final com.mojang.serialization.Codec<net.minecraft.world.item.enchantment.LevelBasedValue> DISPATCH_CODEC;
  public static final com.mojang.serialization.Codec<net.minecraft.world.item.enchantment.LevelBasedValue> CODEC;
  public static void bootstrap(net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.world.item.enchantment.LevelBasedValue>>);
  public static net.minecraft.world.item.enchantment.LevelBasedValue$Constant constant(float);
  public static net.minecraft.world.item.enchantment.LevelBasedValue$Linear perLevel(float, float);
  public static net.minecraft.world.item.enchantment.LevelBasedValue$Linear perLevel(float);
  public static net.minecraft.world.item.enchantment.LevelBasedValue$Lookup lookup(java.util.List<java.lang.Float>, net.minecraft.world.item.enchantment.LevelBasedValue);
```

## net.minecraft.world.item.enchantment.effects.AddValue
```
public final class net.minecraft.world.item.enchantment.effects.AddValue extends java.lang.Record implements net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect {
  public static final com.mojang.serialization.MapCodec<net.minecraft.world.item.enchantment.effects.AddValue> CODEC;
  public net.minecraft.world.item.enchantment.effects.AddValue(net.minecraft.world.item.enchantment.LevelBasedValue);
  public float process(int, net.minecraft.util.RandomSource, float);
  public com.mojang.serialization.MapCodec<net.minecraft.world.item.enchantment.effects.AddValue> codec();
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public net.minecraft.world.item.enchantment.LevelBasedValue value();
}
```

## net.minecraft.tags.EnchantmentTags
```
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> ARMOR_EXCLUSIVE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> BOOTS_EXCLUSIVE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> BOW_EXCLUSIVE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> CROSSBOW_EXCLUSIVE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> DAMAGE_EXCLUSIVE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> MINING_EXCLUSIVE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> RIPTIDE_EXCLUSIVE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> IN_ENCHANTING_TABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> TREASURE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> NON_TREASURE;
```

## net.minecraft.tags.ItemTags
```
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SWORDS;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> FOOT_ARMOR_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> LEG_ARMOR_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> CHEST_ARMOR_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> HEAD_ARMOR_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> ARMOR_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> MELEE_WEAPON_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SWEEPING_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> FIRE_ASPECT_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SHARP_WEAPON_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WEAPON_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> MINING_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> MINING_LOOT_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> FISHING_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> TRIDENT_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> LUNGE_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> DURABILITY_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> BOW_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> EQUIPPABLE_ENCHANTABLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> CROSSBOW_ENCHANTABLE;
```

## net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition
```
public final class net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition extends java.lang.Record implements net.minecraft.world.level.storage.loot.predicates.LootItemCondition$ContextUser {
  public static final com.mojang.serialization.MapCodec<net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition> MAP_CODEC;
  public net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition(java.util.Optional<net.minecraft.advancements.predicates.entity.EntityPredicate>, net.minecraft.world.level.storage.loot.LootContext$EntityTarget);
  public com.mojang.serialization.MapCodec<net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition> codec();
  public java.util.Set<net.minecraft.util.context.ContextKey<?>> requiredContextParams();
  public void validate(net.minecraft.world.level.storage.loot.ValidationContext);
  public boolean test(net.minecraft.world.level.storage.loot.LootContext);
  public static net.minecraft.world.level.storage.loot.predicates.LootItemCondition$Builder entityPresent(net.minecraft.world.level.storage.loot.LootContext$EntityTarget);
  public static net.minecraft.world.level.storage.loot.predicates.LootItemCondition$Builder hasProperties(net.minecraft.world.level.storage.loot.LootContext$EntityTarget, net.minecraft.advancements.predicates.entity.EntityPredicate$Builder);
  public static net.minecraft.world.level.storage.loot.predicates.LootItemCondition$Builder hasProperties(net.minecraft.world.level.storage.loot.LootContext$EntityTarget, net.minecraft.advancements.predicates.entity.EntityPredicate);
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public java.util.Optional<net.minecraft.advancements.predicates.entity.EntityPredicate> predicate();
```

## net.minecraft.advancements.criterion.EntityPredicate$Builder
```
Error: class not found: net.minecraft.advancements.criterion.EntityPredicate$Builder
```

## net.minecraft.advancements.criterion.EntityTypePredicate
```
Error: class not found: net.minecraft.advancements.criterion.EntityTypePredicate
```

## net.fabricmc.fabric.api.item.v1.FabricItem
```
  public default net.minecraft.world.item.ItemStackTemplate getCraftingRemainder(net.minecraft.world.item.ItemStack);
```

## net.minecraft.world.item.ItemStackTemplate
```
  public static final com.mojang.serialization.MapCodec<net.minecraft.world.item.ItemStackTemplate> MAP_CODEC;
  public static final com.mojang.serialization.Codec<net.minecraft.world.item.ItemStackTemplate> CODEC;
  public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.ItemStackTemplate> STREAM_CODEC;
  public net.minecraft.world.item.ItemStackTemplate(net.minecraft.world.item.Item);
  public net.minecraft.world.item.ItemStackTemplate(net.minecraft.world.item.Item, int);
  public net.minecraft.world.item.ItemStackTemplate(net.minecraft.world.item.Item, net.minecraft.core.component.DataComponentPatch);
  public net.minecraft.world.item.ItemStackTemplate(net.minecraft.core.Holder<net.minecraft.world.item.Item>, int, net.minecraft.core.component.DataComponentPatch);
  public static net.minecraft.world.item.ItemStackTemplate fromNonEmptyStack(net.minecraft.world.item.ItemStack);
  public static net.minecraft.world.item.ItemStackTemplate fromStack(net.minecraft.world.item.ItemStack);
  public static net.minecraft.world.item.ItemStackTemplate fromNonEmptyStack(net.minecraft.world.item.ItemStack, int);
  public net.minecraft.world.item.ItemStack create();
```

## net.minecraft.core.component.DataComponents
```
  public static final net.minecraft.core.component.DataComponentType<java.lang.Integer> MAX_DAMAGE;
  public static final net.minecraft.core.component.DataComponentType<java.lang.Integer> DAMAGE;
  public static final net.minecraft.core.component.DataComponentType<net.minecraft.world.item.component.Tool> TOOL;
  public static final net.minecraft.core.component.DataComponentType<net.minecraft.world.item.component.Weapon> WEAPON;
  public static final net.minecraft.core.component.DataComponentType<net.minecraft.world.item.enchantment.Enchantable> ENCHANTABLE;
  public static final net.minecraft.core.component.DataComponentType<net.minecraft.world.item.DyeColor> DYE;
```

## net.fabricmc.fabric.api.loot.v3.LootTableEvents$Modify
```
public interface net.fabricmc.fabric.api.loot.v3.LootTableEvents$Modify {
  public abstract void modifyLootTable(net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>, net.minecraft.world.level.storage.loot.LootTable$Builder, net.fabricmc.fabric.api.loot.v3.LootTableSource, net.minecraft.core.HolderLookup$Provider);
}
```

## net.minecraft.world.level.storage.loot.LootTable$Builder
```
  public net.minecraft.world.level.storage.loot.LootTable$Builder withPool(net.minecraft.world.level.storage.loot.LootPool$Builder);
```

## net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition
```
  public static net.minecraft.world.level.storage.loot.predicates.LootItemCondition$Builder randomChance(float);
  public static net.minecraft.world.level.storage.loot.predicates.LootItemCondition$Builder randomChance(net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider>);
```

## net.minecraft.world.level.storage.loot.functions.ApplyBonusCount
```
  public static final com.mojang.serialization.MapCodec<net.minecraft.world.level.storage.loot.functions.ApplyBonusCount> MAP_CODEC;
  public static net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction$Builder<?> addBonusBinomialDistributionCount(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>, float, int);
  public static net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction$Builder<?> addOreBonusCount(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>);
  public static net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction$Builder<?> addUniformBonusCount(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>);
  public static net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction$Builder<?> addUniformBonusCount(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>, int);
```

## net.minecraft.world.level.block.VegetationBlock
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

## net.minecraft.world.level.block.BushBlock
```
public class net.minecraft.world.level.block.BushBlock extends net.minecraft.world.level.block.VegetationBlock implements net.minecraft.world.level.block.BonemealableBlock {
  public static final int DEFAULT_SHAPE_HEIGHT;
  public net.minecraft.world.level.block.BushBlock(net.minecraft.world.level.block.state.BlockBehaviour$Properties);
  public net.minecraft.world.level.block.BushBlock(net.minecraft.world.level.block.state.BlockBehaviour$Properties, int);
  protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
  public boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public boolean isBonemealSuccess(net.minecraft.world.level.Level, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
  public void performBonemeal(net.minecraft.server.level.ServerLevel, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.BonemealSource);
}
```

## net.minecraft.world.level.block.FlowerBlock
```
public class net.minecraft.world.level.block.FlowerBlock extends net.minecraft.world.level.block.VegetationBlock implements net.minecraft.world.level.block.SuspiciousEffectHolder {
  public net.minecraft.world.level.block.FlowerBlock(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>, float, net.minecraft.world.level.block.state.BlockBehaviour$Properties);
  public net.minecraft.world.level.block.FlowerBlock(net.minecraft.world.item.component.SuspiciousStewEffects, net.minecraft.world.level.block.state.BlockBehaviour$Properties);
  protected static net.minecraft.world.item.component.SuspiciousStewEffects makeEffectList(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>, float);
  protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
  public net.minecraft.world.item.component.SuspiciousStewEffects getSuspiciousEffects();
  public net.minecraft.world.effect.MobEffectInstance getBeeInteractionEffect();
}
```

## net.minecraft.world.level.block.BonemealableBlock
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

## net.minecraft.world.level.block.FarmlandBlock
```
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty MOISTURE;
  public static final int MAX_MOISTURE;
```

## net.minecraft.world.level.block.RedstoneLampBlock
```
public class net.minecraft.world.level.block.RedstoneLampBlock extends net.minecraft.world.level.block.Block {
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT;
  public net.minecraft.world.level.block.RedstoneLampBlock(net.minecraft.world.level.block.state.BlockBehaviour$Properties);
  public net.minecraft.world.level.block.state.BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext);
  protected void neighborChanged(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block, net.minecraft.world.level.redstone.Orientation, boolean);
  protected void tick(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
  protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition$Builder<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.state.BlockState>);
}
```

## net.minecraft.world.level.levelgen.feature.SimpleBlockFeature
```
public final class net.minecraft.world.level.levelgen.feature.SimpleBlockFeature extends java.lang.Record implements net.minecraft.world.level.levelgen.feature.Feature {
  public static final com.mojang.serialization.MapCodec<net.minecraft.world.level.levelgen.feature.SimpleBlockFeature> CODEC;
  public net.minecraft.world.level.levelgen.feature.SimpleBlockFeature(net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider>);
  public net.minecraft.world.level.levelgen.feature.SimpleBlockFeature(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider);
  public net.minecraft.world.level.levelgen.feature.SimpleBlockFeature(net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider>, boolean);
  public com.mojang.serialization.MapCodec<net.minecraft.world.level.levelgen.feature.SimpleBlockFeature> codec();
  public boolean place(net.minecraft.world.level.WorldGenLevel, net.minecraft.world.level.chunk.ChunkGenerator, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos);
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider> toPlace();
  public boolean scheduleTick();
}
```

## net.minecraft.world.level.levelgen.feature.ProjectedRandomPatchySquare
```
public final class net.minecraft.world.level.levelgen.feature.ProjectedRandomPatchySquare extends java.lang.Record implements net.minecraft.world.level.levelgen.feature.Feature {
  public static final com.mojang.serialization.MapCodec<net.minecraft.world.level.levelgen.feature.ProjectedRandomPatchySquare> CODEC;
  public net.minecraft.world.level.levelgen.feature.ProjectedRandomPatchySquare(net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider>, net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate, net.minecraft.util.valueproviders.IntProvider, int);
  public com.mojang.serialization.MapCodec<net.minecraft.world.level.levelgen.feature.ProjectedRandomPatchySquare> codec();
  public boolean place(net.minecraft.world.level.WorldGenLevel, net.minecraft.world.level.chunk.ChunkGenerator, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos);
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider> block();
  public net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate projectThrough();
  public net.minecraft.util.valueproviders.IntProvider size();
  public int maxProjectionHeight();
}
```

## net.minecraft.data.worldgen.features.VegetationFeatures
```
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> SUNFLOWER;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FLOWER_DEFAULT;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FLOWER_FLOWER_FOREST;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FLOWER_SWAMP;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FLOWER_PLAIN;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FLOWER_MEADOW;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FLOWER_CHERRY;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FLOWER_PALE_GARDEN;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> WILDFLOWER;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> FOREST_FLOWERS;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> PALE_FOREST_FLOWER;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> PALE_MOSS_PATCH;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> PALE_MOSS_PATCH_BONEMEAL;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature> TREES_FLOWER_FOREST;
```

## net.minecraft.world.level.levelgen.feature.Feature
```
public interface net.minecraft.world.level.levelgen.feature.Feature {
  public static final com.mojang.serialization.Codec<net.minecraft.world.level.levelgen.feature.Feature> DIRECT_CODEC;
  public static final com.mojang.serialization.Codec<net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.Feature>> CODEC;
  public static final com.mojang.serialization.Codec<net.minecraft.core.HolderSet<net.minecraft.world.level.levelgen.feature.Feature>> LIST_CODEC;
  public abstract com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.feature.Feature> codec();
  public abstract boolean place(net.minecraft.world.level.WorldGenLevel, net.minecraft.world.level.chunk.ChunkGenerator, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos);
  public default java.util.stream.Stream<net.minecraft.core.Holder<net.minecraft.world.level.levelgen.feature.Feature>> getSubFeatures();
  public default void setBlock(net.minecraft.world.level.LevelWriter, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState);
  public default void safeSetBlock(net.minecraft.world.level.WorldGenLevel, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState>);
  public default void markAboveForPostProcessing(net.minecraft.world.level.WorldGenLevel, net.minecraft.core.BlockPos);
}
```

## net.minecraft.world.level.biome.Biomes
```
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> PLAINS;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> FOREST;
  public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> JUNGLE;
```

## net.minecraft.tags.BiomeTags
```
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> IS_JUNGLE;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> IS_FOREST;
  public static final net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> IS_OVERWORLD;
```

## net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase
```
  public void initCache();
  public void randomTick(net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
  public boolean isRandomlyTicking();
```

## net.minecraft.world.level.block.state.BlockBehaviour
```
  protected final boolean isRandomlyTicking;
  protected void randomTick(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
  protected boolean isRandomlyTicking(net.minecraft.world.level.block.state.BlockState);
```

## net.minecraft.world.level.block.state.BlockBehaviour$Properties
```
  public net.minecraft.world.level.block.state.BlockBehaviour$Properties noCollision();
  public net.minecraft.world.level.block.state.BlockBehaviour$Properties lightLevel(java.util.function.ToIntFunction<net.minecraft.world.level.block.state.BlockState>);
  public net.minecraft.world.level.block.state.BlockBehaviour$Properties instabreak();
  public net.minecraft.world.level.block.state.BlockBehaviour$Properties randomTicks();
  public net.minecraft.world.level.block.state.BlockBehaviour$Properties pushReaction(net.minecraft.world.level.material.PushReaction);
  public net.minecraft.world.level.block.state.BlockBehaviour$Properties offsetType(net.minecraft.world.level.block.state.BlockBehaviour$OffsetType);
  public net.minecraft.world.level.block.state.BlockBehaviour$Properties replaceable();
```

## net.minecraft.world.item.Item
```
  public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext);
  public float getDestroySpeed(net.minecraft.world.item.ItemStack, net.minecraft.world.level.block.state.BlockState);
  public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level, net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand);
  public float getAttackDamageBonus(net.minecraft.world.entity.Entity, float, net.minecraft.world.damagesource.DamageSource);
  public void hurtEnemy(net.minecraft.world.item.ItemStack, net.minecraft.world.entity.LivingEntity, net.minecraft.world.entity.LivingEntity);
  public void postHurtEnemy(net.minecraft.world.item.ItemStack, net.minecraft.world.entity.LivingEntity, net.minecraft.world.entity.LivingEntity);
  public boolean mineBlock(net.minecraft.world.item.ItemStack, net.minecraft.world.level.Level, net.minecraft.world.level.block.state.BlockState, net.minecraft.core.BlockPos, net.minecraft.world.entity.LivingEntity);
  public boolean useOnRelease(net.minecraft.world.item.ItemStack);
```

## net.minecraft.world.item.Item$Properties
```
  public net.minecraft.world.item.Item$Properties stacksTo(int);
  public net.minecraft.world.item.Item$Properties durability(int);
  public net.minecraft.world.item.Item$Properties craftRemainder(net.minecraft.world.item.Item);
  public net.minecraft.world.item.Item$Properties craftRemainder(net.minecraft.world.item.ItemStackTemplate);
  public net.minecraft.world.item.Item$Properties enchantable(int);
  public net.minecraft.world.item.Item$Properties repairable(net.minecraft.world.item.Item);
  public net.minecraft.world.item.Item$Properties repairable(net.minecraft.tags.TagKey<net.minecraft.world.item.Item>);
  public net.minecraft.world.item.Item$Properties tool(net.minecraft.world.item.ToolMaterial, net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>, float, float, float);
  public net.minecraft.world.item.Item$Properties pickaxe(net.minecraft.world.item.ToolMaterial, float, float);
  public net.minecraft.world.item.Item$Properties axe(net.minecraft.world.item.ToolMaterial, float, float);
  public net.minecraft.world.item.Item$Properties hoe(net.minecraft.world.item.ToolMaterial, float, float);
  public net.minecraft.world.item.Item$Properties shovel(net.minecraft.world.item.ToolMaterial, float, float);
  public net.minecraft.world.item.Item$Properties sword(net.minecraft.world.item.ToolMaterial, float, float);
  public <T> net.minecraft.world.item.Item$Properties component(net.minecraft.core.component.DataComponentType<T>, T);
```

## net.minecraft.world.level.WorldGenLevel
```
public interface net.minecraft.world.level.WorldGenLevel extends net.minecraft.world.level.ServerLevelAccessor {
  public abstract long getSeed();
  public default boolean ensureCanWrite(net.minecraft.core.BlockPos);
  public default void setCurrentlyGenerating(java.util.function.Supplier<java.lang.String>);
}
```

## net.minecraft.world.level.levelgen.Heightmap$Types
```
public final class net.minecraft.world.level.levelgen.Heightmap$Types extends java.lang.Enum<net.minecraft.world.level.levelgen.Heightmap$Types> implements net.minecraft.util.StringRepresentable {
  public static final net.minecraft.world.level.levelgen.Heightmap$Types WORLD_SURFACE_WG;
  public static final net.minecraft.world.level.levelgen.Heightmap$Types WORLD_SURFACE;
  public static final net.minecraft.world.level.levelgen.Heightmap$Types OCEAN_FLOOR_WG;
  public static final net.minecraft.world.level.levelgen.Heightmap$Types OCEAN_FLOOR;
  public static final net.minecraft.world.level.levelgen.Heightmap$Types MOTION_BLOCKING;
  public static final net.minecraft.world.level.levelgen.Heightmap$Types MOTION_BLOCKING_NO_LEAVES;
  public static final com.mojang.serialization.Codec<net.minecraft.world.level.levelgen.Heightmap$Types> CODEC;
  public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, net.minecraft.world.level.levelgen.Heightmap$Types> STREAM_CODEC;
  public static net.minecraft.world.level.levelgen.Heightmap$Types[] values();
  public static net.minecraft.world.level.levelgen.Heightmap$Types valueOf(java.lang.String);
  public java.lang.String getSerializationKey();
```

## net.minecraft.world.level.FuelValues
```
Error: class not found: net.minecraft.world.level.FuelValues
```

## net.minecraft.world.entity.EntityTypes
```
  public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Enderman> ENDERMAN;
  public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.boss.enderdragon.EnderDragon> ENDER_DRAGON;
```

## net.minecraft.world.item.DyeColor
```
  public static net.minecraft.world.item.DyeColor[] values();
  public int getId();
  public java.lang.String getName();
  public static net.minecraft.world.item.DyeColor byId(int);
```

## net.minecraft.world.level.levelgen.placement.RarityFilter
```
  public static net.minecraft.world.level.levelgen.placement.RarityFilter onAverageOnceEvery(int);
```

## net.minecraft.world.level.levelgen.placement.CountPlacement
```
  public static net.minecraft.world.level.levelgen.placement.CountPlacement of(net.minecraft.util.valueproviders.IntProvider);
  public static net.minecraft.world.level.levelgen.placement.CountPlacement of(int);
```

## net.minecraft.util.valueproviders.WeightedListInt
```
public class net.minecraft.util.valueproviders.WeightedListInt implements net.minecraft.util.valueproviders.IntProvider {
  public static final com.mojang.serialization.MapCodec<net.minecraft.util.valueproviders.WeightedListInt> MAP_CODEC;
  public net.minecraft.util.valueproviders.WeightedListInt(net.minecraft.util.random.WeightedList<net.minecraft.util.valueproviders.IntProvider>);
  public int sample(net.minecraft.util.RandomSource);
  public int minInclusive();
  public int maxInclusive();
  public com.mojang.serialization.MapCodec<net.minecraft.util.valueproviders.WeightedListInt> codec();
}
```

## net.minecraft.world.level.levelgen.placement.HeightmapPlacement
```
public final class net.minecraft.world.level.levelgen.placement.HeightmapPlacement extends java.lang.Record implements net.minecraft.world.level.levelgen.placement.PlacementModifier {
  public static final com.mojang.serialization.MapCodec<net.minecraft.world.level.levelgen.placement.HeightmapPlacement> CODEC;
  public net.minecraft.world.level.levelgen.placement.HeightmapPlacement(net.minecraft.world.level.levelgen.Heightmap$Types);
  public static net.minecraft.world.level.levelgen.placement.HeightmapPlacement onHeightmap(net.minecraft.world.level.levelgen.Heightmap$Types);
  public void modify(net.minecraft.world.level.levelgen.placement.PlacementContext, net.minecraft.util.RandomSource, net.minecraft.core.BlockPos, java.util.function.Consumer<net.minecraft.core.BlockPos>);
  public net.minecraft.util.InclusiveRange<java.lang.Integer> modifyXzDomain(net.minecraft.util.InclusiveRange<java.lang.Integer>);
```

## net.minecraft.world.level.block.state.BlockBehaviour (drops)
```
  protected net.minecraft.world.level.block.state.BlockState updateShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.LevelReader, net.minecraft.world.level.ScheduledTickAccess, net.minecraft.core.BlockPos, net.minecraft.core.Direction, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.util.RandomSource);
  protected void neighborChanged(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block, net.minecraft.world.level.redstone.Orientation, boolean);
  protected void onPlace(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, boolean);
  protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.storage.loot.LootParams$Builder);
  protected boolean canSurvive(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos);
  protected void spawnAfterBreak(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.world.item.ItemStack, boolean, net.minecraft.world.entity.Entity);
```

## Mixin target of the moss and crack tweaks (javap -c, 26.4)
Plain `Block` overrides neither method (0 matches of randomTick/isRandomlyTicking in javap of Block); the state caches the flag in a field at construction, so the hook is on the state class, both at HEAD (no INVOKE target):
```
net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase
  public boolean isRandomlyTicking();
       0: aload_0
       1: getfield      Field isRandomlyTicking:Z
       4: ireturn
  public void randomTick(net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
       0: aload_0
       1: invokevirtual Method getBlock:()Lnet/minecraft/world/level/block/Block;
       4: aload_0
       5: invokevirtual Method asState:()Lnet/minecraft/world/level/block/state/BlockState;
       ... then Block.randomTick(state, level, pos, random)
net.minecraft.world.level.chunk.LevelChunkSection counts ticking blocks through BlockState.isRandomlyTicking()Z (invokevirtual), so a state that answers true is counted when the section is recalculated.
```

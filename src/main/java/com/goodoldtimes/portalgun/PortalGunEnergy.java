package com.goodoldtimes.portalgun;

import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.BeamRule;
import com.goodoldtimes.portalgun.rule.PelletRule;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Registration of the pellet launcher and catcher with their pellet, and the heat beam emitter, receiver and sensor. Called from {@link PortalGun#register()}. */
public final class PortalGunEnergy {
	public static final PelletDeviceBlock PELLET_LAUNCHER = CoreBlocks.register("pellet_launcher", PelletDeviceBlock::launcher,
			FaceDeviceBlock.deviceProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final PelletDeviceBlock PELLET_CATCHER = CoreBlocks.register("pellet_catcher", PelletDeviceBlock::catcher,
			FaceDeviceBlock.deviceProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final HeatBeamEmitterBlock HEAT_BEAM_EMITTER = CoreBlocks.register("heat_beam_emitter", HeatBeamEmitterBlock::new,
			FaceDeviceBlock.deviceProperties().noCollision(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final HeatBeamReceiverBlock HEAT_BEAM_RECEIVER = CoreBlocks.register("heat_beam_receiver",
			properties -> new HeatBeamReceiverBlock(HeatBeamReceiverBlock.Kind.RECEIVER, properties),
			FaceDeviceBlock.deviceProperties().noCollision(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final HeatBeamReceiverBlock HEAT_BEAM_SENSOR = CoreBlocks.register("heat_beam_sensor",
			properties -> new HeatBeamReceiverBlock(HeatBeamReceiverBlock.Kind.SENSOR, properties),
			FaceDeviceBlock.deviceProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem PELLET_LAUNCHER_ITEM = item("pellet_launcher", PELLET_LAUNCHER);
	public static final BlockItem PELLET_CATCHER_ITEM = item("pellet_catcher", PELLET_CATCHER);
	public static final BlockItem HEAT_BEAM_EMITTER_ITEM = item("heat_beam_emitter", HEAT_BEAM_EMITTER);
	public static final BlockItem HEAT_BEAM_RECEIVER_ITEM = item("heat_beam_receiver", HEAT_BEAM_RECEIVER);
	public static final BlockItem HEAT_BEAM_SENSOR_ITEM = item("heat_beam_sensor", HEAT_BEAM_SENSOR);

	/** The state of a pellet launcher or catcher, id {@code good-old-times:pellet_device}. */
	public static final BlockEntityType<PelletDeviceBlockEntity> PELLET_DEVICE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("pellet_device"),
			FabricBlockEntityTypeBuilder.create(PelletDeviceBlockEntity::new, PELLET_LAUNCHER, PELLET_CATCHER).build());
	/** The state of a heat beam emitter, receiver or sensor, id {@code good-old-times:heat_beam_device}. */
	public static final BlockEntityType<HeatBeamBlockEntity> HEAT_BEAM_DEVICE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("heat_beam_device"),
			FabricBlockEntityTypeBuilder.create(HeatBeamBlockEntity::new, HEAT_BEAM_EMITTER, HEAT_BEAM_RECEIVER, HEAT_BEAM_SENSOR).build());

	private static final ResourceKey<EntityType<?>> ENERGY_PELLET_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("energy_pellet"));
	/** The energy pellet, id {@code good-old-times:energy_pellet}; saved with the world, sent every tick. */
	public static final EntityType<PelletEntity> ENERGY_PELLET = Registry.register(BuiltInRegistries.ENTITY_TYPE, ENERGY_PELLET_KEY,
			EntityType.Builder.<PelletEntity>of(PelletEntity::new, MobCategory.MISC)
					.sized((float) PelletRule.SIZE, 0.0F)
					.eyeHeight(0.0F)
					.fireImmune()
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ENERGY_PELLET_KEY));

	private PortalGunEnergy() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register(PelletDeviceBlock::sneakingClick);
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, PELLET_LAUNCHER_ITEM, PELLET_CATCHER_ITEM, HEAT_BEAM_EMITTER_ITEM,
				HEAT_BEAM_RECEIVER_ITEM, HEAT_BEAM_SENSOR_ITEM);
	}

	/**
	 * The first block face a pellet or a beam meets between two points: the collision shapes count, so
	 * a block without one never stops it. The line also ends, meeting nothing, where the world is not
	 * loaded.
	 *
	 * @param passes whether the line goes on through this block although it meets that face
	 */
	static Optional<BlockHitResult> trace(Level level, Vec3 from, Vec3 to, BiPredicate<BlockState, BlockHitResult> passes) {
		BlockHitResult met = BlockGetter.<BlockHitResult, Level>traverseBlocks(from, to, level, (world, pos) -> {
			if (!world.hasChunkAt(pos)) {
				return BlockHitResult.miss(to, Direction.UP, pos);
			}
			BlockState state = world.getBlockState(pos);
			BlockHitResult hit = state.getCollisionShape(world, pos).clip(from, to, pos.immutable());
			return hit == null || passes.test(state, hit) ? null : hit;
		}, world -> null);
		return Optional.ofNullable(met).filter(hit -> hit.getType() != HitResult.Type.MISS);
	}

	/** An entity on the way of a pellet or a beam, and where its grown box is met. */
	record Met(Entity entity, Vec3 at) {
	}

	/**
	 * The entities whose box, grown by {@link BeamRule#MARGIN} on every side, the line crosses, in any
	 * order. Only those a click or a blow reaches count, and neither an arrow nor the gun pedestal: so no dropped item, experience
	 * orb or thrown thing either. A line that starts inside a grown box meets it where it leaves.
	 */
	static List<Met> entitiesOnTheWay(Level level, @Nullable Entity except, Vec3 from, Vec3 to) {
		return level.getEntities(except, new AABB(from, to).inflate(BeamRule.MARGIN),
				entity -> entity.isPickable() && !entity.isSpectator() && !(entity instanceof AbstractArrow)
						&& !(entity instanceof GunPedestalEntity)).stream()
				.flatMap(entity -> {
					AABB box = entity.getBoundingBox().inflate(BeamRule.MARGIN);
					Optional<Vec3> at = box.contains(from) ? box.clip(to, from) : box.clip(from, to);
					return at.map(point -> new Met(entity, point)).stream();
				})
				.toList();
	}

	/** The item of a device; it does not stack, as in the original. */
	private static BlockItem item(String path, Block block) {
		return CoreItems.register(path, properties -> new BlockItem(block, properties),
				new Item.Properties().useBlockDescriptionPrefix().stacksTo(1));
	}
}

package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.CubeRule.Kind;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

/** Registration of the test cubes, their vents, the radio and the music discs. Called from {@link PortalGun#register()}. */
public final class PortalGunCubes {
	/** Least distance on each axis at which a broken cube or radio leaves its item, and how much more it may be. */
	private static final double DROP_OFFSET = 0.15;
	private static final double DROP_SPREAD = 0.7;

	private static final ResourceKey<EntityType<?>> CUBE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("test_cube"));
	/** The three cubes, id {@code good-old-times:test_cube}; which one it is, is in its data. Its moves are sent every tick. */
	public static final EntityType<CubeEntity> TEST_CUBE = Registry.register(BuiltInRegistries.ENTITY_TYPE, CUBE_KEY,
			EntityType.Builder.<CubeEntity>of(CubeEntity::new, MobCategory.MISC)
					.sized(CubeRule.SIZE, CubeRule.SIZE)
					.eyeHeight(CubeRule.SIZE / 2)
					.fireImmune()
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(CUBE_KEY));

	private static final ResourceKey<EntityType<?>> RADIO_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("test_radio"));
	/** The radio, id {@code good-old-times:test_radio}. */
	public static final EntityType<RadioEntity> TEST_RADIO = Registry.register(BuiltInRegistries.ENTITY_TYPE, RADIO_KEY,
			EntityType.Builder.<RadioEntity>of(RadioEntity::new, MobCategory.MISC)
					.sized(RadioEntity.SIZE, RadioEntity.SIZE)
					.eyeHeight(RadioEntity.SIZE)
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(RADIO_KEY));

	/** Places a weight cube. */
	public static final PlacedDeviceItem WEIGHT_CUBE = cubeItem("weight_cube", Kind.WEIGHT);
	/** Places a friendly cube. */
	public static final PlacedDeviceItem FRIENDLY_CUBE = cubeItem("friendly_cube", Kind.FRIENDLY);
	/** Places a prism cube. */
	public static final PlacedDeviceItem PRISM_CUBE = cubeItem("prism_cube", Kind.PRISM);

	/** The one vent block, id {@code good-old-times:cube_vent}; its kind is in its block entity. */
	public static final CubeVentBlock CUBE_VENT = CoreBlocks.register("cube_vent", CubeVentBlock::new, CubeVentBlock.ventProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	/** The state of a vent, id {@code good-old-times:cube_vent}. */
	public static final BlockEntityType<CubeVentBlockEntity> CUBE_VENT_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("cube_vent"), FabricBlockEntityTypeBuilder.create(CubeVentBlockEntity::new, CUBE_VENT).build());

	/** Hangs a vent of weight cubes. */
	public static final CubeVentBlock.VentItem WEIGHT_CUBE_VENT = ventItem("weight_cube_vent", Kind.WEIGHT);
	/** Hangs a vent of friendly cubes. */
	public static final CubeVentBlock.VentItem FRIENDLY_CUBE_VENT = ventItem("friendly_cube_vent", Kind.FRIENDLY);
	/** Hangs a vent of prism cubes. */
	public static final CubeVentBlock.VentItem PRISM_CUBE_VENT = ventItem("prism_cube_vent", Kind.PRISM);

	/** Places the radio, id {@code good-old-times:test_radio}. */
	public static final PlacedDeviceItem RADIO_ITEM = CoreItems.register("test_radio",
			properties -> new PlacedDeviceItem(properties, (level, cell, face, context) -> {
				RadioEntity.place(level, cell, context.getRotation());
				return true;
			}), new Item.Properties().stacksTo(1));

	/**
	 * Each disc plays the jukebox song of its own id, a file in {@code data/good-old-times/jukebox_song/}; the songs of
	 * the first and the third are the music box's.
	 */
	public static final Item STILL_ALIVE_DISC = disc("still_alive");
	public static final Item RADIO_LOOP_DISC = disc("radio_loop");
	public static final Item WANT_YOU_GONE_DISC = disc("want_you_gone");

	private PortalGunCubes() {
	}

	private static PlacedDeviceItem cubeItem(String path, Kind kind) {
		return CoreItems.register(path, properties -> new PlacedDeviceItem(properties, (level, cell, face, context) -> {
			CubeEntity.place(level, cell, kind, context.getRotation());
			return true;
		}), new Item.Properties().stacksTo(1));
	}

	private static Item disc(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties().stacksTo(1)
				.jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, GoodOldTimes.id(path))));
	}

	private static CubeVentBlock.VentItem ventItem(String path, Kind kind) {
		return CoreItems.register(path, properties -> new CubeVentBlock.VentItem(kind, properties), new Item.Properties().stacksTo(1));
	}

	/** The item that places, and is left by, a cube of {@code kind}. */
	public static Item cube(Kind kind) {
		return switch (kind) {
			case WEIGHT -> WEIGHT_CUBE;
			case FRIENDLY -> FRIENDLY_CUBE;
			case PRISM -> PRISM_CUBE;
		};
	}

	/** The item that hangs, and is left by, a vent of {@code kind}. */
	public static Item vent(Kind kind) {
		return switch (kind) {
			case WEIGHT -> WEIGHT_CUBE_VENT;
			case FRIENDLY -> FRIENDLY_CUBE_VENT;
			case PRISM -> PRISM_CUBE_VENT;
		};
	}

	/** One {@code item} appears 0.15 to 0.85 of a block from {@code from} on every axis, as a thing that breaks leaves it. */
	static void dropNear(ServerLevel level, Vec3 from, Item item) {
		dropNear(level, from, new ItemStack(item));
	}

	/** {@link #dropNear(ServerLevel, Vec3, Item)} with a whole stack, as it is. */
	static void dropNear(ServerLevel level, Vec3 from, ItemStack stack) {
		RandomSource random = level.getRandom();
		ItemEntity dropped = new ItemEntity(level, from.x + dropOffset(random), from.y + dropOffset(random), from.z + dropOffset(random), stack);
		dropped.setDefaultPickUpDelay();
		level.addFreshEntity(dropped);
	}

	private static double dropOffset(RandomSource random) {
		return DROP_OFFSET + random.nextFloat() * DROP_SPREAD;
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, WEIGHT_CUBE, FRIENDLY_CUBE, PRISM_CUBE, WEIGHT_CUBE_VENT, FRIENDLY_CUBE_VENT,
				PRISM_CUBE_VENT, RADIO_ITEM, STILL_ALIVE_DISC, RADIO_LOOP_DISC, WANT_YOU_GONE_DISC);
		ServerTickEvents.END_SERVER_TICK.register(PortalGunCubes::healCarriers);
	}

	/** Every {@link CubeRule#HEAL_PERIOD} ticks, whoever carries a friendly cube, or several, heals {@link CubeRule#HEAL}. */
	private static void healCarriers(MinecraftServer server) {
		if (server.getTickCount() % CubeRule.HEAL_PERIOD != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.getInventory().contains(stack -> stack.is(FRIENDLY_CUBE))) {
				player.heal(CubeRule.HEAL);
			}
		}
	}
}

package com.goodoldtimes.ic2;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.reactor.ReactorPart;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 nuclear reactor; called from {@link Ic2#register()}. The
 * parts of the reactor grid are items here, except the coolant cell ({@link Ic2Materials#COOLANT_CELL});
 * {@link #partOf} tells which {@link ReactorPart} a stack is.
 */
public final class Ic2Reactor {
	/** Gives energy and heat while it pulses; wears by one use per pulse. */
	public static final Item URANIUM_CELL = wearing("uranium_cell", ReactorPart.URANIUM_CELL);
	/** Holds heat and passes it on; each one raises the hull's maximum heat. */
	public static final Item REACTOR_PLATING = wearing("reactor_plating", ReactorPart.REACTOR_PLATING);
	/** Evens heat with its coolant and plating neighbours and with the hull. */
	public static final Item HEAT_DISPERSER = wearing("heat_disperser", ReactorPart.HEAT_DISPERSER);
	/** Re-enriched beside a pulsing uranium cell. */
	public static final Item DEPLETED_ISOTOPE_CELL = wearing("depleted_isotope_cell", ReactorPart.DEPLETED_ISOTOPE_CELL);
	/** Only heats the hull; never wears. */
	public static final Item RE_ENRICHED_URANIUM_CELL = plain("re_enriched_uranium_cell");
	/** What a uranium cell may turn into on its last use; only heats the hull, never wears. */
	public static final Item NEAR_DEPLETED_URANIUM_CELL = plain("near_depleted_uranium_cell");

	/** The reactor: hardness 3 as the generators, whose block it shared in 1.2.5. */
	public static final ReactorBlock NUCLEAR_REACTOR = CoreBlocks.register("nuclear_reactor", ReactorBlock::new, metal(3.0F),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem NUCLEAR_REACTOR_ITEM = CoreItems.register("nuclear_reactor",
			properties -> new BlockItem(NUCLEAR_REACTOR, properties), new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON));
	public static final BlockEntityType<ReactorBlockEntity> REACTOR_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("nuclear_reactor"), FabricBlockEntityTypeBuilder.create(ReactorBlockEntity::new, NUCLEAR_REACTOR).build());
	/** A chamber widens its reactor's grid by one column; hardness 2. */
	public static final ReactorChamberBlock REACTOR_CHAMBER = CoreBlocks.register("reactor_chamber", ReactorChamberBlock::new, metal(2.0F),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem REACTOR_CHAMBER_ITEM = CoreItems.register("reactor_chamber",
			properties -> new BlockItem(REACTOR_CHAMBER, properties), new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON));
	public static final BlockEntityType<ReactorChamberBlockEntity> REACTOR_CHAMBER_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("reactor_chamber"),
			FabricBlockEntityTypeBuilder.create(ReactorChamberBlockEntity::new, REACTOR_CHAMBER).build());
	/**
	 * Damage type of the hot reactor's radiation, id {@code good-old-times:radiation}; data in
	 * {@code data/good-old-times/damage_type}, armor does not stop it.
	 */
	public static final ResourceKey<DamageType> RADIATION = ResourceKey.create(Registries.DAMAGE_TYPE, GoodOldTimes.id("radiation"));
	/** The reactor's screen; the opening data is the reactor's size, which lays the grid out. */
	public static final ExtendedMenuType<ReactorMenu, Integer> REACTOR_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("nuclear_reactor"), new ExtendedMenuType<>(ReactorMenu::client, ByteBufCodecs.VAR_INT));

	/**
	 * The loops of each {@link ReactorBlock#OUTPUT_LEVEL}: silence at 0, else the reactor loop with
	 * the low, medium or high geiger counter.
	 */
	private static final List<List<SoundEvent>> REACTOR_LOOPS = List.of(
			List.of(),
			List.of(Ic2Sounds.NUCLEAR_REACTOR_LOOP, Ic2Sounds.GEIGER_LOW_EU),
			List.of(Ic2Sounds.NUCLEAR_REACTOR_LOOP, Ic2Sounds.GEIGER_MED_EU),
			List.of(Ic2Sounds.NUCLEAR_REACTOR_LOOP, Ic2Sounds.GEIGER_HIGH_EU));

	private Ic2Reactor() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, NUCLEAR_REACTOR_ITEM, REACTOR_CHAMBER_ITEM, URANIUM_CELL, NEAR_DEPLETED_URANIUM_CELL, DEPLETED_ISOTOPE_CELL,
				RE_ENRICHED_URANIUM_CELL, REACTOR_PLATING, HEAT_DISPERSER);
		Ic2Energy.EU.registerSelf(REACTOR_BLOCK_ENTITY);
		Ic2Energy.EU.registerSelf(REACTOR_CHAMBER_BLOCK_ENTITY);
		Ic2Sounds.blockLoop(NUCLEAR_REACTOR, state -> REACTOR_LOOPS.get(state.getValue(ReactorBlock.OUTPUT_LEVEL)));
	}

	/**
	 * Metal, dropped only when mined with a pickaxe; 1.2.5 left the blast resistance to follow the
	 * hardness, which {@code strength(hardness)} alone also does.
	 */
	private static BlockBehaviour.Properties metal(float hardness) {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(hardness)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}

	/**
	 * A part that wears: one per stack, with the part's maximum damage (the wear of the reactor
	 * grid is the item's damage).
	 */
	private static Item wearing(String id, ReactorPart part) {
		return CoreItems.register(id, Item::new, new Item.Properties().durability(part.maxDamage()));
	}

	private static Item plain(String id) {
		return CoreItems.register(id, Item::new, new Item.Properties());
	}

	/**
	 * The reactor part a stack is: the six items above, the coolant cell, ice and the water, lava
	 * and empty buckets; {@code null} for an empty stack or anything else, which the reactor does
	 * not take.
	 */
	public static @Nullable ReactorPart partOf(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		Item item = stack.getItem();
		for (ReactorPart part : ReactorPart.values()) {
			if (itemOf(part) == item) {
				return part;
			}
		}
		return null;
	}

	/** The item of a reactor part. */
	public static Item itemOf(ReactorPart part) {
		return switch (part) {
			case URANIUM_CELL -> URANIUM_CELL;
			case COOLANT_CELL -> Ic2Materials.COOLANT_CELL;
			case REACTOR_PLATING -> REACTOR_PLATING;
			case HEAT_DISPERSER -> HEAT_DISPERSER;
			case DEPLETED_ISOTOPE_CELL -> DEPLETED_ISOTOPE_CELL;
			case RE_ENRICHED_URANIUM_CELL -> RE_ENRICHED_URANIUM_CELL;
			case NEAR_DEPLETED_URANIUM_CELL -> NEAR_DEPLETED_URANIUM_CELL;
			case ICE -> Items.ICE;
			case WATER_BUCKET -> Items.WATER_BUCKET;
			case LAVA_BUCKET -> Items.LAVA_BUCKET;
			case EMPTY_BUCKET -> Items.BUCKET;
		};
	}
}

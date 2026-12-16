package com.goodoldtimes.ic2;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.machine.CannerRule;
import com.goodoldtimes.ic2.machine.InductionRule;
import com.goodoldtimes.ic2.machine.MachineKind;
import com.goodoldtimes.ic2.machine.MassFabricatorRule;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 processing machines; called from {@link Ic2#register()}.
 * The machines of the common cycle ({@link MachineKind}: ids from {@link MachineKind#id()}),
 * their items, the block entity type and the menu type they share; the iron furnace and the
 * machines outside the common cycle (induction furnace, canning machine, electrolyzer, mass fabricator), each with its item, block entity type
 * and menu type ({@link SpecialMachineMenu} for the latter); the three machine recipe types and their
 * serializers ({@link MachineRecipe.Process}).
 */
public final class Ic2Machines {
	/** The machines whose recipes are data, and the recipe type each reads. */
	private static final Map<MachineKind, MachineRecipe.Process> PROCESSES = Map.of(
			MachineKind.MACERATOR, MachineRecipe.Process.MACERATING,
			MachineKind.EXTRACTOR, MachineRecipe.Process.EXTRACTING,
			MachineKind.COMPRESSOR, MachineRecipe.Process.COMPRESSING);
	/** The electric machines placed by this class, in creative-tab order. */
	private static final List<MachineKind> PLACED = List.of(MachineKind.MACERATOR, MachineKind.EXTRACTOR, MachineKind.COMPRESSOR,
			MachineKind.ELECTRIC_FURNACE, MachineKind.RECYCLER);

	/** What the recycler eats without ever making scrap, id {@code good-old-times:recycler_blacklist}. */
	public static final TagKey<Item> RECYCLER_BLACKLIST = TagKey.create(Registries.ITEM, GoodOldTimes.id("recycler_blacklist"));

	private static final Map<MachineKind, MachineBlock> ELECTRIC_BLOCKS = new EnumMap<>(MachineKind.class);
	private static final Map<MachineKind, BlockItem> ELECTRIC_ITEMS = new EnumMap<>(MachineKind.class);
	private static final Map<Block, MachineKind> KIND_OF_BLOCK = new HashMap<>();

	static {
		for (MachineKind kind : PLACED) {
			MachineBlock block = CoreBlocks.register(kind.id(), properties -> new MachineBlock(ElectricMachineBlockEntity::new, properties),
					machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			ELECTRIC_BLOCKS.put(kind, block);
			KIND_OF_BLOCK.put(block, kind);
			ELECTRIC_ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new MachineBlock.MachineItem(block, kind.maxInput(), properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the electric machines of the common cycle, id {@code good-old-times:electric_machine}. */
	public static final BlockEntityType<ElectricMachineBlockEntity> ELECTRIC_MACHINE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("electric_machine"),
			FabricBlockEntityTypeBuilder.create(ElectricMachineBlockEntity::new, ELECTRIC_BLOCKS.values().toArray(Block[]::new)).build());

	/** The screen of the electric machines of the common cycle, id {@code good-old-times:electric_machine}. */
	public static final MenuType<ElectricMachineMenu> ELECTRIC_MACHINE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("electric_machine"), new MenuType<>(ElectricMachineMenu::client, FeatureFlags.VANILLA_SET));

	/** The iron furnace: burns fuel, no EU; drops itself. */
	public static final MachineBlock IRON_FURNACE = CoreBlocks.register("iron_furnace",
			properties -> new MachineBlock(IronFurnaceBlockEntity::new, properties, true), machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem IRON_FURNACE_ITEM = CoreItems.register("iron_furnace", properties -> new BlockItem(IRON_FURNACE, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The iron furnace's block entity type, id {@code good-old-times:iron_furnace}. */
	public static final BlockEntityType<IronFurnaceBlockEntity> IRON_FURNACE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("iron_furnace"),
			FabricBlockEntityTypeBuilder.create(IronFurnaceBlockEntity::new, IRON_FURNACE).build());

	/** The iron furnace's screen, id {@code good-old-times:iron_furnace}. */
	public static final MenuType<IronFurnaceMenu> IRON_FURNACE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("iron_furnace"), new MenuType<>(IronFurnaceMenu::client, FeatureFlags.VANILLA_SET));

	/** The induction furnace: heats up and smelts two stacks at once; drops an advanced machine casing. */
	public static final MachineBlock INDUCTION_FURNACE = CoreBlocks.register("induction_furnace",
			properties -> new MachineBlock(InductionFurnaceBlockEntity::new, properties), machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem INDUCTION_FURNACE_ITEM = CoreItems.register("induction_furnace",
			properties -> new MachineBlock.MachineItem(INDUCTION_FURNACE, InductionRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The induction furnace's block entity type, id {@code good-old-times:induction_furnace}. */
	public static final BlockEntityType<InductionFurnaceBlockEntity> INDUCTION_FURNACE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("induction_furnace"),
			FabricBlockEntityTypeBuilder.create(InductionFurnaceBlockEntity::new, INDUCTION_FURNACE).build());
	/** The induction furnace's screen, id {@code good-old-times:induction_furnace}. */
	public static final MenuType<SpecialMachineMenu> INDUCTION_FURNACE_MENU = specialMenu(SpecialMachineMenu.Kind.INDUCTION_FURNACE);

	/** The canning machine (food mode): food and tin cans into filled tin cans; drops a machine casing. */
	public static final MachineBlock CANNING_MACHINE = CoreBlocks.register("canning_machine",
			properties -> new MachineBlock(CanningMachineBlockEntity::new, properties), machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem CANNING_MACHINE_ITEM = CoreItems.register("canning_machine",
			properties -> new MachineBlock.MachineItem(CANNING_MACHINE, CannerRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The canning machine's block entity type, id {@code good-old-times:canning_machine}. */
	public static final BlockEntityType<CanningMachineBlockEntity> CANNING_MACHINE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("canning_machine"),
			FabricBlockEntityTypeBuilder.create(CanningMachineBlockEntity::new, CANNING_MACHINE).build());
	/** The canning machine's screen, id {@code good-old-times:canning_machine}. */
	public static final MenuType<SpecialMachineMenu> CANNING_MACHINE_MENU = specialMenu(SpecialMachineMenu.Kind.CANNING_MACHINE);

	/** The electrolyzer: works against a storage block beside it, not on the EU network; drops a machine casing. */
	public static final MachineBlock ELECTROLYZER = CoreBlocks.register("electrolyzer",
			properties -> new MachineBlock(ElectrolyzerBlockEntity::new, properties), machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	/** A plain block item: the electrolyzer takes no packet, so it has no max input to show. */
	public static final BlockItem ELECTROLYZER_ITEM = CoreItems.register("electrolyzer", properties -> new BlockItem(ELECTROLYZER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The electrolyzer's block entity type, id {@code good-old-times:electrolyzer}; not an EU node. */
	public static final BlockEntityType<ElectrolyzerBlockEntity> ELECTROLYZER_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("electrolyzer"),
			FabricBlockEntityTypeBuilder.create(ElectrolyzerBlockEntity::new, ELECTROLYZER).build());
	/** The electrolyzer's screen, id {@code good-old-times:electrolyzer}. */
	public static final MenuType<SpecialMachineMenu> ELECTROLYZER_MENU = specialMenu(SpecialMachineMenu.Kind.ELECTROLYZER);

	/**
	 * The mass fabricator: EU into UU-matter, amplified by scrap; drops an advanced machine casing.
	 * No crafting recipe yet (it needs the lapotron crystal of ic2-electric-items): the creative tab
	 * has it.
	 */
	public static final MachineBlock MASS_FABRICATOR = CoreBlocks.register("mass_fabricator",
			properties -> new MachineBlock.Fabricator(MassFabricatorBlockEntity::new, properties), machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem MASS_FABRICATOR_ITEM = CoreItems.register("mass_fabricator",
			properties -> new MachineBlock.MachineItem(MASS_FABRICATOR, MassFabricatorRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The mass fabricator's block entity type, id {@code good-old-times:mass_fabricator}. */
	public static final BlockEntityType<MassFabricatorBlockEntity> MASS_FABRICATOR_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("mass_fabricator"),
			FabricBlockEntityTypeBuilder.create(MassFabricatorBlockEntity::new, MASS_FABRICATOR).build());
	/** The mass fabricator's screen, id {@code good-old-times:mass_fabricator}. */
	public static final MenuType<SpecialMachineMenu> MASS_FABRICATOR_MENU = specialMenu(SpecialMachineMenu.Kind.MASS_FABRICATOR);

	private Ic2Machines() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, IRON_FURNACE_ITEM);
		for (MachineKind kind : PLACED) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ELECTRIC_ITEMS.get(kind));
		}
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, INDUCTION_FURNACE_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, CANNING_MACHINE_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ELECTROLYZER_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, MASS_FABRICATOR_ITEM);
		Ic2Energy.EU.registerSelf(INDUCTION_FURNACE_ENTITY);
		Ic2Energy.EU.registerSelf(CANNING_MACHINE_ENTITY);
		Ic2Energy.EU.registerSelf(MASS_FABRICATOR_ENTITY);
		for (MachineRecipe.Process process : MachineRecipe.Process.values()) {
			Registry.register(BuiltInRegistries.RECIPE_TYPE, process.id(), process.type());
			Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, process.id(), process.serializer());
		}
		Ic2Energy.EU.registerSelf(ELECTRIC_MACHINE);
	}

	/** The electric machines this class places, in creative-tab order. */
	public static List<MachineKind> electricKinds() {
		return PLACED;
	}

	public static MachineBlock electricBlock(MachineKind kind) {
		return ELECTRIC_BLOCKS.get(kind);
	}

	public static BlockItem electricItem(MachineKind kind) {
		return ELECTRIC_ITEMS.get(kind);
	}

	/** The machine of an electric machine block; the macerator for any other block. */
	static MachineKind electricKind(Block block) {
		return KIND_OF_BLOCK.getOrDefault(block, MachineKind.MACERATOR);
	}

	/** The recipe type a machine reads, or null for a machine whose work is no machine recipe. */
	static MachineRecipe.@Nullable Process process(MachineKind kind) {
		return PROCESSES.get(kind);
	}

	/** The menu type of a machine outside the common cycle, registered under the machine's id. */
	private static MenuType<SpecialMachineMenu> specialMenu(SpecialMachineMenu.Kind kind) {
		return Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(kind.id()),
				new MenuType<>((containerId, inventory) -> SpecialMachineMenu.client(kind, containerId, inventory), FeatureFlags.VANILLA_SET));
	}

	/** The machines of 1.2.5: hardness 2 (blast resistance following it), metal, dropped only when mined with a pickaxe. */
	private static BlockBehaviour.Properties machineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(2.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}
}

package com.goodoldtimes.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

import com.goodoldtimes.buildcraft.ArchitectBlock;
import com.goodoldtimes.buildcraft.ArchitectBlockEntity;
import com.goodoldtimes.buildcraft.ArchitectMenu;
import com.goodoldtimes.buildcraft.BlueprintBlockRules;
import com.goodoldtimes.buildcraft.BlueprintLibraryBlockEntity;
import com.goodoldtimes.buildcraft.BlueprintLibraryMenu;
import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.LandMarkBlock;
import com.goodoldtimes.buildcraft.BlueprintCell;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BlueprintStore;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.buildcraft.BuilderBlock;
import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.builders.BlueprintName;
import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachines;
import com.goodoldtimes.buildcraft.Ic2BlueprintRules;
import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2Mining;
import com.goodoldtimes.ic2.Ic2Personal;
import com.goodoldtimes.ic2.Ic2Reactor;
import com.goodoldtimes.ic2.Ic2Terraformer;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.FoamWallBlock;
import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.LuminatorBlock;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.ScaffoldBlock;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.machine.MachineKind;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** In-world checks of the blueprints, the architect and the library of BuildCraft Builders. */
public class BuildCraftBlueprintGameTests {
	private static final BlockPos FROM = new BlockPos(1, 1, 1);
	private static final BlockPos TO = new BlockPos(5, 1, 1);

	/** A barrel with items is captured and built elsewhere holding the same items (owner decision 1). */
	@GameTest
	public void defaultRuleCopiesStateAndBlockEntityData(GameTestHelper helper) {
		BlockState state = Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
		helper.setBlock(FROM, state);
		BarrelBlockEntity barrel = helper.getBlockEntity(FROM, BarrelBlockEntity.class);
		ItemStack first = new ItemStack(Items.EMERALD, 7);
		ItemStack last = new ItemStack(Items.APPLE, 13);
		barrel.setItem(0, first.copy());
		barrel.setItem(26, last.copy());
		ServerLevel level = helper.getLevel();

		BlueprintCell cell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));
		check(helper, cell != null && cell.state() == state, "captured " + cell);
		check(helper, cell.hasBlockEntityData(), "no block entity data captured");
		List<ItemStack> cost = BlueprintBlockRules.requirements(cell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.BARREL)), "cost " + cost);
		check(helper, BlueprintBlockRules.valid(cell, level, helper.absolutePos(FROM)), "the barrel is not valid where it stands");
		check(helper, !BlueprintBlockRules.valid(cell, level, helper.absolutePos(TO)), "air is valid for a barrel");

		BlueprintBlockRules.build(cell, level, helper.absolutePos(TO));
		helper.assertBlockState(TO, built -> built == state, built -> Component.literal("built " + built));
		BarrelBlockEntity copy = helper.getBlockEntity(TO, BarrelBlockEntity.class);
		check(helper, ItemStack.matches(copy.getItem(0), first), "slot 0 holds " + copy.getItem(0));
		check(helper, ItemStack.matches(copy.getItem(26), last), "slot 26 holds " + copy.getItem(26));
		check(helper, ItemStack.matches(barrel.getItem(0), first), "the captured barrel lost its items");
		helper.succeed();
	}

	/** One left turn of a blueprint turns a furnace facing north to face east (one turn of the original). */
	@GameTest
	public void oneLeftTurnTurnsAFurnaceFromNorthToEast(GameTestHelper helper) {
		helper.setBlock(FROM, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, Direction.NORTH));
		BlueprintCell cell = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(FROM));
		BlueprintCell turned = BlueprintBlockRules.rotateLeft(cell);
		Direction facing = turned.state().getValue(AbstractFurnaceBlock.FACING);
		check(helper, facing == Direction.EAST, "turned furnace faces " + facing);
		helper.succeed();
	}

	/** A chest with items is captured with them, built at its new place empty, and costs one chest. */
	@GameTest
	public void chestIsBuiltEmpty(GameTestHelper helper) {
		helper.setBlock(FROM, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
		helper.getBlockEntity(FROM, ChestBlockEntity.class).setItem(3, new ItemStack(Items.DIAMOND, 5));
		ServerLevel level = helper.getLevel();

		BlueprintCell cell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));
		List<ItemStack> cost = BlueprintBlockRules.requirements(cell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.CHEST)), "cost " + cost);

		BlueprintBlockRules.build(cell, level, helper.absolutePos(TO));
		helper.assertBlockProperty(TO, ChestBlock.FACING, Direction.EAST);
		check(helper, helper.getBlockEntity(TO, ChestBlockEntity.class).isEmpty(), "the built chest is not empty");
		check(helper, !helper.getBlockEntity(FROM, ChestBlockEntity.class).isEmpty(), "the captured chest was emptied");
		helper.succeed();
	}

	/** The lower half of a door builds both halves and costs one door; the upper half is ignored and free. */
	@GameTest
	public void doorIsBuiltOnceFromItsLowerHalf(GameTestHelper helper) {
		helper.setBlock(FROM.below(), Blocks.STONE);
		helper.setBlock(TO.below(), Blocks.STONE);
		BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
		helper.setBlock(FROM, lower);
		helper.setBlock(FROM.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		ServerLevel level = helper.getLevel();

		BlueprintCell lowerCell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));
		BlueprintCell upperCell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM.above()));
		check(helper, !BlueprintBlockRules.ignored(lowerCell), "the lower half is ignored");
		check(helper, BlueprintBlockRules.ignored(upperCell), "the upper half is not ignored");
		check(helper, BlueprintBlockRules.requirements(upperCell).isEmpty(), "the upper half costs " + BlueprintBlockRules.requirements(upperCell));
		List<ItemStack> cost = BlueprintBlockRules.requirements(lowerCell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.OAK_DOOR)), "cost " + cost);

		BlueprintBlockRules.build(upperCell, level, helper.absolutePos(TO.above()));
		helper.assertBlockPresent(Blocks.AIR, TO.above());
		BlueprintBlockRules.build(lowerCell, level, helper.absolutePos(TO));
		helper.assertBlockState(TO, state -> state == lower, state -> Component.literal("lower " + state));
		helper.assertBlockState(TO.above(), state -> state == lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
				state -> Component.literal("upper " + state));
		helper.succeed();
	}

	/** Flowing water is ignored, valid anywhere and free; a source costs a water bucket and is built as a source. */
	@GameTest
	public void flowingWaterIsIgnored(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlueprintCell flowing = BlueprintCell.of(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
		check(helper, BlueprintBlockRules.ignored(flowing), "flowing water is not ignored");
		check(helper, BlueprintBlockRules.valid(flowing, level, helper.absolutePos(TO)), "flowing water is not valid over air");
		check(helper, BlueprintBlockRules.requirements(flowing).isEmpty(), "flowing water costs " + BlueprintBlockRules.requirements(flowing));
		BlueprintBlockRules.build(flowing, level, helper.absolutePos(TO));
		helper.assertBlockPresent(Blocks.AIR, TO);

		BlueprintCell source = BlueprintCell.of(Blocks.WATER.defaultBlockState());
		check(helper, !BlueprintBlockRules.ignored(source), "a source is ignored");
		check(helper, !BlueprintBlockRules.valid(source, level, helper.absolutePos(TO)), "a source is valid over air");
		List<ItemStack> cost = BlueprintBlockRules.requirements(source);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.WATER_BUCKET)), "cost " + cost);
		BlueprintBlockRules.build(source, level, helper.absolutePos(TO));
		check(helper, BlueprintBlockRules.valid(source, level, helper.absolutePos(TO)), "the built source is not valid");
		helper.succeed();
	}

	/**
	 * A template and a blueprint stored, written to disk through the store's type (null data fixer)
	 * and read back keep their numbers, names, content and the library; the names follow the
	 * original's rule and an oversized box is refused.
	 */
	@GameTest
	public void storeKeepsABlueprintAcrossEncodeAndDecode(GameTestHelper helper) throws IOException {
		ServerLevel level = helper.getLevel();
		helper.setBlock(FROM, Blocks.BARREL);
		helper.getBlockEntity(FROM, BarrelBlockEntity.class).setItem(2, new ItemStack(Items.REDSTONE, 9));
		BlueprintCell barrel = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));

		Blueprint<Boolean> template = Blueprint.captureTemplate(2, 1, 3, (x, y, z) -> x == 1 || z == 0, false);
		template.setName("walls");
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 2, 2, 1);
		blueprint.set(0, 0, 0, barrel);
		blueprint.set(1, 0, 0, BlueprintCell.of(Blocks.STONE.defaultBlockState()));
		blueprint.set(1, 1, 0, BlueprintCell.of(Blocks.STONE.defaultBlockState()));
		blueprint.setAnchor(1, 0, 0);
		blueprint.setName("walls");

		BlueprintStore store = new BlueprintStore();
		UUID player = UUID.fromString("00000000-0000-0000-0000-000000000042");
		// The player's list is created before anything is stored, so it starts empty.
		check(helper, store.library(player).isEmpty(), "a new library in an empty store is not empty");
		check(helper, store.store(template).equals(OptionalInt.of(1)), "template not stored as 1");
		check(helper, store.store(blueprint).equals(OptionalInt.of(2)), "blueprint not stored as 2");
		check(helper, store.store(new Blueprint<Boolean>(Blueprint.Kind.TEMPLATE, 1, 1, 1)).equals(OptionalInt.of(3)), "third not stored as 3");
		check(helper, store.store(new Blueprint<Boolean>(Blueprint.Kind.TEMPLATE, 65, 1, 1)).isEmpty(), "65 cells long was stored");
		check(helper, store.addToLibrary(player, 2) && store.addToLibrary(player, 1), "library refused a stored number");
		check(helper, !store.addToLibrary(player, 99), "library took a number the store does not have");

		RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		CompoundTag file = new CompoundTag();
		file.put("data", BlueprintStore.TYPE.codec().encodeStart(ops, store).getOrThrow());
		NbtUtils.addCurrentDataVersion(file);
		Path path = level.getServer().getWorldPath(LevelResource.ROOT).resolve("good-old-times-blueprint-store-test.dat");
		NbtIo.writeCompressed(file, path);
		CompoundTag read = level.getDataStorage().readTagFromDisk(path, BlueprintStore.TYPE.dataFixType(),
				SharedConstants.getCurrentVersion().dataVersion().version());
		Files.delete(path);
		BlueprintStore loaded = BlueprintStore.TYPE.codec().parse(ops, read.get("data")).getOrThrow();

		BlueprintStore.Entry first = loaded.get(1).orElseThrow();
		check(helper, first.kind() == Blueprint.Kind.TEMPLATE && first.name().equals("walls"), "entry 1: " + first.kind() + " " + first.name());
		check(helper, first.template().equals(template), "the template changed");
		BlueprintStore.Entry second = loaded.get(2).orElseThrow();
		check(helper, second.kind() == Blueprint.Kind.BLUEPRINT && second.name().equals("walls_0"), "entry 2: " + second.kind() + " " + second.name());
		Blueprint<BlueprintCell> back = second.blueprint();
		check(helper, back.equals(blueprint), "the blueprint changed");
		check(helper, back.get(0, 1, 0) == null, "air came back as " + back.get(0, 1, 0));
		check(helper, back.get(0, 0, 0).hasBlockEntityData(), "the barrel lost its data");
		check(helper, loaded.get(3).orElseThrow().name().equals(BlueprintStore.UNNAMED), "entry 3 named " + loaded.get(3).orElseThrow().name());
		List<String> library = loaded.library(player).stream().map(BlueprintStore.Entry::name).toList();
		check(helper, library.equals(List.of("walls", "walls_0")), "library " + library);
		check(helper, loaded.store(template).equals(OptionalInt.of(4)), "the numbering restarted");
		check(helper, BlueprintStore.get(level.getServer()) != null, "no store in the overworld");
		helper.succeed();
	}

	/**
	 * A blank item has no component; a written one carries the number and the name through a save
	 * of the stack, and its tooltip shows the name. Both items stack to 1.
	 */
	@GameTest
	public void writtenItemCarriesNumberAndName(GameTestHelper helper) {
		ItemStack blank = new ItemStack(BuildCraftBlueprints.BLUEPRINT);
		check(helper, BlueprintItem.isBlank(blank) && BlueprintItem.written(blank).isEmpty(), "a new blueprint is not blank");
		check(helper, !blank.has(BlueprintItem.WRITTEN), "a blank item has the component");
		check(helper, blank.getMaxStackSize() == 1 && new ItemStack(BuildCraftBlueprints.TEMPLATE).getMaxStackSize() == 1, "stacks above 1");
		check(helper, BuildCraftBlueprints.TEMPLATE.kind() == Blueprint.Kind.TEMPLATE
				&& BuildCraftBlueprints.BLUEPRINT.kind() == Blueprint.Kind.BLUEPRINT, "wrong kinds");
		check(helper, !BlueprintItem.isBlank(new ItemStack(Items.PAPER)), "paper is a blank blueprint");

		ItemStack written = new ItemStack(BuildCraftBlueprints.TEMPLATE);
		BlueprintItem.write(written, 7, "casa_0");
		check(helper, !BlueprintItem.isBlank(written), "a written template is blank");

		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		ItemStack back = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, written).getOrThrow()).getOrThrow();
		BlueprintItem.Written read = BlueprintItem.written(back).orElseThrow();
		check(helper, read.number() == 7 && read.name().equals("casa_0"), "read back " + read);

		List<Component> tooltip = new ArrayList<>();
		back.getItem().appendHoverText(back, Item.TooltipContext.of(helper.getLevel()), TooltipDisplay.DEFAULT, tooltip::add, TooltipFlag.NORMAL);
		check(helper, tooltip.size() == 1 && tooltip.get(0).getString().equals("casa_0"), "tooltip " + tooltip);
		helper.succeed();
	}

	/**
	 * A saved store holding a requirement with an unknown item id and a malformed entry still
	 * loads: the stack and the bad entry are dropped, every other entry and the library are kept.
	 */
	@GameTest
	public void storeWithAnUnknownItemKeepsTheOtherEntries(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 2);
		blueprint.set(0, 0, 0, new BlueprintCell(Blocks.GRAVEL.defaultBlockState(), null, List.of(new ItemStack(Items.FLINT))));
		blueprint.set(0, 0, 1, BlueprintCell.of(Blocks.STONE.defaultBlockState()));
		blueprint.setName("road");
		Blueprint<Boolean> template = Blueprint.captureTemplate(1, 1, 1, (x, y, z) -> true, false);
		BlueprintStore store = new BlueprintStore();
		store.store(blueprint);
		store.store(template);
		UUID player = UUID.fromString("00000000-0000-0000-0000-000000000043");
		store.addToLibrary(player, 1);
		store.addToLibrary(player, 2);

		RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		CompoundTag data = (CompoundTag) BlueprintStore.CODEC.encodeStart(ops, store).getOrThrow();
		CompoundTag gravel = data.getListOrEmpty("entries").getCompoundOrEmpty(0).getListOrEmpty("palette").getCompoundOrEmpty(0);
		gravel.getListOrEmpty("requirements").getCompoundOrEmpty(0).putString("id", "good-old-times:no_such_item");
		data.getListOrEmpty("entries").add(new CompoundTag());
		BlueprintStore loaded = BlueprintStore.CODEC.parse(ops, data).getOrThrow();

		Blueprint<BlueprintCell> back = loaded.get(1).orElseThrow().blueprint();
		BlueprintCell cell = back.get(0, 0, 0);
		check(helper, cell != null && cell.state().is(Blocks.GRAVEL) && cell.requirements().isEmpty(), "gravel cell read as " + cell);
		check(helper, back.get(0, 0, 1) != null && back.get(0, 0, 1).state().is(Blocks.STONE), "stone cell read as " + back.get(0, 0, 1));
		check(helper, loaded.get(2).orElseThrow().template().equals(template), "the template was lost");
		check(helper, loaded.library(player).size() == 2, "library " + loaded.library(player).size());
		check(helper, BlueprintStore.CODEC.encodeStart(ops, loaded).isSuccess(), "the loaded store does not save");
		helper.succeed();
	}

	/** The foot of a bed builds the foot and the head in front of it and costs one bed; the head is ignored and free. */
	@GameTest
	public void bedIsBuiltOnceFromItsFoot(GameTestHelper helper) {
		BlockState foot = Blocks.BED.red().defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST)
				.setValue(AbstractBedBlock.PART, BedPart.FOOT);
		BlockState head = foot.setValue(AbstractBedBlock.PART, BedPart.HEAD);
		BlueprintCell footCell = BlueprintCell.of(foot);
		BlueprintCell headCell = BlueprintCell.of(head);
		check(helper, BlueprintBlockRules.ignored(headCell) && BlueprintBlockRules.requirements(headCell).isEmpty(), "the head is built or costs");
		List<ItemStack> cost = BlueprintBlockRules.requirements(footCell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.BED.red())), "cost " + cost);

		ServerLevel level = helper.getLevel();
		BlueprintBlockRules.build(headCell, level, helper.absolutePos(FROM));
		helper.assertBlockPresent(Blocks.AIR, FROM);
		BlueprintBlockRules.build(footCell, level, helper.absolutePos(FROM));
		helper.assertBlockState(FROM, state -> state == foot, state -> Component.literal("foot " + state));
		helper.assertBlockState(FROM.east(), state -> state == head, state -> Component.literal("head " + state));
		helper.succeed();
	}

	/** An extended piston is built retracted and costs one piston. */
	@GameTest
	public void pistonIsBuiltRetracted(GameTestHelper helper) {
		BlockState extended = Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP)
				.setValue(PistonBaseBlock.EXTENDED, true);
		BlueprintCell cell = BlueprintCell.of(extended);
		List<ItemStack> cost = BlueprintBlockRules.requirements(cell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.PISTON)), "cost " + cost);
		BlueprintBlockRules.build(cell, helper.getLevel(), helper.absolutePos(TO));
		helper.assertBlockState(TO, state -> state == extended.setValue(PistonBaseBlock.EXTENDED, false),
				state -> Component.literal("built " + state));
		helper.succeed();
	}

	/** A grass block costs dirt, is built as dirt, and is valid on dirt, grass or farmland only. */
	@GameTest
	public void dirtLikeBlocksCostAndBuildDirt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlueprintCell grass = BlueprintCell.of(Blocks.GRASS_BLOCK.defaultBlockState());
		List<ItemStack> cost = BlueprintBlockRules.requirements(grass);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.DIRT)), "cost " + cost);
		BlueprintBlockRules.build(grass, level, helper.absolutePos(TO));
		helper.assertBlockPresent(Blocks.DIRT, TO);
		check(helper, BlueprintBlockRules.valid(grass, level, helper.absolutePos(TO)), "not valid on dirt");
		helper.setBlock(TO, Blocks.FARMLAND);
		check(helper, BlueprintBlockRules.valid(grass, level, helper.absolutePos(TO)), "not valid on farmland");
		helper.setBlock(TO, Blocks.STONE);
		check(helper, !BlueprintBlockRules.valid(grass, level, helper.absolutePos(TO)), "valid on stone");
		helper.succeed();
	}

	/** A cell whose block id no longer exists reads as air, and a stored blueprint reads it as nothing. */
	@GameTest
	public void unknownBlockReadsAsNothing(GameTestHelper helper) {
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		CompoundTag cellTag = (CompoundTag) BlueprintCell.CODEC.encodeStart(ops, BlueprintCell.of(Blocks.STONE.defaultBlockState())).getOrThrow();
		cellTag.getCompoundOrEmpty("state").putString("id", "good-old-times:no_such_block");
		BlueprintCell cell = BlueprintCell.CODEC.parse(ops, cellTag).getOrThrow();
		check(helper, cell.state().isAir(), "unknown block read as " + cell.state());

		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 2);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.STONE.defaultBlockState()));
		blueprint.set(0, 0, 1, BlueprintCell.of(Blocks.GLASS.defaultBlockState()));
		BlueprintStore store = new BlueprintStore();
		store.store(blueprint);
		CompoundTag data = (CompoundTag) BlueprintStore.CODEC.encodeStart(ops, store).getOrThrow();
		data.getListOrEmpty("entries").getCompoundOrEmpty(0).getListOrEmpty("palette").getCompoundOrEmpty(0)
				.getCompoundOrEmpty("state").putString("id", "good-old-times:no_such_block");
		Blueprint<BlueprintCell> back = BlueprintStore.CODEC.parse(ops, data).getOrThrow().get(1).orElseThrow().blueprint();
		check(helper, back.get(0, 0, 0) == null, "unknown block kept as " + back.get(0, 0, 0));
		check(helper, back.get(0, 0, 1) != null && back.get(0, 0, 1).state().is(Blocks.GLASS), "glass read as " + back.get(0, 0, 1));
		helper.succeed();
	}

	/** The architect table, west of the origin mark of a 3 x 2 x 3 box (x 1 to 3, y 2 to 3, z 1 to 3). */
	private static final BlockPos ARCHITECT = new BlockPos(0, 2, 1);
	/** The two blocks inside the marked box. */
	private static final BlockPos BOXED_STONE = new BlockPos(2, 2, 2);
	private static final BlockPos BOXED_GLASS = new BlockPos(3, 3, 3);

	/**
	 * Four land marks linked into the box x 1 to 3, y 2 to 3, z 1 to 3 (origin, x, z on stone; the
	 * y mark on a wall west of it), a stone and a glass inside, and an architect table whose front
	 * looks west (no turn) beside the origin. Returns the table.
	 */
	private static ArchitectBlockEntity markedArchitect(GameTestHelper helper) {
		BlockPos origin = new BlockPos(1, 2, 1);
		for (BlockPos mark : new BlockPos[] { origin, new BlockPos(3, 2, 1), new BlockPos(1, 2, 3) }) {
			helper.setBlock(mark.below(), Blocks.STONE);
			helper.setBlock(mark, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.UP));
		}
		BlockPos onY = origin.above();
		helper.setBlock(onY.west(), Blocks.STONE);
		helper.setBlock(onY, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.EAST));
		helper.useBlock(origin, helper.makeMockPlayer(GameType.SURVIVAL));
		helper.setBlock(BOXED_STONE, Blocks.STONE);
		helper.setBlock(BOXED_GLASS, Blocks.GLASS);
		helper.setBlock(ARCHITECT, BuildCraftBlueprints.ARCHITECT_TABLE.defaultBlockState().setValue(ArchitectBlock.FACING, Direction.WEST));
		return helper.getBlockEntity(ARCHITECT, ArchitectBlockEntity.class);
	}

	/** The entry the written item of the table's slot 1 points to; fails while slot 1 is empty. */
	private static BlueprintStore.Entry written(GameTestHelper helper, ArchitectBlockEntity table) {
		ItemStack out = table.getItem(ArchitectBlockEntity.OUTPUT_SLOT);
		BlueprintItem.Written written = BlueprintItem.written(out).orElseThrow(() -> helper.assertionException(
				Component.literal("slot 1 holds " + out + " after " + table.computingTime() + " ticks")));
		return BlueprintStore.get(helper.getLevel().getServer()).get(written.number()).orElseThrow();
	}

	/**
	 * A blank blueprint in a table beside a marked box: the marks are taken out on the first tick;
	 * not before 200 ticks of computing, slot 1 holds the written blueprint, slot 0 is empty, and
	 * the stored cells are the stone and the glass, at their places in the box.
	 */
	@GameTest(maxTicks = 300)
	public void architectWritesABlueprintOfTheMarkedBox(GameTestHelper helper) {
		ArchitectBlockEntity table = markedArchitect(helper);
		table.setItem(ArchitectBlockEntity.INPUT_SLOT, new ItemStack(BuildCraftBlueprints.BLUEPRINT));
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 2, 1));
					check(helper, BlueprintItem.isBlank(table.getItem(ArchitectBlockEntity.INPUT_SLOT)), "slot 0 lost its blank blueprint");
					check(helper, table.box() != null && table.box().sizeX() == 3 && table.box().sizeY() == 2 && table.box().sizeZ() == 3,
							"box " + table.box());
					check(helper, table.isComputing(), "the table is not computing");
				})
				.thenExecuteAfter(190, () -> check(helper, table.getItem(ArchitectBlockEntity.OUTPUT_SLOT).isEmpty(), "written before 200 ticks"))
				.thenWaitUntil(() -> written(helper, table))
				.thenExecute(() -> {
					BlueprintStore.Entry entry = written(helper, table);
					check(helper, table.getItem(ArchitectBlockEntity.INPUT_SLOT).isEmpty(), "slot 0 still holds " + table.getItem(0));
					check(helper, entry.kind() == Blueprint.Kind.BLUEPRINT, "stored a " + entry.kind());
					Blueprint<BlueprintCell> blueprint = entry.blueprint();
					check(helper, blueprint.sizeX() == 3 && blueprint.sizeY() == 2 && blueprint.sizeZ() == 3, "size "
							+ blueprint.sizeX() + "x" + blueprint.sizeY() + "x" + blueprint.sizeZ());
					int cells = 0;
					for (int x = 0; x < 3; x++) {
						for (int y = 0; y < 2; y++) {
							for (int z = 0; z < 3; z++) {
								cells += blueprint.get(x, y, z) == null ? 0 : 1;
							}
						}
					}
					check(helper, cells == 2, cells + " cells stored");
					check(helper, blueprint.get(1, 0, 1) != null && blueprint.get(1, 0, 1).state().is(Blocks.STONE), "stone cell " + blueprint.get(1, 0, 1));
					check(helper, blueprint.get(2, 1, 2) != null && blueprint.get(2, 1, 2).state().is(Blocks.GLASS), "glass cell " + blueprint.get(2, 1, 2));
					check(helper, blueprint.anchorX() == -1 && blueprint.anchorY() == 0 && blueprint.anchorZ() == 0,
							"anchor " + blueprint.anchorX() + "," + blueprint.anchorY() + "," + blueprint.anchorZ());
					check(helper, table.lastTemplateId() == entry.number(), "lastTemplateId " + table.lastTemplateId());
				})
				.thenSucceed();
	}

	/** Under redstone power a blank template marks the 16 empty cells of the box and leaves the two blocks unmarked. */
	@GameTest(maxTicks = 300)
	public void architectUnderRedstoneWritesTheInvertedTemplate(GameTestHelper helper) {
		ArchitectBlockEntity table = markedArchitect(helper);
		helper.setBlock(ARCHITECT.north(), Blocks.REDSTONE_BLOCK);
		table.setItem(ArchitectBlockEntity.INPUT_SLOT, new ItemStack(BuildCraftBlueprints.TEMPLATE));
		helper.startSequence()
				.thenWaitUntil(() -> written(helper, table))
				.thenExecute(() -> {
					BlueprintStore.Entry entry = written(helper, table);
					check(helper, entry.kind() == Blueprint.Kind.TEMPLATE, "stored a " + entry.kind());
					check(helper, table.getItem(ArchitectBlockEntity.OUTPUT_SLOT).is(BuildCraftBlueprints.TEMPLATE), "slot 1 holds "
							+ table.getItem(ArchitectBlockEntity.OUTPUT_SLOT));
					Blueprint<Boolean> template = entry.template();
					int marked = 0;
					for (int x = 0; x < 3; x++) {
						for (int y = 0; y < 2; y++) {
							for (int z = 0; z < 3; z++) {
								marked += Boolean.TRUE.equals(template.get(x, y, z)) ? 1 : 0;
							}
						}
					}
					check(helper, marked == 16, marked + " cells marked");
					check(helper, !template.get(1, 0, 1) && !template.get(2, 1, 2), "a block cell is marked");
				})
				.thenSucceed();
	}

	/**
	 * Two captures of the same box with the same name are both stored: two numbers, the second
	 * named with the suffix _0, as the pack never reused a number.
	 */
	@GameTest(maxTicks = 600)
	public void architectStoresEveryCaptureAnew(GameTestHelper helper) {
		ArchitectBlockEntity table = markedArchitect(helper);
		String name = "anew" + UUID.randomUUID().toString().substring(0, 8);
		table.setName(" " + name + "\n");
		check(helper, table.name().equals(name), "name kept as " + table.name());
		table.setItem(ArchitectBlockEntity.INPUT_SLOT, new ItemStack(BuildCraftBlueprints.TEMPLATE));
		int[] first = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> written(helper, table))
				.thenExecute(() -> {
					BlueprintStore.Entry entry = written(helper, table);
					check(helper, entry.name().equals(name), "first named " + entry.name());
					first[0] = entry.number();
					table.removeItemNoUpdate(ArchitectBlockEntity.OUTPUT_SLOT);
					table.setItem(ArchitectBlockEntity.INPUT_SLOT, new ItemStack(BuildCraftBlueprints.TEMPLATE));
					check(helper, table.isComputing() && table.computingTime() == 0, "the second capture did not start");
				})
				.thenWaitUntil(() -> written(helper, table))
				.thenExecute(() -> {
					BlueprintStore.Entry second = written(helper, table);
					check(helper, second.number() != first[0], "the number " + first[0] + " was reused");
					check(helper, second.name().equals(name + "_0"), "second named " + second.name());
					BlueprintStore.Entry kept = BlueprintStore.get(helper.getLevel().getServer()).get(first[0]).orElseThrow();
					check(helper, kept.template().equals(second.template()), "the two captures differ");
				})
				.thenSucceed();
	}

	/**
	 * A player's list, created the first time it is asked for, holds every entry stored so far; an
	 * entry stored afterwards is not in it. A list the player emptied stays empty across a save.
	 */
	@GameTest
	public void firstLibraryOfAPlayerListsEveryStoredBlueprint(GameTestHelper helper) {
		BlueprintStore store = new BlueprintStore();
		int first = store.store(Blueprint.captureTemplate(1, 1, 1, (x, y, z) -> true, false)).orElseThrow();
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.STONE.defaultBlockState()));
		blueprint.setName("pedra");
		int second = store.store(blueprint).orElseThrow();
		UUID player = UUID.fromString("00000000-0000-0000-0000-000000000044");
		List<Integer> listed = store.library(player).stream().map(BlueprintStore.Entry::number).sorted().toList();
		check(helper, listed.equals(List.of(first, second)), "first library " + listed);
		int third = store.store(Blueprint.captureTemplate(1, 1, 1, (x, y, z) -> false, false)).orElseThrow();
		check(helper, store.library(player).stream().noneMatch(entry -> entry.number() == third), "a later entry joined the library");
		check(helper, store.addToLibrary(player, third) && store.library(player).size() == 3, "the library block could not add the later entry");

		UUID emptied = UUID.fromString("00000000-0000-0000-0000-000000000045");
		for (int number : new int[] { first, second, third }) {
			check(helper, store.removeFromLibrary(emptied, number), "entry " + number + " was not in a new library");
		}
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		BlueprintStore loaded = BlueprintStore.CODEC.parse(ops, BlueprintStore.CODEC.encodeStart(ops, store).getOrThrow()).getOrThrow();
		check(helper, loaded.library(emptied).isEmpty(), "an emptied library came back with " + loaded.library(emptied).size());
		check(helper, loaded.library(player).size() == 3, "the library came back with " + loaded.library(player).size());
		helper.succeed();
	}

	/**
	 * The name payload's receiver: a player whose open menu is not an architect table's changes no
	 * table; with the table's menu open, the typed name is cleaned and kept by the table.
	 */
	@GameTest
	public void nameReachesOnlyTheOpenArchitectTable(GameTestHelper helper) {
		helper.setBlock(ARCHITECT, BuildCraftBlueprints.ARCHITECT_TABLE);
		ArchitectBlockEntity table = helper.getBlockEntity(ARCHITECT, ArchitectBlockEntity.class);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.containerMenu = player.inventoryMenu;
		BuildCraftBlueprints.applyName(player, "ignored");
		check(helper, table.name().isEmpty(), "the inventory menu named the table " + table.name());

		player.containerMenu = ArchitectMenu.server(7, player.getInventory(), table);
		BuildCraftBlueprints.applyName(player, "  torre\u0000 alta\n ");
		check(helper, table.name().equals("torre alta"), "the table kept " + table.name());
		BuildCraftBlueprints.applyName(player, "x".repeat(100));
		check(helper, table.name().equals("x".repeat(88)), "the table kept " + table.name().length() + " characters");
		player.containerMenu = player.inventoryMenu;

		int limit = BuildCraftBlueprints.BlueprintNamePayload.MAX_SENT_LENGTH;
		ByteBuf buffer = Unpooled.buffer();
		BuildCraftBlueprints.BlueprintNamePayload.CODEC.encode(buffer, new BuildCraftBlueprints.BlueprintNamePayload("n".repeat(limit)));
		check(helper, BuildCraftBlueprints.BlueprintNamePayload.CODEC.decode(buffer).name().length() == limit, "a name at the limit did not pass");
		boolean refused = false;
		try {
			BuildCraftBlueprints.BlueprintNamePayload.CODEC.encode(Unpooled.buffer(),
					new BuildCraftBlueprints.BlueprintNamePayload("n".repeat(limit + 1)));
		} catch (RuntimeException expected) {
			refused = true;
		}
		check(helper, refused && limit >= 2 * BlueprintName.MAX_LENGTH, "a name above " + limit + " characters was carried");
		helper.succeed();
	}

	private static final BlockPos LIBRARY = new BlockPos(1, 1, 1);

	/**
	 * A written blueprint put in slot 0 of a library opened by a player waits 100 ticks, moves to
	 * slot 1 and its entry joins that player's list.
	 */
	@GameTest(maxTicks = 200)
	public void libraryTakesABlueprintIntoThePlayersList(GameTestHelper helper) {
		helper.setBlock(LIBRARY, BuildCraftBlueprints.BLUEPRINT_LIBRARY);
		BlueprintLibraryBlockEntity library = helper.getBlockEntity(LIBRARY, BlueprintLibraryBlockEntity.class);
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.useBlock(LIBRARY, player);
		check(helper, player.getUUID().equals(library.user()), "the user is " + library.user());

		BlueprintStore store = BlueprintStore.get(helper.getLevel().getServer());
		store.library(player.getUUID());
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.GLASS.defaultBlockState()));
		int number = store.store(blueprint).orElseThrow();
		check(helper, store.library(player.getUUID()).stream().noneMatch(entry -> entry.number() == number), "listed before the library took it");
		ItemStack written = new ItemStack(BuildCraftBlueprints.BLUEPRINT);
		BlueprintItem.write(written, number, store.get(number).orElseThrow().name());
		library.setItem(BlueprintLibraryBlockEntity.IN_SLOT, written);
		helper.startSequence()
				.thenExecuteAfter(90, () -> check(helper, library.getItem(BlueprintLibraryBlockEntity.STORED_SLOT).isEmpty(), "moved before 100 ticks"))
				.thenWaitUntil(() -> check(helper, !library.getItem(BlueprintLibraryBlockEntity.STORED_SLOT).isEmpty(), "slot 1 is still empty"))
				.thenExecute(() -> {
					check(helper, library.getItem(BlueprintLibraryBlockEntity.IN_SLOT).isEmpty(), "slot 0 still holds an item");
					check(helper, BlueprintItem.written(library.getItem(BlueprintLibraryBlockEntity.STORED_SLOT)).orElseThrow().number() == number,
							"slot 1 holds " + library.getItem(BlueprintLibraryBlockEntity.STORED_SLOT));
					check(helper, store.library(player.getUUID()).stream().anyMatch(entry -> entry.number() == number), "the entry did not join the list");
				})
				.thenSucceed();
	}

	/**
	 * The screen's select button picks an entry of the player's list; a blank blueprint in slot 2
	 * comes out in slot 3 written with it after 100 ticks. With a template selected a blank blueprint
	 * comes out blank (the kinds must match). Delete takes the selected entry out of the list.
	 */
	@GameTest(maxTicks = 400)
	public void libraryWritesTheSelectedBlueprintOntoABlankItem(GameTestHelper helper) {
		helper.setBlock(LIBRARY, BuildCraftBlueprints.BLUEPRINT_LIBRARY);
		BlueprintLibraryBlockEntity library = helper.getBlockEntity(LIBRARY, BlueprintLibraryBlockEntity.class);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlueprintStore store = BlueprintStore.get(helper.getLevel().getServer());
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.STONE.defaultBlockState()));
		int number = store.store(blueprint).orElseThrow();
		int template = store.store(Blueprint.captureTemplate(1, 1, 1, (x, y, z) -> true, false)).orElseThrow();
		BlueprintLibraryMenu menu = BlueprintLibraryMenu.server(1, player.getInventory(), library);
		select(helper, menu, player, number);
		check(helper, library.selected() == number, "selected " + library.selected());
		library.setItem(BlueprintLibraryBlockEntity.BLANK_SLOT, new ItemStack(BuildCraftBlueprints.BLUEPRINT));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !library.getItem(BlueprintLibraryBlockEntity.OUT_SLOT).isEmpty(), "slot 3 is still empty"))
				.thenExecute(() -> {
					ItemStack out = library.getItem(BlueprintLibraryBlockEntity.OUT_SLOT);
					BlueprintItem.Written written = BlueprintItem.written(out).orElseThrow(() -> helper.assertionException(Component.literal("out " + out)));
					check(helper, out.is(BuildCraftBlueprints.BLUEPRINT) && written.number() == number
							&& written.name().equals(store.get(number).orElseThrow().name()), "written " + written);
					check(helper, library.getItem(BlueprintLibraryBlockEntity.BLANK_SLOT).isEmpty(), "slot 2 still holds an item");
					library.removeItemNoUpdate(BlueprintLibraryBlockEntity.OUT_SLOT);
					select(helper, menu, player, template);
					library.setItem(BlueprintLibraryBlockEntity.BLANK_SLOT, new ItemStack(BuildCraftBlueprints.BLUEPRINT));
				})
				.thenWaitUntil(() -> check(helper, !library.getItem(BlueprintLibraryBlockEntity.OUT_SLOT).isEmpty(), "slot 3 is still empty"))
				.thenExecute(() -> {
					ItemStack out = library.getItem(BlueprintLibraryBlockEntity.OUT_SLOT);
					check(helper, BlueprintItem.isBlank(out) && out.is(BuildCraftBlueprints.BLUEPRINT), "a template was written on a blueprint: " + out);
					check(helper, menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_DELETE), "delete refused");
					check(helper, library.selected() == 0, "still selected " + library.selected());
					check(helper, store.library(player.getUUID()).stream().noneMatch(entry -> entry.number() == template), "the template was not deleted");
					check(helper, store.get(template).isPresent(), "delete took the entry out of the store");
				})
				.thenSucceed();
	}

	/**
	 * The lock button: unlocked, anyone opens the library; locked, only the owner, and a click by
	 * someone else neither opens it nor makes them its user. Clicked again, it unlocks.
	 */
	@GameTest
	public void lockedLibraryOpensOnlyForItsOwner(GameTestHelper helper) {
		helper.setBlock(LIBRARY, BuildCraftBlueprints.BLUEPRINT_LIBRARY);
		BlueprintLibraryBlockEntity library = helper.getBlockEntity(LIBRARY, BlueprintLibraryBlockEntity.class);
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		library.setOwner(owner.getUUID());
		var stranger = helper.makeMockPlayer(GameType.SURVIVAL);
		check(helper, library.mayOpen(owner.getUUID()) && library.mayOpen(stranger.getUUID()), "an unlocked library refused a player");
		BlueprintLibraryMenu menu = BlueprintLibraryMenu.server(3, owner.getInventory(), library);
		check(helper, menu.clickMenuButton(owner, BlueprintLibraryMenu.BUTTON_LOCK), "lock refused");
		check(helper, library.locked() && menu.locked(), "the library did not lock");
		check(helper, library.mayOpen(owner.getUUID()) && !library.mayOpen(stranger.getUUID()), "the lock lets the wrong player in");
		helper.useBlock(LIBRARY, stranger);
		check(helper, owner.getUUID().equals(library.user()), "a refused player became the user: " + library.user());
		check(helper, menu.clickMenuButton(owner, BlueprintLibraryMenu.BUTTON_LOCK) && !library.locked(), "the library did not unlock");
		helper.succeed();
	}

	/**
	 * Pages of 12: next moves 12 on and stops at the last page, previous moves 12 back and stops at
	 * the first; a row past the end of a short page selects nothing; delete with nothing selected
	 * changes nothing.
	 */
	@GameTest
	public void libraryPagesTheListByTwelve(GameTestHelper helper) {
		helper.setBlock(LIBRARY, BuildCraftBlueprints.BLUEPRINT_LIBRARY);
		BlueprintLibraryBlockEntity library = helper.getBlockEntity(LIBRARY, BlueprintLibraryBlockEntity.class);
		BlueprintStore store = BlueprintStore.get(helper.getLevel().getServer());
		for (int i = 0; i < 13; i++) {
			store.store(Blueprint.captureTemplate(1, 1, 1, (x, y, z) -> true, false));
		}
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlueprintLibraryMenu menu = BlueprintLibraryMenu.server(4, player.getInventory(), library);
		BlueprintLibraryMenu.PagePayload page = menu.page();
		int total = page.total();
		check(helper, total >= 13 && page.first() == 0 && page.lines().size() == BlueprintLibraryMenu.PAGE_SIZE, "first page " + page.first()
				+ " of " + total + " with " + page.lines().size() + " lines");
		int lastFirst = (total - 1) / BlueprintLibraryMenu.PAGE_SIZE * BlueprintLibraryMenu.PAGE_SIZE;
		menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_NEXT);
		check(helper, menu.page().first() == 12, "next went to " + menu.page().first());
		while (menu.page().first() < lastFirst) {
			menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_NEXT);
		}
		menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_NEXT);
		check(helper, menu.page().first() == lastFirst, "next passed the last page to " + menu.page().first());
		int lastLines = menu.page().lines().size();
		check(helper, lastLines == total - lastFirst, "last page holds " + lastLines);
		if (lastLines < BlueprintLibraryMenu.PAGE_SIZE) {
			check(helper, !menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_SELECT_FIRST + lastLines), "an empty row was selected");
		}
		menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_PREVIOUS);
		check(helper, menu.page().first() == lastFirst - 12, "previous went to " + menu.page().first());
		while (menu.page().first() > 0) {
			menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_PREVIOUS);
		}
		menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_PREVIOUS);
		check(helper, menu.page().first() == 0, "previous passed the first page to " + menu.page().first());
		check(helper, library.selected() == 0, "something is selected: " + library.selected());
		menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_DELETE);
		check(helper, menu.page().total() == total, "delete with nothing selected changed the list to " + menu.page().total());
		helper.succeed();
	}

	/** A library broken with items in its four slots drops none of them, as the original's. */
	@GameTest(maxTicks = 40)
	public void brokenLibraryDropsNoItem(GameTestHelper helper) {
		helper.setBlock(LIBRARY, BuildCraftBlueprints.BLUEPRINT_LIBRARY);
		BlueprintLibraryBlockEntity library = helper.getBlockEntity(LIBRARY, BlueprintLibraryBlockEntity.class);
		library.setItem(BlueprintLibraryBlockEntity.IN_SLOT, new ItemStack(BuildCraftBlueprints.BLUEPRINT));
		library.setItem(BlueprintLibraryBlockEntity.STORED_SLOT, new ItemStack(BuildCraftBlueprints.TEMPLATE));
		library.setItem(BlueprintLibraryBlockEntity.BLANK_SLOT, new ItemStack(BuildCraftBlueprints.TEMPLATE));
		library.setItem(BlueprintLibraryBlockEntity.OUT_SLOT, new ItemStack(Items.PAPER, 5));
		helper.destroyBlock(LIBRARY);
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Blocks.AIR, LIBRARY);
			long dropped = helper.getEntities(EntityTypes.ITEM, LIBRARY, 3).stream()
					.filter(item -> item.getItem().getItem() instanceof BlueprintItem || item.getItem().is(Items.PAPER)).count();
			check(helper, dropped == 0, dropped + " slot items dropped");
			helper.succeed();
		});
	}

	/** Pages through the menu until the entry shows, then clicks its row. */
	private static void select(GameTestHelper helper, BlueprintLibraryMenu menu, ServerPlayer player, int number) {
		while (menu.page().first() > 0) {
			menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_PREVIOUS);
		}
		for (int pages = 0; pages < 1000; pages++) {
			List<BlueprintLibraryMenu.Line> lines = menu.page().lines();
			for (int row = 0; row < lines.size(); row++) {
				if (lines.get(row).number() == number) {
					check(helper, menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_SELECT_FIRST + row), "select refused");
					return;
				}
			}
			int before = menu.page().first();
			menu.clickMenuButton(player, BlueprintLibraryMenu.BUTTON_NEXT);
			if (menu.page().first() == before) {
				break;
			}
		}
		throw helper.assertionException(Component.literal("entry " + number + " is not in the list"));
	}

	/**
	 * The IC2 blueprint rules (buildcraft-ic2.md § Plantas), captured, turned once and built
	 * through {@link BlueprintBlockRules}. A macerator with energy and an input is captured with
	 * its facing only: turned from north to east, built empty and without energy, for one
	 * macerator. A generator turns the same way; a BatBox facing up stays up. A cable painted red
	 * costs the cable and one use of the red painter and is built red; under blue foam it also
	 * costs one construction foam and one use of the blue painter. A grey foam wall costs one
	 * foam, a red one also the red painter; a reinforced wooden scaffold costs two sticks more;
	 * the reinforced door costs one door from its lower half; a luminator turns the side it hangs
	 * from.
	 */
	@GameTest
	public void ic2BlocksKeepFacingAndCostTheirItem(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		MachineBlock maceratorBlock = Ic2Machines.electricBlock(MachineKind.MACERATOR);
		helper.setBlock(FROM, maceratorBlock.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
		ElectricMachineBlockEntity macerator = helper.getBlockEntity(FROM, ElectricMachineBlockEntity.class);
		macerator.buffer().setEnergy(500);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.COBBLESTONE, 3));
		BlueprintCell cell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));
		check(helper, cell != null && !cell.hasBlockEntityData(), "the macerator kept its data: " + cell);
		BlueprintCell turned = BlueprintBlockRules.rotateLeft(cell);
		check(helper, turned.state().getValue(MachineBlock.FACING) == Direction.EAST, "turned macerator " + turned.state());
		costs(helper, turned, new ItemStack(maceratorBlock));
		BlueprintBlockRules.build(turned, level, helper.absolutePos(TO));
		helper.assertBlockProperty(TO, MachineBlock.FACING, Direction.EAST);
		ElectricMachineBlockEntity built = helper.getBlockEntity(TO, ElectricMachineBlockEntity.class);
		check(helper, built.buffer().energy() == 0 && built.isEmpty(), "the built macerator has " + built.buffer().energy() + " EU or items");

		BlockPos generatorAt = FROM.south(2);
		GeneratorBlock generatorBlock = Ic2Generators.block(GeneratorKind.GENERATOR);
		helper.setBlock(generatorAt, generatorBlock.defaultBlockState().setValue(GeneratorBlock.FACING, Direction.NORTH));
		BlueprintCell generator = BlueprintBlockRules.rotateLeft(BlueprintBlockRules.capture(level, helper.absolutePos(generatorAt)));
		check(helper, generator.state().getValue(GeneratorBlock.FACING) == Direction.EAST, "turned generator " + generator.state());
		costs(helper, generator, new ItemStack(generatorBlock));

		BlockPos batBoxAt = FROM.south(4);
		EuStorageBlock batBoxBlock = Ic2.storageBlock(StorageTier.BATBOX);
		helper.setBlock(batBoxAt, batBoxBlock.defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		BlueprintCell batBox = BlueprintBlockRules.rotateLeft(BlueprintBlockRules.capture(level, helper.absolutePos(batBoxAt)));
		check(helper, batBox.state().getValue(EuStorageBlock.FACING) == Direction.UP, "turned BatBox " + batBox.state());
		costs(helper, batBox, new ItemStack(batBoxBlock));

		BlockPos cableAt = TO.south(2);
		CableBlock cableBlock = Ic2.cableBlock(CableType.COPPER_CABLE);
		helper.setBlock(cableAt, cableBlock);
		check(helper, cableBlock.paint(level, helper.absolutePos(cableAt), DyeColor.RED), "the cable took no paint");
		BlueprintCell cable = BlueprintBlockRules.rotateLeft(BlueprintBlockRules.capture(level, helper.absolutePos(cableAt)));
		costs(helper, cable, new ItemStack(Ic2.cableItem(CableType.COPPER_CABLE)), painterUse(DyeColor.RED));
		BlockPos cableTo = TO.south(4);
		BlueprintBlockRules.build(cable, level, helper.absolutePos(cableTo));
		helper.assertBlockProperty(cableTo, CableBlock.COLOR, CableBlock.Color.RED);
		check(helper, CableBlock.foam(level, helper.absolutePos(cableAt)), "the cable took no foam");
		check(helper, cableBlock.paint(level, helper.absolutePos(cableAt), DyeColor.BLUE), "the foam took no paint");
		BlueprintCell foamed = BlueprintBlockRules.capture(level, helper.absolutePos(cableAt));
		costs(helper, foamed, new ItemStack(Ic2.cableItem(CableType.COPPER_CABLE)), painterUse(DyeColor.RED),
				new ItemStack(Ic2Foam.CONSTRUCTION_FOAM_ITEM), painterUse(DyeColor.BLUE));

		BlockState greyWall = Ic2Foam.CONSTRUCTION_FOAM_WALL.defaultBlockState();
		costs(helper, BlueprintCell.of(greyWall), new ItemStack(Ic2Foam.CONSTRUCTION_FOAM_ITEM));
		costs(helper, BlueprintCell.of(greyWall.setValue(FoamWallBlock.COLOR, DyeColor.RED)), new ItemStack(Ic2Foam.CONSTRUCTION_FOAM_ITEM),
				painterUse(DyeColor.RED));
		BlockState scaffold = Ic2Construction.SCAFFOLD.defaultBlockState();
		costs(helper, BlueprintCell.of(scaffold.setValue(ScaffoldBlock.STRENGTH, 2)), new ItemStack(Ic2Construction.SCAFFOLD));
		costs(helper, BlueprintCell.of(scaffold.setValue(ScaffoldBlock.STRENGTH, 5)), new ItemStack(Ic2Construction.SCAFFOLD),
				new ItemStack(Items.STICK, 2));
		BlockState door = Ic2Construction.REINFORCED_DOOR.defaultBlockState();
		costs(helper, BlueprintCell.of(door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)), new ItemStack(Ic2Construction.REINFORCED_DOOR_ITEM));
		costs(helper, BlueprintCell.of(door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER)));
		BlueprintCell lamp = BlueprintBlockRules.rotateLeft(
				BlueprintCell.of(Ic2Devices.LUMINATOR.defaultBlockState().setValue(LuminatorBlock.FACING, Direction.NORTH)));
		check(helper, lamp.state().getValue(LuminatorBlock.FACING) == Direction.EAST, "turned luminator " + lamp.state());
		costs(helper, lamp, new ItemStack(Ic2Devices.LUMINATOR));
		helper.succeed();
	}

	/**
	 * The facing-only rule covers the blocks of the original's machine, generator, storage and
	 * personal block ids (the reactor, trade-o-mat, personal safe, the three transformers, pump and
	 * miner among them) and no other: the teleporter, the tesla coil and the cropmatron (another
	 * block in the original) and the Advanced Machines keep the default rule. Each covered block
	 * that has a facing turns it from north to east and costs one of its item.
	 */
	@GameTest
	public void ic2FacingOnlyRuleCoversTheOriginalBlocks(GameTestHelper helper) {
		List<Block> covered = Ic2BlueprintRules.facingOnlyBlocks();
		List<Block> named = new ArrayList<>(List.of(Ic2Reactor.NUCLEAR_REACTOR, Ic2Personal.TRADE_O_MAT, Ic2Personal.PERSONAL_SAFE,
				Ic2Mining.PUMP, Ic2Mining.MINER, Ic2Machines.IRON_FURNACE, Ic2Machines.INDUCTION_FURNACE, Ic2Machines.CANNING_MACHINE,
				Ic2Machines.ELECTROLYZER, Ic2Machines.MASS_FABRICATOR, Ic2Devices.MAGNETIZER, Ic2Terraformer.TERRAFORMER));
		for (TransformerTier tier : TransformerTier.values()) {
			named.add(Ic2.transformerBlock(tier));
		}
		for (StorageTier tier : StorageTier.values()) {
			named.add(Ic2.storageBlock(tier));
		}
		for (GeneratorKind kind : GeneratorKind.values()) {
			named.add(Ic2Generators.block(kind));
		}
		for (MachineKind kind : Ic2Machines.electricKinds()) {
			named.add(Ic2Machines.electricBlock(kind));
		}
		check(helper, covered.size() == named.size() && covered.containsAll(named), "facing-only blocks " + covered + ", not " + named);
		for (Block block : covered) {
			check(helper, BlueprintBlockRules.rule(block) == Ic2BlueprintRules.FACING_ONLY, block + " has another rule");
			BlockState state = block.defaultBlockState();
			EnumProperty<Direction> facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? BlockStateProperties.HORIZONTAL_FACING
					: state.hasProperty(BlockStateProperties.FACING) ? BlockStateProperties.FACING : null;
			BlueprintCell cell = BlueprintCell.of(facing == null ? state : state.setValue(facing, Direction.NORTH));
			BlueprintCell turned = BlueprintBlockRules.rotateLeft(cell);
			check(helper, facing == null || turned.state().getValue(facing) == Direction.EAST, block + " turned to " + turned.state());
			costs(helper, turned, new ItemStack(block));
		}
		check(helper, !BlueprintBlockRules.rule(Ic2Reactor.NUCLEAR_REACTOR).capture(helper.getLevel(), helper.absolutePos(FROM),
				Ic2Reactor.NUCLEAR_REACTOR.defaultBlockState()).hasBlockEntityData(), "the reactor cell keeps block entity data");
		List<Block> others = new ArrayList<>(List.of(Ic2Devices.TELEPORTER, Ic2Devices.TESLA_COIL, Ic2Crops.CROPMATRON));
		for (AdvancedKind kind : AdvancedKind.values()) {
			others.add(AdvancedMachines.block(kind));
		}
		for (Block block : others) {
			check(helper, BlueprintBlockRules.rule(block) == BlueprintBlockRules.DEFAULT, block + " does not keep the default rule");
		}
		helper.succeed();
	}

	/**
	 * A builder in survival builds a blueprint of a luminator hanging under an oak fence. Neither is
	 * a full solid block, so both go to the second pass, bottom layer first: the lamp is placed
	 * while the cell above it is still air, and the fence after it. Once the builder is done the
	 * lamp is still there, hanging from the fence, and both materials were spent. No step after the
	 * build is needed for it (buildcraft-ic2.md § Plantas).
	 */
	@GameTest(maxTicks = 600)
	public void builderKeepsALuminatorBuiltBeforeItsSupport(GameTestHelper helper) {
		BlockState lampState = Ic2Devices.LUMINATOR.defaultBlockState().setValue(LuminatorBlock.FACING, Direction.DOWN);
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 2, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(lampState));
		blueprint.set(0, 1, 0, BlueprintCell.of(Blocks.OAK_FENCE.defaultBlockState()));
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("lamp");
		BlockPos builderAt = new BlockPos(1, 2, 1);
		helper.setBlock(builderAt, BuildCraftBlueprints.BUILDER.defaultBlockState().setValue(BuilderBlock.FACING, Direction.WEST));
		BuilderBlockEntity builder = helper.getBlockEntity(builderAt, BuilderBlockEntity.class);
		builder.setCreativeOverride(false);
		builder.setItem(1, new ItemStack(Ic2Devices.LUMINATOR_ITEM));
		builder.setItem(2, new ItemStack(Items.OAK_FENCE));
		BlueprintStore store = BlueprintStore.get(helper.getLevel().getServer());
		int number = store.store(blueprint).orElseThrow();
		ItemStack written = new ItemStack(BuildCraftBlueprints.BLUEPRINT);
		BlueprintItem.write(written, number, store.get(number).orElseThrow().name());
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written);
		helper.onEachTick(() -> builder.buffer().setStored(BuilderBlockEntity.MJ_PER_STEP));
		BlockPos lamp = new BlockPos(1, 2, 2);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(lamp).is(Ic2Devices.LUMINATOR), "the lamp cell holds " + helper.getBlockState(lamp));
					check(helper, helper.getBlockState(lamp.above()).is(Blocks.OAK_FENCE), "the fence cell holds " + helper.getBlockState(lamp.above()));
					check(helper, builder.getItem(1).isEmpty() && builder.getItem(2).isEmpty(),
							"materials left: " + builder.getItem(1) + ", " + builder.getItem(2));
				})
				.thenSucceed();
	}

	/** Checks that building {@code cell} costs exactly {@code expected}, in that order. */
	private static void costs(GameTestHelper helper, BlueprintCell cell, ItemStack... expected) {
		List<ItemStack> cost = BlueprintBlockRules.requirements(cell);
		boolean same = cost.size() == expected.length;
		for (int i = 0; same && i < expected.length; i++) {
			same = ItemStack.matches(cost.get(i), expected[i]);
		}
		check(helper, same, cell.state() + " costs " + cost + ", not " + List.of(expected));
	}

	/** One use of the painter of {@code colour}, as a requirement. */
	private static ItemStack painterUse(DyeColor colour) {
		ItemStack painter = new ItemStack(Ic2Foam.painter(colour));
		painter.setDamageValue(1);
		return painter;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}

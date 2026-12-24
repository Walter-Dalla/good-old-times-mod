package com.goodoldtimes.gametest;

import java.util.Map;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** In-world checks of the microblocks: what one block holds, its boxes and its saved form. */
public class RedPowerMicroGameTests {
	private static final BlockPos POS = new BlockPos(3, 2, 3);
	/** Places: the bottom face, the top face, the edge of the bottom and the north faces, a corner of the top. */
	private static final int BOTTOM = 0;
	private static final int TOP = 1;
	private static final int BOTTOM_NORTH = 14;
	private static final int TOP_CORNER = 13;

	private static MicroPart part(String shape, String material) {
		return new MicroPart(Micro.Shape.parse(shape), material);
	}

	private static MicroHostBlockEntity place(GameTestHelper helper) {
		helper.setBlock(POS, RedPowerMicro.BLOCK);
		return helper.getBlockEntity(POS, MicroHostBlockEntity.class);
	}

	/** A block entity made from {@code tag}, as the game makes it when a chunk loads. */
	private static MicroHostBlockEntity load(GameTestHelper helper, MicroHostBlockEntity host, CompoundTag tag) {
		return (MicroHostBlockEntity) BlockEntity.loadStatic(host.getBlockPos(), host.getBlockState(), tag, helper.getLevel().registryAccess());
	}

	private static CompoundTag save(GameTestHelper helper, MicroHostBlockEntity host) {
		return host.saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	private static CompoundTag entry(int place, String shape, String material) {
		CompoundTag entry = new CompoundTag();
		entry.putInt("place", place);
		entry.putString("shape", shape);
		entry.putString("material", material);
		return entry;
	}

	private static CompoundTag saved(GameTestHelper helper, MicroHostBlockEntity host, CompoundTag... entries) {
		ListTag list = new ListTag();
		for (CompoundTag entry : entries) {
			list.add(entry);
		}
		CompoundTag tag = save(helper, host);
		tag.put("parts", list);
		return tag;
	}

	@GameTest
	public void partsFitAsTheRuleSays(GameTestHelper helper) {
		MicroHostBlockEntity host = place(helper);
		helper.assertTrue(host.isEmpty(), "a new block has parts");
		helper.assertTrue(host.add(BOTTOM, part("cover_1", "dirt")), "the cover was refused");
		helper.assertFalse(host.add(BOTTOM, part("cover_2", "stone")), "a second cover went on the same face");
		helper.assertFalse(host.add(TOP, part("strip_1", "stone")), "a strip went on a face");
		helper.assertFalse(host.canAdd(Micro.PLACES, Micro.Shape.parse("column_1")), "place 29 took a part");
		helper.assertTrue(host.add(BOTTOM_NORTH, part("strip_2", "stone")), "the strip was refused");
		helper.assertFalse(host.add(TOP, part("cover_7", "stone")), "a cover of 7 eighths fits against a strip of 2");
		helper.assertValueEqual(host.parts(), Map.of(BOTTOM, part("cover_1", "dirt"), BOTTOM_NORTH, part("strip_2", "stone")), "parts");
		helper.assertValueEqual(host.remove(BOTTOM), part("cover_1", "dirt"), "the part taken out");
		helper.assertTrue(host.remove(BOTTOM) == null, "the same part came out twice");
		helper.assertFalse(host.isEmpty(), "the strip went with the cover");
		helper.succeed();
	}

	@GameTest
	public void aHollowCoverHasTheBoxOfAWholeOne(GameTestHelper helper) {
		MicroHostBlockEntity host = place(helper);
		host.add(BOTTOM, part("hollow_2", "stone"));
		VoxelShape outline = helper.getBlockState(POS).getShape(helper.getLevel(), helper.absolutePos(POS));
		VoxelShape collision = helper.getBlockState(POS).getCollisionShape(helper.getLevel(), helper.absolutePos(POS));
		for (VoxelShape shape : new VoxelShape[] {outline, collision}) {
			helper.assertValueEqual(shape.toAabbs().size(), 1, "boxes");
			helper.assertValueEqual(shape.bounds(), new AABB(0, 0, 0, 1, 0.25, 1), "box");
		}
		host.add(TOP_CORNER, part("corner_2", "stone"));
		outline = helper.getBlockState(POS).getShape(helper.getLevel(), helper.absolutePos(POS));
		helper.assertValueEqual(outline.toAabbs().size(), 2, "boxes with the corner");
		helper.succeed();
	}

	@GameTest
	public void saveKeepsPlaceShapeAndMaterial(GameTestHelper helper) {
		MicroHostBlockEntity host = place(helper);
		host.add(BOTTOM, part("cover_1", "glass"));
		host.add(BOTTOM_NORTH, part("strip_3", "wood2"));
		host.add(TOP_CORNER, part("corner_2", "light_gray_wool"));
		helper.assertValueEqual(host.parts().size(), 3, "parts placed");
		CompoundTag tag = save(helper, host);
		helper.assertValueEqual(tag.getListOrEmpty("parts").getCompoundOrEmpty(2), entry(BOTTOM_NORTH, "strip_3", "wood2"), "the saved entry");
		helper.assertValueEqual(load(helper, host, tag).parts(), host.parts(), "parts after the save");
		CompoundTag sent = host.getUpdateTag(helper.getLevel().registryAccess());
		helper.assertValueEqual(sent.getListOrEmpty("parts"), tag.getListOrEmpty("parts"), "the parts sent to the client");
		helper.succeed();
	}

	@GameTest
	public void anUnknownMaterialIsKept(GameTestHelper helper) {
		MicroHostBlockEntity host = place(helper);
		CompoundTag tag = saved(helper, host, entry(BOTTOM, "cover_1", "from_a_later_version"));
		MicroHostBlockEntity once = load(helper, host, tag);
		MicroHostBlockEntity twice = load(helper, host, save(helper, once));
		helper.assertValueEqual(twice.parts(), Map.of(BOTTOM, part("cover_1", "from_a_later_version")), "parts after the second save");
		helper.succeed();
	}

	@GameTest
	public void theSearchListsEveryMicroblock(GameTestHelper helper) {
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CoreCreativeTab.key(CoreCreativeTab.Tab.REDPOWER_CORE));
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.VANILLA_SET, false, helper.getLevel().registryAccess()));
		helper.assertValueEqual(tab.getSearchTabDisplayItems().stream().filter(stack -> stack.is(RedPowerMicro.ITEM)).count(), 1829L,
				"microblocks in the search");
		helper.assertValueEqual(tab.getDisplayItems().stream().filter(stack -> stack.is(RedPowerMicro.ITEM)).count(), 0L,
				"microblocks in the tab");
		helper.succeed();
	}

	@GameTest
	public void theNameSaysShapeAndMaterial(GameTestHelper helper) {
		helper.assertValueEqual(RedPowerMicro.stack(Micro.Shape.parse("cover_4"), "marble", 1).getHoverName().getString(), "Marble Slab", "name");
		helper.assertValueEqual(RedPowerMicro.stack(Micro.Shape.parse("strip_3"), "no_such", 1).getHoverName().getString(), "no_such Strip (3/8)",
				"name with an unknown material");
		for (MicroMaterials.Material material : MicroMaterials.all()) {
			helper.assertTrue(part("cover_1", material.id()).block() != null, "no block " + material.block() + " for " + material.id());
		}
		helper.succeed();
	}

	@GameTest
	public void aBadEntryIsSkippedAndTheRestLoads(GameTestHelper helper) {
		MicroHostBlockEntity host = place(helper);
		CompoundTag noMaterial = entry(TOP, "cover_1", "stone");
		noMaterial.remove("material");
		MicroHostBlockEntity loaded = load(helper, host, saved(helper, host,
				entry(40, "cover_1", "stone"),
				entry(-1, "cover_1", "stone"),
				entry(BOTTOM, "cover_1", "dirt"),
				entry(BOTTOM, "cover_2", "stone"),
				entry(TOP, "cover_9", "stone"),
				entry(TOP, "column_1", "stone"),
				noMaterial,
				entry(TOP_CORNER, "corner_1", "stone")));
		helper.assertValueEqual(loaded.parts(), Map.of(BOTTOM, part("cover_1", "dirt"), TOP_CORNER, part("corner_1", "stone")), "parts loaded");
		helper.succeed();
	}

	/** What the shading of the neighbours asks, answered by the block entity: only two halves make a whole block. */
	@GameTest
	public void onlyPartsThatFillTheBlockAreAWholeBlock(GameTestHelper helper) {
		MicroHostBlockEntity host = place(helper);
		assertWhole(helper, host, false);
		host.add(BOTTOM, part("cover_4", "stone"));
		assertWhole(helper, host, false);
		host.add(TOP, part("cover_4", "marble"));
		assertWhole(helper, host, true);
		host.remove(BOTTOM);
		assertWhole(helper, host, false);
		helper.succeed();
	}

	private static void assertWhole(GameTestHelper helper, MicroHostBlockEntity host, boolean whole) {
		helper.assertValueEqual(host.getBlockState().isCollisionShapeFullBlock(helper.getLevel(), host.getBlockPos()), whole, "whole with " + host.parts());
		helper.assertValueEqual(Block.isShapeFullBlock(host.collisionShape()), whole, "shape with " + host.parts());
	}

	/** The model reads it on every build of the section: the same object until a part changes, and never changed itself. */
	@GameTest
	public void theRenderDataIsNewOnlyAfterAChange(GameTestHelper helper) {
		MicroHostBlockEntity host = place(helper);
		host.add(BOTTOM, part("cover_1", "stone"));
		Object before = host.getRenderData();
		helper.assertTrue(before == host.getRenderData(), "made again with no change");
		host.add(TOP, part("cover_1", "stone"));
		helper.assertValueEqual(((MicroHostBlockEntity.RenderData) before).parts(), Map.of(BOTTOM, part("cover_1", "stone")), "parts of the old data");
		helper.assertValueEqual(((MicroHostBlockEntity.RenderData) host.getRenderData()).parts(), host.parts(), "parts of the new data");
		helper.succeed();
	}
}

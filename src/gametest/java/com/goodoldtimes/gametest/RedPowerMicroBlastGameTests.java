package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;
import static com.goodoldtimes.gametest.RedPowerMicroKit.stack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.MiningLaserEntity;
import com.goodoldtimes.ic2.item.LaserRule;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.Vec3;

/** In-world checks of what explosions, bolts, lasers and pistons do to microblocks. */
public class RedPowerMicroBlastGameTests {
	/** The blast is between the two blocks: one on its north, one on its south. */
	private static final BlockPos BLAST = new BlockPos(3, 3, 3);
	private static final BlockPos NORTH_BLOCK = BLAST.north();
	private static final BlockPos SOUTH_BLOCK = BLAST.south();
	private static final int BOTTOM = 0;
	private static final int TOP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final Explosion.BlockInteraction[] INTERACTIONS = {Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY};

	static {
		RedPowerMicroKit.register();
	}

	private static void put(GameTestHelper helper, BlockPos pos, String north, String south) {
		RedPowerMicroKit.put(helper, pos, NORTH, part("cover_1", north)).add(SOUTH, part("cover_1", south));
	}

	/** Two blocks with the same parts, turned: one shows obsidian to the blast, the other dirt. */
	private static void putAroundTheBlast(GameTestHelper helper) {
		put(helper, NORTH_BLOCK, "dirt", "obsidian");
		put(helper, SOUTH_BLOCK, "dirt", "obsidian");
	}

	private static void assertOnlyTheObsidianStood(GameTestHelper helper, String by) {
		helper.assertTrue(isHost(helper, NORTH_BLOCK), "the block with its obsidian to " + by + " is gone");
		helper.assertBlockPresent(Blocks.AIR, SOUTH_BLOCK);
	}

	/** What a block with these parts drops when an explosion destroys it. */
	private static List<ItemStack> destroy(GameTestHelper helper, Map<Integer, MicroPart> parts, Explosion.BlockInteraction interaction) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(BLAST);
		helper.setBlock(BLAST, RedPowerMicro.BLOCK);
		MicroHostBlockEntity host = RedPowerMicroKit.host(helper, BLAST);
		parts.forEach((place, part) -> helper.assertTrue(host.add(place, part), "the part of the scene was refused at " + place));
		Explosion explosion = new ServerExplosion(level, null, level.damageSources().explosion(null, null), new ExplosionDamageCalculator(),
				Vec3.atCenterOf(pos), 4.0F, false, interaction);
		List<ItemStack> dropped = new ArrayList<>();
		host.getBlockState().onExplosionHit(level, pos, explosion, (stack, at) -> dropped.add(stack));
		helper.assertBlockPresent(Blocks.AIR, BLAST);
		return dropped;
	}

	@GameTest
	public void aTntAsksThePartItHits(GameTestHelper helper) {
		putAroundTheBlast(helper);
		Vec3 at = Vec3.atCenterOf(helper.absolutePos(BLAST));
		helper.getLevel().explode(null, at.x, at.y, at.z, 4.0F, Level.ExplosionInteraction.TNT);
		assertOnlyTheObsidianStood(helper, "the TNT");
		helper.succeed();
	}

	@GameTest
	public void anIc2ExplosionAsksThePartItHits(GameTestHelper helper) {
		putAroundTheBlast(helper);
		Vec3 at = Vec3.atCenterOf(helper.absolutePos(BLAST));
		Ic2Explosives.explode(helper.getLevel(), at.x, at.y, at.z, 3.0F, 1.0F);
		assertOnlyTheObsidianStood(helper, "the explosion");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void theMiningLaserAsksThePartItHits(GameTestHelper helper) {
		putAroundTheBlast(helper);
		Vec3 at = Vec3.atCenterOf(helper.absolutePos(BLAST));
		MiningLaserEntity.fire(helper.getLevel(), null, LaserRule.Mode.MINING, at, Direction.NORTH.toYRot(), 0);
		MiningLaserEntity.fire(helper.getLevel(), null, LaserRule.Mode.MINING, at, Direction.SOUTH.toYRot(), 0);
		helper.runAfterDelay(20, () -> {
			assertOnlyTheObsidianStood(helper, "the laser");
			helper.succeed();
		});
	}

	@GameTest
	public void aBoltAsksThePartOnItsWay(GameTestHelper helper) {
		put(helper, BLAST, "dirt", "obsidian");
		BlockPos pos = helper.absolutePos(BLAST);
		Vec3 middle = Vec3.atCenterOf(pos);
		helper.assertValueEqual(RedPowerMicro.BLOCK.blastResistance(helper.getLevel(), pos, middle.add(0, 0, 5)),
				Blocks.OBSIDIAN.getExplosionResistance(), "resistance from the south");
		helper.assertValueEqual(RedPowerMicro.BLOCK.blastResistance(helper.getLevel(), pos, middle.add(0, 0, -5)),
				Blocks.DIRT.getExplosionResistance(), "resistance from the north");
		helper.assertValueEqual(RedPowerMicro.BLOCK.blastResistance(helper.getLevel(), pos, middle.add(0, 5, 0)),
				RedPowerMicro.BLOCK.getExplosionResistance(), "resistance from above, between the parts");
		helper.succeed();
	}

	/** 400 parts at a chance of 0.3: 120, and less than one run in ten thousand is out of 85 to 155. */
	@GameTest
	public void anExplosionDropsThreePartsInTen(GameTestHelper helper) {
		Map<Integer, MicroPart> parts = Map.of(BOTTOM, part("cover_1", "dirt"), TOP, part("cover_1", "dirt"),
				NORTH, part("cover_1", "dirt"), SOUTH, part("cover_1", "dirt"));
		int dropped = 0;
		for (int i = 0; i < 100; i++) {
			dropped += destroy(helper, parts, INTERACTIONS[i % INTERACTIONS.length]).size();
		}
		helper.assertTrue(dropped >= 85 && dropped <= 155, dropped + " of 400 parts dropped");
		helper.succeed();
	}

	@GameTest
	public void anExplosionNeverDropsAPartTwice(GameTestHelper helper) {
		Map<Integer, MicroPart> parts = Map.of(BOTTOM, part("cover_1", "dirt"), TOP, part("cover_1", "stone"), NORTH, part("cover_1", "gold"));
		List<ItemStack> each = parts.values().stream().map(part -> stack("cover_1", part.material(), 1)).toList();
		for (int i = 0; i < 200; i++) {
			List<ItemStack> dropped = destroy(helper, parts, INTERACTIONS[i % INTERACTIONS.length]);
			Set<Integer> seen = new HashSet<>();
			for (ItemStack stack : dropped) {
				int which = -1;
				for (int j = 0; j < each.size(); j++) {
					which = ItemStack.matches(stack, each.get(j)) ? j : which;
				}
				helper.assertTrue(which >= 0 && seen.add(which), "dropped " + dropped);
			}
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aPistonDoesNotMoveAMicroblock(GameTestHelper helper) {
		RedPowerMicroKit.put(helper, BLAST, BOTTOM, part("cover_1", "dirt"));
		helper.setBlock(BLAST.west(), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(BLAST.west().above(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(10, () -> {
			helper.assertBlockProperty(BLAST.west(), PistonBaseBlock.EXTENDED, false);
			helper.assertValueEqual(RedPowerMicroKit.host(helper, BLAST).parts(), Map.of(BOTTOM, part("cover_1", "dirt")), "parts");
			helper.succeed();
		});
	}
}

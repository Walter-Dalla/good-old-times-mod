package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.util.Random;

import com.goodoldtimes.ic2.Ic2Terraformer;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.TerraformerBlockEntity;
import com.goodoldtimes.ic2.TerraformerBlueprintItem;
import com.goodoldtimes.ic2.device.TerraformProgram;
import com.goodoldtimes.ic2.device.TerraformRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the IndustrialCraft 2 terraformer area. Numbers come from {@link TerraformRule},
 * {@link TerraformProgram} and {@code docs/modpack/industrialcraft-2-terraformador.md}.
 */
public class Ic2TerraformerGameTests {
	private static final BlockPos TERRAFORMER = new BlockPos(1, 2, 1);
	/** The column east of the terraformer, where the steered aim lands. */
	private static final BlockPos HILL = TERRAFORMER.east();
	/** How many blocks of the hill stand above the terraformer's height. */
	private static final int HILL_ABOVE = 3;
	/** Ticks given to the terraformer: enough for the three hits and some misses after. */
	private static final int WAIT = 10;

	/**
	 * Through the block's right click: a blueprint goes in; a second one swaps it out; the wrench
	 * takes the second out for one durability point. A sneaking player puts one in through the
	 * item's own use.
	 */
	@GameTest
	public void blueprintGoesInAndTheWrenchTakesItOut(GameTestHelper helper) {
		helper.setBlock(TERRAFORMER, Ic2Terraformer.TERRAFORMER);
		TerraformerBlockEntity terraformer = helper.getBlockEntity(TERRAFORMER, TerraformerBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		ItemStack cultivation = new ItemStack(Ic2Terraformer.CULTIVATION_BLUEPRINT);
		check(helper, use(helper, player, cultivation).consumesAction(), "the right click went on to the block");
		check(helper, terraformer.blueprint().is(Ic2Terraformer.CULTIVATION_BLUEPRINT), "slot holds " + terraformer.blueprint());
		check(helper, cultivation.isEmpty(), "the blueprint stayed in the hand");

		use(helper, player, new ItemStack(Ic2Terraformer.IRRIGATION_BLUEPRINT));
		check(helper, terraformer.blueprint().is(Ic2Terraformer.IRRIGATION_BLUEPRINT), "slot holds " + terraformer.blueprint());
		helper.assertItemEntityPresent(Ic2Terraformer.CULTIVATION_BLUEPRINT, TERRAFORMER, 2.0);

		use(helper, player, new ItemStack(Ic2Terraformer.TERRAFORMER_BLUEPRINT));
		check(helper, terraformer.blueprint().is(Ic2Terraformer.IRRIGATION_BLUEPRINT), "the blank blueprint went in");

		ItemStack wrench = new ItemStack(Ic2Tools.WRENCH);
		check(helper, use(helper, player, wrench).consumesAction(), "the wrench went on to the block");
		check(helper, terraformer.blueprint().isEmpty(), "slot still holds " + terraformer.blueprint());
		helper.assertItemEntityPresent(Ic2Terraformer.IRRIGATION_BLUEPRINT, TERRAFORMER, 2.0);
		helper.assertBlockPresent(Ic2Terraformer.TERRAFORMER, TERRAFORMER);
		check(helper, wrench.getDamageValue() == 1, "wrench damage " + wrench.getDamageValue());

		useSneaking(helper, player, new ItemStack(Ic2Terraformer.CHILLING_BLUEPRINT));
		check(helper, terraformer.blueprint().is(Ic2Terraformer.CHILLING_BLUEPRINT), "slot holds " + terraformer.blueprint());
		helper.succeed();
	}

	/**
	 * Only the cultivation blueprint put in in the End gives the advancement (its file comes later:
	 * the rule is checked, not the grant), and putting it in elsewhere still works.
	 */
	@GameTest
	public void cultivationBlueprintInTheEndGivesTheAdvancement(GameTestHelper helper) {
		check(helper, TerraformerBlueprintItem.awardsEndCultivation(TerraformProgram.CULTIVATION, Level.END), "cultivation in the End");
		check(helper, !TerraformerBlueprintItem.awardsEndCultivation(TerraformProgram.CULTIVATION, Level.OVERWORLD), "cultivation elsewhere");
		for (TerraformProgram program : TerraformProgram.values()) {
			if (program != TerraformProgram.CULTIVATION) {
				check(helper, !TerraformerBlueprintItem.awardsEndCultivation(program, Level.END), program.name());
			}
		}
		check(helper, "terraform_end_cultivation".equals(TerraformerBlueprintItem.END_CULTIVATION_ADVANCEMENT), "advancement name");
		helper.setBlock(TERRAFORMER, Ic2Terraformer.TERRAFORMER);
		TerraformerBlockEntity terraformer = helper.getBlockEntity(TERRAFORMER, TerraformerBlockEntity.class);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		check(helper, use(helper, player, new ItemStack(Ic2Terraformer.CULTIVATION_BLUEPRINT)).consumesAction(), "not consumed");
		check(helper, terraformer.blueprint().is(Ic2Terraformer.CULTIVATION_BLUEPRINT), "slot holds " + terraformer.blueprint());
		helper.succeed();
	}

	/**
	 * A flatification aimed at the column east of the terraformer (the draws steered there) takes
	 * the hill down one block per hit to the terraformer's height, then misses. Without the
	 * structure's barrier ceiling: the search starts 20 blocks above the terraformer and would stop
	 * at the barrier.
	 */
	@GameTest(skyAccess = true)
	public void flatificationLowersAHillBesideTheTerraformer(GameTestHelper helper) {
		for (int dy = 0; dy <= HILL_ABOVE; dy++) {
			helper.setBlock(HILL.above(dy), Blocks.DIRT);
		}
		helper.setBlock(TERRAFORMER, Ic2Terraformer.TERRAFORMER);
		TerraformerBlockEntity terraformer = helper.getBlockEntity(TERRAFORMER, TerraformerBlockEntity.class);
		terraformer.useRandom(new Random() {
			private int draws;

			/** The second draw (the one that moves the first aim east) is 1, every other one 0. */
			@Override
			public int nextInt(int bound) {
				return draws++ == 1 ? 1 : 0;
			}
		});
		terraformer.rule().setEnergy(TerraformRule.CAPACITY);
		terraformer.insertBlueprint(new ItemStack(Ic2Terraformer.FLATIFICATION_BLUEPRINT));
		helper.runAfterDelay(WAIT, () -> {
			String state = "energy left " + terraformer.rule().energy() + ", failed " + terraformer.rule().failedAttempts();
			helper.assertBlockPresent(Blocks.DIRT, HILL);
			for (int dy = 1; dy <= HILL_ABOVE; dy++) {
				check(helper, helper.getBlockState(HILL.above(dy)).isAir(), "hill block " + dy + " stays; " + state);
			}
			int spent = TerraformRule.CAPACITY - terraformer.rule().energy() - HILL_ABOVE * TerraformProgram.FLATIFICATION.cost();
			int miss = TerraformProgram.FLATIFICATION.cost() / 10;
			check(helper, spent > 0 && spent % miss == 0, state);
			check(helper, helper.getBlockState(TERRAFORMER).getValue(MachineBlock.ACTIVE), "the terraformer is not active");
			helper.succeed();
		});
	}

	/** {@code stack} in the main hand, used on the top of the terraformer. */
	private static InteractionResult use(GameTestHelper helper, Player player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return helper.getBlockState(TERRAFORMER).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper));
	}

	/** The same use by a sneaking player: the block's use is skipped, the item's own use runs. */
	private static InteractionResult useSneaking(GameTestHelper helper, Player player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return stack.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit(helper)));
	}

	private static BlockHitResult hit(GameTestHelper helper) {
		BlockPos absolute = helper.absolutePos(TERRAFORMER);
		return new BlockHitResult(Vec3.atCenterOf(absolute).add(0.0, 0.5, 0.0), Direction.UP, absolute, false);
	}
}

package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.Shape.Look;

import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Ring of Ignition: a wall of fire, and switched on fire at random around its player, who does not burn. */
public class IgnitionRingItem extends ElementRingItem implements HotbarGift {
	/** One monster in this many burns each tick. */
	private static final int MONSTER_CHANCE = 30;
	private static final int BLOCK_CHANCE = 120;

	public IgnitionRingItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	void burst(ItemStack stack, ServerLevel level, ServerPlayer player) {
		fireWall(level, player, charge(stack));
	}

	/**
	 * Sets fire on the ground around the player, 3 blocks along the look and 6 x {@code charge} + 1 across it, from two
	 * below the head to one above; nothing without a charge.
	 */
	public static void fireWall(ServerLevel level, ServerPlayer player, int charge) {
		if (charge <= 0) {
			return;
		}
		BlockPos head = head(player);
		Look look = Look.heading(player.getYRot());
		ItemStack held = player.getMainHandItem();
		for (int along = -1; along <= 1; along++) {
			for (int y = -2; y <= 1; y++) {
				for (int across = -3 * charge; across <= 3 * charge; across++) {
					BlockPos pos = look.x == 0 ? head.offset(across, y, look.z * along) : head.offset(look.x * along, y, across);
					BlockState state = look(level, pos);
					if ((state.isAir() || state.is(Blocks.SNOW)) && !look(level, pos.below()).isAir()) {
						light(level, player, pos, held);
					}
				}
			}
		}
	}

	/** Fire in place of whatever is there; where nothing keeps it, it goes out at once and leaves air. */
	private static void light(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
		if (mayChange(level, player, pos, stack)) {
			level.setBlock(pos, BaseFireBlock.getState(level, pos), Block.UPDATE_ALL);
		}
	}

	/** Puts out the fire at the feet and around them. */
	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		HotbarGift.coolDown(player);
		BlockPos feet = head(player).below();
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 1))) {
			if (look(level, pos).is(BlockTags.FIRE) && mayChange(level, player, pos, stack)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		for (Monster monster : monstersNear(level, player)) {
			if (level.getRandom().nextInt(MONSTER_CHANCE) == 0) {
				monster.hurtServer(level, level.damageSources().inFire(), 5.0F);
				monster.igniteForSeconds(60.0F);
			}
		}
		around(player, pos -> {
			if (level.getRandom().nextInt(BLOCK_CHANCE) != 0) {
				return;
			}
			BlockState there = look(level, pos);
			if (there.isAir() && !look(level, pos.below()).isAir() || burnsAway(there) && besideWood(level, pos)) {
				light(level, player, pos, stack);
			}
		});
	}

	/** Beside wood the original burnt away any block, with what it held. Here only what burns goes, or what a placed block replaces. */
	private static boolean burnsAway(BlockState state) {
		return !state.hasBlockEntity() && (state.canBeReplaced()
				|| state.getFluidState().isEmpty() && FlammableBlockRegistry.getDefaultInstance().get(state.getBlock()).getIgniteOdds() > 0);
	}

	/** Whether the block, or one of the six that touch it, is a log or leaves. */
	private static boolean besideWood(ServerLevel level, BlockPos pos) {
		if (burns(look(level, pos))) {
			return true;
		}
		for (Direction side : Direction.values()) {
			if (burns(look(level, pos.relative(side)))) {
				return true;
			}
		}
		return false;
	}

	private static boolean burns(BlockState state) {
		return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
	}

	/** The ball of fire, of which only the flash is seen. */
	@Override
	public void onLeftClick(ItemStack stack, ServerLevel level, ServerPlayer player) {
		swing(stack, player);
		sound(level, player, Ee2Sounds.WALL, 1.0F, 1.0F);
		PyrokinesisEntity.fire(level, player);
	}

	@Override
	public boolean fireproof() {
		return true;
	}
}

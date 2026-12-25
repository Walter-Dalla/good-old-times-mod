package com.goodoldtimes.ee2.ring;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Look;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.ring.Harvest.Garden;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Harvest Goddess Band: plants grow around who carries it, and are reaped while it is switched on, which costs time.
 * The attack button fertilises, a click on soil plants ({@link Harvest}).
 */
public class HarvestRingItem extends SwitchedItem {
	/** Bone meal for one use of the attack button. */
	private static final int BONE_MEAL = 4;
	private static final float FLASH_VOLUME = 0.7F;

	public HarvestRingItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		Harvest.grow(garden(stack, level, player), head(player));
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		Harvest.reap(garden(stack, level, player), head(player));
	}

	@Override
	public void onLeftClick(ItemStack stack, ServerLevel level, ServerPlayer player) {
		flash(level, player);
		Harvest.fertilise(garden(stack, level, player), head(player), () -> PowerPayer.payItem(player, Items.BONE_MEAL, BONE_MEAL), () -> flash(level, player));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		BlockPos clicked = context.getClickedPos();
		if (!Harvest.isPlantable(context.getLevel().getBlockState(clicked))) {
			return InteractionResult.PASS;
		}
		if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
			Harvest.plant(garden(context.getItemInHand(), level, player), clicked, Look.of(player.getXRot(), player.getYRot()),
					item -> PowerPayer.payItem(player, item, 1));
		}
		return InteractionResult.SUCCESS;
	}

	/** Nothing can be dug with the band in the hand. */
	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return 0.0F;
	}

	/** Crafting gives back a new band, switched off. */
	@Override
	public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
		return new ItemStackTemplate(this);
	}

	private static Garden garden(ItemStack stack, ServerLevel level, ServerPlayer player) {
		return new Garden(level, pos -> level.hasChunkAt(pos) && AreaBinding.mayChange(level, player, pos, Direction.UP, stack), level.getRandom(),
				Garden.BAND_SMOKES);
	}

	private static BlockPos head(ServerPlayer player) {
		return AreaBinding.pos(Cell.head(player.getX(), player.getY(), player.getZ()));
	}

	private static void flash(ServerLevel level, ServerPlayer player) {
		play(level, player, Ee2Sounds.FLASH, FLASH_VOLUME, 1.0F);
	}
}

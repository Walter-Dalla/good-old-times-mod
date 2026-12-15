package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.world.SickleRule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A sickle ({@code docs/modpack/redpower-2-ferramentas.md}, section Foices): any block a player breaks
 * with it also cuts the plants of {@link SickleRule} around it.
 */
public class SickleItem extends Item {
	public SickleItem(Properties properties) {
		super(properties);
	}

	/** One use when something was cut, however much; none otherwise, whatever the block broken. */
	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
		if (!(level instanceof ServerLevel server) || !(miner instanceof ServerPlayer player)) {
			return false;
		}
		boolean cut = SickleRule.harvest(new Field(server, player, stack), pos.getX(), pos.getY(), pos.getZ());
		if (cut) {
			stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
		}
		return cut;
	}

	/** The plants around the broken block, each broken in the steps the game takes for a block a player breaks. */
	private static final class Field implements SickleRule.World {
		private final ServerLevel level;
		private final ServerPlayer player;
		private final ItemStack sickle;
		/** The plant {@link #remove} took last, which {@link #drop} reads. */
		private BlockState plant;

		Field(ServerLevel level, ServerPlayer player, ItemStack sickle) {
			this.level = level;
			this.player = player;
			this.sickle = sickle;
		}

		/** The class covers flowers, grass, ferns, crops, saplings, mushrooms, flax and the indigo flower; not leaves, vines or sugar cane. */
		@Override
		public boolean isPlant(int x, int y, int z) {
			return level.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof VegetationBlock;
		}

		/** A plant two blocks high drops here, before it goes, as when a player breaks it. */
		@Override
		public boolean remove(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			BlockState state = level.getBlockState(pos);
			plant = state.getBlock().playerWillDestroy(level, pos, state, player);
			if (!level.removeBlock(pos, false)) {
				return false;
			}
			plant.getBlock().destroy(level, pos, plant);
			return true;
		}

		@Override
		public void drop(int x, int y, int z) {
			if (player.hasCorrectToolForDrops(plant)) {
				plant.getBlock().playerDestroy(level, player, new BlockPos(x, y, z), plant, null, sickle);
			}
		}
	}
}

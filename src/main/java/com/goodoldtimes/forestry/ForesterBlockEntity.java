package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.ForesterRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The forester in the world: the slot, the energy and the plants around it of its
 * {@link ForesterRule}. Automation, on every face, puts catalyst in and takes nothing out; by hand
 * the slot takes any item, as in the original.
 */
public class ForesterBlockEntity extends MillBlockEntity {
	private static final int SLOT_COUNT = 1;
	private static final int CATALYST_SLOT = 0;
	/** A game sapling grows in two steps, the first of which only readies it. */
	private static final int SAPLING_STEPS = 2;
	private static final DustParticleOptions GREEN_DUST = new DustParticleOptions(0x00FF00, 1.0F);

	private final ForesterRule rule = new ForesterRule(new Host());

	public ForesterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryMills.FORESTER_ENTITY, pos, state, SLOT_COUNT, new MjBuffer(10, 50, 200, 500));
	}

	/** The rule's turn, slot and plants. */
	private final class Host extends Slots implements ForesterRule.Host {
		@Override
		public int charge() {
			return mill().charge();
		}

		@Override
		public void arm(float speed) {
			mill().arm(speed);
		}

		@Override
		public @Nullable String item() {
			return itemAt(CATALYST_SLOT);
		}

		@Override
		public void useOne() {
			remove(CATALYST_SLOT, 1);
		}

		@Override
		public String idAt(int dx, int dy, int dz) {
			return BuiltInRegistries.BLOCK.getKey(stateAt(dx, dy, dz).getBlock()).toString();
		}

		@Override
		public boolean isNaturalLog(int dx, int dy, int dz) {
			return stateAt(dx, dy, dz).is(BlockTags.OVERWORLD_NATURAL_LOGS);
		}

		/** By the block and not by the game's tag, which holds the azaleas too; a hanging propagule is a fruit. */
		@Override
		public boolean isSapling(int dx, int dy, int dz) {
			BlockState state = stateAt(dx, dy, dz);
			return state.getBlock() instanceof SaplingBlock && !state.getValueOrElse(MangrovePropaguleBlock.HANGING, false);
		}

		/** Asked of wheat only. */
		@Override
		public int ageAt(int dx, int dy, int dz) {
			return stateAt(dx, dy, dz).getValueOrElse(CropBlock.AGE, 0);
		}

		@Override
		public void grow(int dx, int dy, int dz) {
			ServerLevel server = server();
			BlockPos pos = worldPosition.offset(dx, dy, dz);
			BlockState state = server.getBlockState(pos);
			RandomSource random = server.getRandom();
			switch (state.getBlock()) {
				case GermlingBlock _ -> FarmGrowth.grow(server, pos, random);
				case SaplingBlock sapling -> {
					for (int step = 0; step < SAPLING_STEPS && server.getBlockState(pos).is(sapling); step++) {
						sapling.advanceTree(server, pos, server.getBlockState(pos), random);
					}
				}
				case CropBlock crop -> server.setBlock(pos, crop.getStateForAge(crop.getMaxAge()), Block.UPDATE_ALL);
				default -> {
				}
			}
		}

		private BlockState stateAt(int dx, int dy, int dz) {
			return server().getBlockState(worldPosition.offset(dx, dy, dz));
		}
	}

	/** The rule runs on the server only. */
	private ServerLevel server() {
		return (ServerLevel) Objects.requireNonNull(level);
	}

	@Override
	protected boolean work() {
		return rule.work();
	}

	@Override
	protected void fire() {
		puff(server(), GREEN_DUST);
		rule.fire();
	}

	@Override
	protected void clicked(Player player) {
		player.openMenu(this);
	}

	@Override
	protected int workState() {
		return Objects.hash(super.workState(), rule.save());
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		String item = idOf(stack);
		return item != null && rule.canInsert(item);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return rule.canExtract();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.load(loadWalk(input));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		saveWalk(output, rule.save());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return ForesterMenu.server(containerId, inventory, this);
	}
}

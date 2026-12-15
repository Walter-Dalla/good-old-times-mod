package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.RainTankRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The rain tank in the world: the sky, the slots and the pipes of its {@link RainTankRule}. Pipes
 * fill it with water only and may drain it. Automation, on every face, puts empty containers for
 * water in and takes the filled ones out.
 * <p>
 * Besides what every machine saves: {@code FillingTime}, {@code FillingTotalTime} and
 * {@code UsedEmpty} (an id, absent when there is none), named as in the original, and
 * {@code PendingProduct} (an id, absent when there is none), which the original lost.
 */
public class RainTankBlockEntity extends FactoryMachineBlockEntity {
	private static final int SLOT_COUNT = 2;
	private static final String FILLING_TIME_TAG = "FillingTime";
	private static final String FILLING_TOTAL_TIME_TAG = "FillingTotalTime";
	private static final String USED_EMPTY_TAG = "UsedEmpty";
	private static final String PENDING_PRODUCT_TAG = "PendingProduct";

	private final RainTankRule rule = new RainTankRule(new Host());

	public RainTankBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryBottling.RAIN_TANK_ENTITY, pos, state, SLOT_COUNT,
				new MjBuffer(RainTankRule.MIN_MJ, RainTankRule.MAX_MJ, RainTankRule.ACTIVATION_MJ, RainTankRule.CAPACITY_MJ));
	}

	/** The rule's slots and sky. */
	private final class Host extends Slots implements RainTankRule.Host {
		@Override
		public void add(int slot, String id, int count) {
			put(slot, id, count);
		}

		/**
		 * The biome alone answers, whatever the weather and the roof: a place without precipitation
		 * and one where snow falls are refused.
		 */
		@Override
		public boolean canRain() {
			Level world = world();
			return world.getBiome(worldPosition).value().getPrecipitationAt(worldPosition, world.getSeaLevel()) == Biome.Precipitation.RAIN;
		}

		@Override
		public boolean openSky() {
			return world().canSeeSky(worldPosition.above());
		}

		@Override
		public boolean raining() {
			return world().isRaining();
		}

		private Level world() {
			return Objects.requireNonNull(level);
		}
	}

	/** The rule (gametests and the menu read it). */
	public RainTankRule rule() {
		return rule;
	}

	@Override
	protected boolean work() {
		return rule.work();
	}

	@Override
	protected void update() {
		rule.update();
	}

	@Override
	protected int workState() {
		return Objects.hash(rule.fillingTime(), rule.fillingTotalTime(), rule.usedEmpty(), rule.pendingProduct());
	}

	@Override
	public Tank resourceTank() {
		return rule.tank();
	}

	@Override
	protected int fillResource(String fluid, int units, boolean doFill) {
		return rule.fill(fluid, units, doFill);
	}

	@Override
	protected boolean drainsResource() {
		return true;
	}

	@Override
	public ForestryError error() {
		return ForestryError.of(rule.status());
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot == RainTankRule.EMPTY_SLOT && RainTankRule.acceptsEmpty(idOf(stack));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == RainTankRule.PRODUCT_SLOT;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.restore(rule.tank().amount(), input.getIntOr(FILLING_TIME_TAG, 0), input.getIntOr(FILLING_TOTAL_TIME_TAG, 0),
				input.getString(USED_EMPTY_TAG).orElse(null), input.getString(PENDING_PRODUCT_TAG).orElse(null));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(FILLING_TIME_TAG, rule.fillingTime());
		output.putInt(FILLING_TOTAL_TIME_TAG, rule.fillingTotalTime());
		if (rule.usedEmpty() != null) {
			output.putString(USED_EMPTY_TAG, rule.usedEmpty());
		}
		if (rule.pendingProduct() != null) {
			output.putString(PENDING_PRODUCT_TAG, rule.pendingProduct());
		}
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return RainTankMenu.server(containerId, inventory, this);
	}
}

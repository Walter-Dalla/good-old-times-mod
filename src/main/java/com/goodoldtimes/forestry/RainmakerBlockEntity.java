package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.MillRule.RainCharge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The rainmaker in the world: one {@link RainCharge}, from the player's hand or from a pipe, arms it,
 * and its firing starts or stops the rain. It uses no energy and offers no MJ receiver; the store of
 * the machine base stays empty.
 * <p>
 * What a pipe puts in waits for the next tick in a slot of one item that has no screen. Besides what
 * every mill saves: {@code Duration} and {@code Reverse}, named as in the original.
 */
public class RainmakerBlockEntity extends MillBlockEntity {
	private static final int SLOT_COUNT = 1;
	private static final int CHARGE_SLOT = 0;
	private static final String DURATION_TAG = "Duration";
	private static final String REVERSE_TAG = "Reverse";
	private static final float THUNDER_VOLUME = 4.0F;

	/** Ticks of rain of the charge it burns. */
	private int duration;
	/** Whether the charge it burns stops the rain. */
	private boolean reverse;

	public RainmakerBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryMills.RAINMAKER_ENTITY, pos, state, SLOT_COUNT, new MjBuffer(0, 0, 0, 0));
	}

	private static @Nullable RainCharge chargeOf(ItemStack stack) {
		if (stack.is(ForestryMills.IODINE_CHARGE)) {
			return RainCharge.IODINE;
		}
		return stack.is(ForestryMills.DISSIPATION_CHARGE) ? RainCharge.DISSIPATION : null;
	}

	/** At rest, with no charge waiting. */
	private boolean takesCharge() {
		return charge() == 0 && getItem(CHARGE_SLOT).isEmpty();
	}

	private void arm(RainCharge charge) {
		mill().arm(charge.speed());
		duration = charge.duration();
		reverse = charge.reverse();
		setChanged();
	}

	@Override
	protected void clicked(Player player) {
		ItemStack held = player.getMainHandItem();
		RainCharge charge = chargeOf(held);
		if (charge != null && takesCharge()) {
			held.consume(1, player);
			arm(charge);
		}
	}

	@Override
	protected boolean work() {
		return false;
	}

	@Override
	protected void update() {
		RainCharge waiting = chargeOf(getItem(CHARGE_SLOT));
		if (waiting != null && charge() == 0) {
			removeItem(CHARGE_SLOT, 1);
			arm(waiting);
		}
		super.update();
	}

	@Override
	protected void fire() {
		ServerLevel server = (ServerLevel) Objects.requireNonNull(level);
		RandomSource random = server.getRandom();
		server.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, THUNDER_VOLUME,
				(1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F) * 0.7F);
		puff(server, ParticleTypes.POOF);
		WeatherData weather = server.getWeatherData();
		if (reverse) {
			weather.setRaining(false);
		} else {
			// The game reads this time first and turns the rain off again while any of it is left.
			weather.setClearWeatherTime(0);
			weather.setRaining(true);
			weather.setRainTime(duration);
		}
		duration = 0;
		reverse = false;
	}

	@Override
	protected int workState() {
		return Objects.hash(super.workState(), duration, reverse);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return chargeOf(stack) != null && takesCharge();
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		duration = input.getIntOr(DURATION_TAG, 0);
		reverse = input.getBooleanOr(REVERSE_TAG, false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(DURATION_TAG, duration);
		output.putBoolean(REVERSE_TAG, reverse);
	}
}

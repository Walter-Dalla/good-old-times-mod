package com.goodoldtimes.ic2;

import java.util.List;

import com.goodoldtimes.ic2.device.SmallDeviceRules;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * The Tesla coil ({@code docs/modpack/industrialcraft-2-aparelhos.md} § Bobina de Tesla), over
 * {@link SmallDeviceRules.Tesla}: under redstone it shocks every living thing around it with
 * electricity. A sink of the EU network on every face; a packet above
 * {@link SmallDeviceRules.Tesla#MAX_INPUT} blows it up. Saves {@code energy}.
 */
public class TeslaBlockEntity extends BlockEntity implements EuSink, MachineBlock.Ticking {
	private static final String ENERGY_TAG = "energy";
	/** Red dust over each victim, one per point of damage. */
	private static final DustParticleOptions RED = new DustParticleOptions(0xFF0000, 1.0F);
	private static final double DUST_SPREAD = 0.3;

	private final SmallDeviceRules.Tesla rule = new SmallDeviceRules.Tesla();

	public TeslaBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Devices.TESLA_COIL_ENTITY, pos, state);
	}

	public SmallDeviceRules.Tesla rule() {
		return rule;
	}

	@Override
	public void serverTick(ServerLevel level) {
		int before = rule.energy();
		int damage = rule.tick(level.hasNeighborSignal(worldPosition));
		if (damage > 0 && shock(level, damage)) {
			rule.hit();
		}
		if (rule.energy() != before) {
			setChanged();
		}
	}

	/**
	 * Hurts every living thing in reach; returns whether there was any. Armor stands are not
	 * victims: 1.95b hit mobs and players, and armor stands did not exist.
	 */
	private boolean shock(ServerLevel level, int damage) {
		int range = SmallDeviceRules.Tesla.RANGE;
		AABB area = new AABB(worldPosition.getX() - range, worldPosition.getY() - range, worldPosition.getZ() - range,
				worldPosition.getX() + range + 1, worldPosition.getY() + range + 1, worldPosition.getZ() + range + 1);
		List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area,
				entity -> entity.isAlive() && !entity.isSpectator() && !(entity instanceof ArmorStand));
		DamageSource electricity = level.damageSources().source(Ic2Energy.ELECTRICITY);
		for (LivingEntity victim : victims) {
			victim.hurtServer(level, electricity, damage);
			level.sendParticles(RED, victim.getX(), victim.getY() + victim.getBbHeight() / 2.0, victim.getZ(), damage,
					DUST_SPREAD, victim.getBbHeight() / 2.0, DUST_SPREAD, 0.0);
		}
		return !victims.isEmpty();
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return false;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return true;
	}

	@Override
	public boolean demands() {
		return rule.demands();
	}

	@Override
	public int inject(EuSide from, int amount) {
		if (SmallDeviceRules.Tesla.explodes(amount)) {
			if (!isRemoved() && level instanceof ServerLevel serverLevel) {
				Ic2Energy.explodeMachine(serverLevel, worldPosition);
			}
			return 0;
		}
		int rest = rule.inject(amount);
		setChanged();
		return rest;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(ENERGY_TAG, rule.energy());
	}
}

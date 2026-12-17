package com.goodoldtimes.portalgun;

import com.goodoldtimes.portalgun.rule.TurretRule;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The radio ({@code docs/modpack/portal-gun-dispositivos.md}, section "Rádio"): a small box that falls,
 * plays its pieces in a loop while on, and leaves its item at the first damage. Saved: {@code on} and
 * {@code piece}, the one it plays next, from 1.
 */
public class RadioEntity extends Entity {
	private static final EntityDataAccessor<Boolean> ON = SynchedEntityData.defineId(RadioEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> PIECE = SynchedEntityData.defineId(RadioEntity.class, EntityDataSerializers.INT);

	/** Side of its box, in blocks. */
	static final float SIZE = 0.4F;
	/** Ticks from one piece to the next: each lasts a second. */
	public static final int PIECE_TICKS = 20;
	private static final int FIRST_PIECE = 1;

	/** It falls as the creature the original made it. */
	private static final double GRAVITY = 0.08;
	private static final double FALL_DRAG = 0.98;
	private static final double AIR_DRAG = 0.91;
	/** The part of its speed along the ground it keeps on an ordinary block. */
	private static final double GROUND_DRAG = 0.6 * AIR_DRAG;

	private static final String ON_TAG = "on";
	private static final String PIECE_TAG = "piece";

	/** Ticks until the next piece starts; not saved. */
	private int wait;

	public RadioEntity(EntityType<? extends RadioEntity> type, Level level) {
		super(type, level);
		blocksBuilding = true;
	}

	/** A radio, on, standing in the middle of {@code cell}, turned towards whoever placed it to the nearest 45 degrees, added to the level. */
	static RadioEntity place(ServerLevel level, BlockPos cell, float playerYaw) {
		RadioEntity radio = new RadioEntity(PortalGunCubes.TEST_RADIO, level);
		// The turn of a singing turret: the same steps of the player's yaw, and half a turn.
		radio.snapTo(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5, TurretRule.placementYaw(playerYaw, TurretRule.Kind.SINGING), 0.0F);
		level.addFreshEntity(radio);
		return radio;
	}

	/** Whether it plays. On both sides. */
	public boolean isOn() {
		return entityData.get(ON);
	}

	/** The piece it plays next, from 1 to the last. On both sides. */
	public int piece() {
		return entityData.get(PIECE);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() || isRemoved()) {
			return;
		}
		clearFire();
		fall();
		if (isOn() && !isRemoved()) {
			wait--;
			if (wait < 1) {
				wait = PIECE_TICKS;
				playSound(PortalGunSounds.RADIO.get(piece() - FIRST_PIECE), PortalGunSounds.VOLUME_RADIO, 1.0F);
				entityData.set(PIECE, piece() < PortalGunSounds.RADIO.size() ? piece() + 1 : FIRST_PIECE);
			}
		}
	}

	private void fall() {
		move(MoverType.SELF, getDeltaMovement());
		applyEffectsFromBlocks();
		Vec3 speed = getDeltaMovement();
		double drag = onGround() ? GROUND_DRAG : AIR_DRAG;
		setDeltaMovement(speed.x * drag, (speed.y - GRAVITY) * FALL_DRAG, speed.z * drag);
	}

	/** Turns it on or off; off, it goes back to the first piece. */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		if (!level().isClientSide()) {
			boolean on = !isOn();
			entityData.set(ON, on);
			if (!on) {
				entityData.set(PIECE, FIRST_PIECE);
				wait = 0;
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Any damage leaves its item, but for fire, which does nothing to it; lava is not fire here. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isRemoved() || isInvulnerableToBase(source) || source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypes.LAVA)) {
			return false;
		}
		discard();
		PortalGunCubes.dropNear(level, position(), PortalGunCubes.RADIO_ITEM);
		return true;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(PortalGunCubes.RADIO_ITEM);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ON, true);
		builder.define(PIECE, FIRST_PIECE);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putBoolean(ON_TAG, isOn());
		output.putInt(PIECE_TAG, piece());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(ON, input.getBooleanOr(ON_TAG, true));
		entityData.set(PIECE, Math.clamp(input.getIntOr(PIECE_TAG, FIRST_PIECE), FIRST_PIECE, PortalGunSounds.RADIO.size()));
	}
}

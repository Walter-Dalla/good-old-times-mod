package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoveSimulationType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A bundle of drops lying in the world ({@code docs/modpack/equivalent-exchange-2-armazenamento.md} § Loot ball). It
 * moves like a dropped item, takes no damage and lasts until it is empty or its time is over. Players, chests and bags
 * empty it stack by stack; a stack is only ever taken whole, and the others stay.
 */
public class LootBallEntity extends Entity {
	/** Ticks a ball lasts, with whatever is still in it. */
	public static final int LIFETIME = 12000;
	/** Width and height. */
	static final float SIZE = 0.25F;

	private static final double GRAVITY = 0.04;
	private static final float DRAG = 0.98F;
	private static final double BOUNCE = -0.5;
	private static final String ITEMS_TAG = "items";
	private static final String AGE_TAG = "age";

	private final List<ItemStack> items = new ArrayList<>();
	private int age;
	private int pickUpDelay;
	/** The game time of the last pull; the mark counts only in that tick. */
	private long pulledAt = Long.MIN_VALUE;

	public LootBallEntity(EntityType<? extends LootBallEntity> type, Level level) {
		super(type, level);
	}

	/**
	 * A ball that jumps up a little to a random side. Not yet added to the level.
	 *
	 * @param x the position of its centre, as {@code y} and {@code z}
	 * @param items taken over by the ball
	 */
	public LootBallEntity(Level level, double x, double y, double z, List<ItemStack> items) {
		this(Ee2Bag.LOOT_BALL_ENTITY, level);
		setPos(x, y - SIZE / 2, z);
		setDeltaMovement(random.nextDouble() * 0.2 - 0.1, 0.2, random.nextDouble() * 0.2 - 0.1);
		items.stream().filter(stack -> !stack.isEmpty()).forEach(this.items::add);
	}

	/** What is still in it: the ball's own stacks, only to be read. */
	public List<ItemStack> items() {
		return List.copyOf(items);
	}

	/** Ticks until a player can take from it. */
	public void setPickUpDelay(int ticks) {
		pickUpDelay = ticks;
	}

	/** A storage pulled the ball: for the rest of this tick no player takes from it. */
	public void markPulled() {
		pulledAt = level().getGameTime();
	}

	/**
	 * Offers every stack to {@code taker}, which leaves in it what it does not take; the ball goes when nothing is left.
	 * A ball that is still there is free for a player at once, also when a storage has just pulled it: one that is full
	 * would otherwise keep it for ever.
	 */
	public void empty(Consumer<ItemStack> taker) {
		if (isRemoved()) {
			return;
		}
		List<ItemStack> offered = List.copyOf(items);
		items.clear(); // before giving any: a second taker must not find a stack that is already on its way
		for (ItemStack stack : offered) {
			taker.accept(stack);
			if (!stack.isEmpty()) {
				items.add(stack);
			}
		}
		pulledAt = Long.MIN_VALUE;
		if (items.isEmpty()) {
			discard();
		}
	}

	@Override
	public void playerTouch(Player player) {
		if (level().isClientSide() || pickUpDelay > 0 || pulledAt == level().getGameTime()) {
			return;
		}
		empty(stack -> {
			if (hasRoom(player.getInventory(), stack)) {
				level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
						((random.nextFloat() - random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
				player.getInventory().add(stack);
			}
		});
	}

	/** Whether one slot, without the off hand and the armour, takes the whole stack. */
	private static boolean hasRoom(Inventory inventory, ItemStack stack) {
		for (ItemStack held : inventory.getNonEquipmentItems()) {
			if (held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack) && held.getCount() <= held.getMaxStackSize() - stack.getCount()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		xo = getX();
		yo = getY();
		zo = getZ();
		applyGravity();
		AABB box = getBoundingBox();
		noPhysics = !level().isClientSide() && !level().noCollision(this, box.deflate(1.0E-7));
		if (noPhysics) {
			moveTowardsClosestSpace(getX(), (box.minY + box.maxY) / 2, getZ());
		}
		move(MoverType.SELF, getDeltaMovement());
		applyEffectsFromBlocks();
		float drag = onGround() ? level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction() * DRAG : DRAG;
		Vec3 motion = getDeltaMovement().multiply(drag, DRAG, drag);
		setDeltaMovement(onGround() && motion.y < 0 ? motion.multiply(1, BOUNCE, 1) : motion);
		if (!level().isClientSide()) {
			if (pickUpDelay > 0) {
				pickUpDelay--;
			}
			age++;
			if (age >= LIFETIME) {
				discard();
			}
		}
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	/** The block right under it, as for a dropped item. */
	@Override
	public BlockPos getBlockPosBelowThatAffectsMyMovement() {
		return getOnPos(0.999999F);
	}

	/** Moved on both sides, as a dropped item, so that it does not jerk on the screen. */
	@Override
	public MoveSimulationType getMoveSimulationType() {
		return MoveSimulationType.SERVER_AND_CLIENT;
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putInt(AGE_TAG, age);
		ValueOutput.TypedOutputList<ItemStack> saved = output.list(ITEMS_TAG, ItemStack.CODEC);
		items.forEach(saved::add);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		age = input.getIntOr(AGE_TAG, 0);
		items.clear();
		input.listOrEmpty(ITEMS_TAG, ItemStack.CODEC).forEach(items::add);
	}
}

package com.goodoldtimes.ee2.ring;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Rings;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Look;
import com.goodoldtimes.ee2.element.ElementComponents;
import com.goodoldtimes.ee2.element.ElementItem;
import com.goodoldtimes.ee2.element.HotbarGift;
import com.goodoldtimes.ee2.element.IgnitionRingItem;
import com.goodoldtimes.ee2.element.PushRule;
import com.goodoldtimes.ee2.element.PushRule.Push;
import com.goodoldtimes.ee2.element.ZeroRingItem;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.ring.Harvest.Garden;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Ring of Arcana: the rings of ignition, zero, the Swiftwolf and the harvest in one, a {@link Mode} at a time, with
 * numbers of its own ({@code docs/modpack/equivalent-exchange-2-aneis.md}, "Ring of Arcana"). What it does exactly as one of
 * them is that ring's own code, run on this stack.
 */
public class ArcaneRingItem extends ElementItem implements HotbarGift {
	/** The element at work, in the order the extra key goes through them. */
	public enum Mode implements StringRepresentable {
		ICE("ice"),
		FIRE("fire"),
		WIND("wind"),
		EARTH("earth");

		public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);

		private final String name;

		Mode(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return name;
		}

		private Mode next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	/** The charge its wall of fire has, though the ring itself has none. */
	private static final int WALL_CHARGE = 10;
	private static final int FREEZE_RADIUS = 1;
	/** Blocks to each side of the eyes in which it calls lightning and pushes. */
	private static final double RANGE = 5.0;
	/** Ticks between two bolts of the release key. */
	private static final int BOLT_WAIT = 20;
	/** While it pushes, one target in this many is struck each tick. */
	private static final int BOLT_CHANCE = 1200;
	private static final int STORM = 300;
	private static final int BONE_MEAL = 4;

	public ArcaneRingItem(Item.Properties properties) {
		super(properties, 0);
	}

	/** Ice on a ring that was never in an inventory; its first tick there makes it fire, as in the original. */
	public static Mode mode(ItemStack stack) {
		return stack.getOrDefault(Ee2Rings.ARCANE_MODE, Mode.ICE);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (!stack.has(Ee2Rings.ARCANE_MODE)) {
			nextMode(stack);
		}
		super.inventoryTick(stack, level, owner, slot);
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		nextMode(stack);
	}

	private static void nextMode(ItemStack stack) {
		stack.set(Ee2Rings.ARCANE_MODE, mode(stack).next());
	}

	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		toggle(stack, level, player);
	}

	/** Shoots what the ring of the element shoots; the earth shoots nothing. */
	@Override
	protected void useInAir(ItemStack stack, ServerLevel level, ServerPlayer player) {
		switch (mode(stack)) {
			case ICE -> Ee2Elements.ZERO_RING.onLeftClick(stack, level, player);
			case FIRE -> Ee2Elements.RING_OF_IGNITION.onLeftClick(stack, level, player);
			case WIND -> Ee2Elements.SWIFTWOLFS_RENDING_GALE.onRelease(stack, level, player);
			case EARTH -> {
			}
		}
	}

	/** Plants, whatever the element. */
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

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		switch (mode(stack)) {
			case ICE -> {
				sound(level, player, Ee2Sounds.WALL, 1.0F, 1.0F);
				ZeroRingItem.freeze(level, player, head(player), FREEZE_RADIUS);
			}
			case FIRE -> {
				sound(level, player, Ee2Sounds.WALL, 1.0F, 1.0F);
				IgnitionRingItem.fireWall(level, player, WALL_CHARGE);
			}
			case WIND -> strikeOne(stack, level, player);
			case EARTH -> {
				flash(level, player);
				Harvest.fertilise(garden(stack, level, player), head(player), () -> PowerPayer.payItem(player, Items.BONE_MEAL, BONE_MEAL),
						() -> flash(level, player));
			}
		}
	}

	/** Lightning on the first monster near that stands under the open sky, in any weather. */
	private static void strikeOne(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (waits(stack, level)) {
			return;
		}
		for (Monster monster : level.getEntitiesOfClass(Monster.class, reach(player))) {
			if (level.canSeeSky(monster.blockPosition())) {
				bolt(level, monster.position());
				stack.set(ElementComponents.READY, level.getGameTime() + BOLT_WAIT);
				return;
			}
		}
	}

	/** A time further away than one wait comes from another world, and does not count. */
	private static boolean waits(ItemStack stack, ServerLevel level) {
		Long ready = stack.get(ElementComponents.READY);
		return ready != null && level.getGameTime() < ready && ready - level.getGameTime() <= BOLT_WAIT;
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	/** Ice, fire and wind work here and not in {@link #active}: they act before the tick is paid, and the wind pays one of its own. */
	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		// A mace needs the height of the fall for its smash.
		if (!(player.getMainHandItem().getItem() instanceof MaceItem)) {
			player.resetFallDistance();
		}
		if (stack.has(ElementComponents.READY) && !waits(stack, level)) {
			stack.remove(ElementComponents.READY);
		}
		Mode mode = mode(stack);
		if (mode == Mode.EARTH) {
			// Also puts out the fire at the feet.
			Ee2Elements.RING_OF_IGNITION.passive(stack, level, player);
			Harvest.grow(garden(stack, level, player), head(player));
			return;
		}
		HotbarGift.coolDown(player);
		if (!isOn(stack)) {
			return;
		}
		switch (mode) {
			case ICE -> Ee2Elements.ZERO_RING.active(stack, level, player);
			case FIRE -> Ee2Elements.RING_OF_IGNITION.active(stack, level, player);
			case WIND -> blow(stack, level, player);
			case EARTH -> {
			}
		}
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (mode(stack) == Mode.EARTH) {
			Harvest.reap(garden(stack, level, player), head(player));
		}
	}

	/** One tick of wind, paid apart from the tick of being switched on. */
	private void blow(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (!HotbarGift.hasTime(player, stack, () -> renew(stack, player))) {
			onToggle(stack, level, player);
			return;
		}
		push(level, player);
		PowerPayer.setDuration(player, this, PowerPayer.duration(player, this) - 1);
	}

	/** Pushes monsters and shots away, now and then with lightning, and brings a thunderstorm. */
	private static void push(ServerLevel level, ServerPlayer player) {
		// The middle of the push is half a block off the eyes on each axis.
		Vec3 middle = eyes(player).add(0.5, 0.5, 0.5);
		for (Entity entity : level.getEntitiesOfClass(Entity.class, reach(player),
				near -> near instanceof Monster || near instanceof AbstractArrow || near instanceof AbstractHurtingProjectile)) {
			if (level.getRandom().nextInt(BOLT_CHANCE) == 0 && level.canSeeSky(entity.blockPosition())) {
				bolt(level, entity.position());
			}
			Vec3 away = entity.position().subtract(middle);
			Push push = PushRule.push(away.x, away.y, away.z);
			if (!push.equals(Push.NONE)) {
				entity.addDeltaMovement(new Vec3(push.x(), push.y(), push.z()));
				entity.needsSync = true;
			}
		}
		WeatherData weather = level.getWeatherData();
		if (!weather.isThundering()) {
			weather.setThundering(true);
			weather.setThunderTime(STORM);
		}
	}

	/** Lightning at {@code at}, which nobody is to blame for. */
	public static void bolt(ServerLevel level, Vec3 at) {
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.snapTo(at.x, at.y, at.z);
			level.addFreshEntity(bolt);
		}
	}

	private static Vec3 eyes(ServerPlayer player) {
		return player.position().add(0.0, Shape.EYES, 0.0);
	}

	private static AABB reach(ServerPlayer player) {
		return AABB.ofSize(eyes(player), 2 * RANGE, 2 * RANGE, 2 * RANGE);
	}

	private static Garden garden(ItemStack stack, ServerLevel level, ServerPlayer player) {
		return new Garden(level, pos -> level.hasChunkAt(pos) && AreaBinding.mayChange(level, player, pos, Direction.UP, stack), level.getRandom(), 1);
	}

	private static void flash(ServerLevel level, ServerPlayer player) {
		sound(level, player, Ee2Sounds.FLASH, 0.7F, 1.0F);
	}

	@Override
	public boolean fireproof() {
		return true;
	}

	@Override
	public boolean softLanding() {
		return true;
	}

	@Override
	public Lift lift(ServerPlayer player) {
		return Lift.MAY_FLY;
	}

	/** As an ingredient it stays in the grid, as a new one. */
	@Override
	public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
		return new ItemStackTemplate(this);
	}
}

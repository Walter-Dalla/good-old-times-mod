package com.goodoldtimes.forestry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A full crate: {@link #UNITS} of one item. Used in the hand, one crate of the stack is opened and its
 * content is thrown in front of the player, as one stack. The carpenter packs and unpacks it by recipe.
 */
public final class CrateItem extends Item {
	/** How many of the content a crate holds. */
	public static final int UNITS = 9;

	/** Ticks before anyone may pick the thrown content up. */
	private static final int PICKUP_DELAY = 40;
	private static final float THROW_SPEED = 0.3F;
	/** Upward speed on top of the throw's own, and the most that chance adds to it or takes from it. */
	private static final float LIFT = 0.1F;
	/** The most that chance adds to the throw sideways. */
	private static final float SPREAD = 0.02F;
	/** From the feet of an item on the ground to its middle, which the original put at the player's eyes. */
	private static final double HALF_ITEM = 0.125;

	private final Identifier content;

	/** @param content the id of the item the crate holds, which may be registered later */
	public CrateItem(Properties properties, String content) {
		super(properties);
		this.content = Identifier.parse(content);
	}

	/** The item the crate holds. */
	public Item content() {
		return BuiltInRegistries.ITEM.getValue(content);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server) {
			server.addFreshEntity(thrown(server, player));
		}
		player.getItemInHand(hand).consume(1, player);
		return InteractionResult.SUCCESS;
	}

	private ItemEntity thrown(ServerLevel level, Player player) {
		RandomSource random = level.getRandom();
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		float pitch = player.getXRot() * Mth.DEG_TO_RAD;
		float angle = random.nextFloat() * Mth.TWO_PI;
		float spread = random.nextFloat() * SPREAD;
		ItemEntity entity = new ItemEntity(level, player.getX(), player.getEyeY() - HALF_ITEM, player.getZ(), new ItemStack(content(), UNITS),
				-Mth.sin(yaw) * Mth.cos(pitch) * THROW_SPEED + Mth.cos(angle) * spread,
				-Mth.sin(pitch) * THROW_SPEED + LIFT + (random.nextFloat() - random.nextFloat()) * LIFT,
				Mth.cos(yaw) * Mth.cos(pitch) * THROW_SPEED + Mth.sin(angle) * spread);
		entity.setPickUpDelay(PICKUP_DELAY);
		return entity;
	}
}

package com.goodoldtimes.ic2;

import java.util.Locale;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.LaserRule;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The mining laser ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Laser de mineração).
 * Its mode is the {@link Ic2Laser#LASER_MODE} component. Right-click with the mode switch key
 * held: next mode. Otherwise it spends the mode's cost and fires the mode's beams; the horizontal
 * mode fires only from a click on a block.
 */
public class MiningLaserItem extends Item implements ElectricItem {
	private static final ElectricSpec SPEC = new ElectricSpec(LaserRule.CAPACITY, LaserRule.LIMIT, LaserRule.TIER, false);

	public MiningLaserItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public ElectricSpec spec() {
		return SPEC;
	}

	/** The stack's mode; the first one when it has none. */
	public static LaserRule.Mode mode(ItemStack stack) {
		LaserRule.Mode[] modes = LaserRule.Mode.values();
		return modes[Math.clamp(stack.getOrDefault(Ic2Laser.LASER_MODE, 0), 0, modes.length - 1)];
	}

	/** The translatable name of a mode, as the mode switch line shows it. */
	public static Component modeName(LaserRule.Mode mode) {
		return Component.translatable("item." + GoodOldTimes.MOD_ID + ".mining_laser.mode." + mode.name().toLowerCase(Locale.ROOT));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		LaserRule.Mode mode = mode(stack);
		if (Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH)) {
			LaserRule.Mode next = mode.next();
			stack.set(Ic2Laser.LASER_MODE, next.ordinal());
			player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + ".laser_mode", modeName(next)));
			return InteractionResult.SUCCESS;
		}
		if (mode == LaserRule.Mode.HORIZONTAL || !Ic2Electric.use(stack, mode.cost(), player)) {
			return InteractionResult.PASS;
		}
		Vec3 start = new Vec3(player.getX(), player.getEyeY() - LaserRule.EYE_DROP, player.getZ());
		for (LaserRule.Offset offset : mode.offsets()) {
			MiningLaserEntity.fire(level, player, mode, start, player.getYRot() + offset.yaw(), player.getXRot() + offset.pitch());
		}
		Ic2Sounds.play(level, player, shotSound(mode));
		return InteractionResult.SUCCESS;
	}

	/** The sound of one shot of {@code mode}, once for all its beams; the mining sound for the modes with none of their own. */
	public static SoundEvent shotSound(LaserRule.Mode mode) {
		return switch (mode) {
			case LOW_FOCUS -> Ic2Sounds.MINING_LASER_LOW_FOCUS;
			case LONG_RANGE -> Ic2Sounds.MINING_LASER_LONG_RANGE;
			case SCATTER -> Ic2Sounds.MINING_LASER_SCATTER;
			case EXPLOSIVE -> Ic2Sounds.MINING_LASER_EXPLOSIVE;
			case MINING, HORIZONTAL, SUPER_HEAT -> Ic2Sounds.MINING_LASER;
		};
	}

	/**
	 * The horizontal mode, from a click on a block: a level beam at the height of the block's
	 * centre, or the "too steep" line when the eyes are too far above or below it. Any other case
	 * goes on to {@link #use}.
	 */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		if (player == null || mode(stack) != LaserRule.Mode.HORIZONTAL) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		if (level.isClientSide()) {
			return InteractionResult.PASS;
		}
		if (Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH)) {
			return InteractionResult.PASS;
		}
		BlockPos pos = context.getClickedPos();
		if (!LaserRule.horizontalAimOk(player.getEyeY(), pos.getY())) {
			player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + ".laser_angle_too_steep"));
			return InteractionResult.SUCCESS;
		}
		if (Ic2Electric.use(stack, LaserRule.Mode.HORIZONTAL.cost(), player)) {
			Vec3 start = new Vec3(player.getX(), pos.getY() + 0.5, player.getZ());
			MiningLaserEntity.fire(level, player, LaserRule.Mode.HORIZONTAL, start, player.getYRot(), 0.0f);
			Ic2Sounds.play(level, player, shotSound(LaserRule.Mode.HORIZONTAL));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return Ic2Electric.barVisible(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Ic2Electric.barWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Ic2Electric.barColor(stack);
	}
}

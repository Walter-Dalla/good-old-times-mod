package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The frequency transmitter ({@code docs/modpack/industrialcraft-2-aparelhos.md} § Transmissor de
 * frequência). It remembers one teleporter in the {@link Ic2Devices#TELEPORTER_TARGET} component;
 * used on a second teleporter, it aims that one at the remembered one and, when the remembered one
 * has no target, that one back. Used in the air, it forgets.
 */
public class FrequencyTransmitterItem extends Item implements Wrenchable.UsedFirst {
	/** Translation key of each message, {@code message.good-old-times.frequency_transmitter.<name>}. */
	public static final String LINKED = key("linked");
	public static final String SELF = key("self");
	public static final String UNCHANGED = key("unchanged");
	public static final String ESTABLISHED = key("established");
	public static final String UNLINKED = key("unlinked");

	public FrequencyTransmitterItem(Item.Properties properties) {
		super(properties);
	}

	private static String key(String name) {
		return "message." + GoodOldTimes.MOD_ID + ".frequency_transmitter." + name;
	}

	/** On a teleporter the transmitter acts before the block's own use. */
	@Override
	public InteractionResult useFirst(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, Direction face) {
		return link(stack, level, pos, player);
	}

	/** Reached while sneaking, when the block's use is skipped. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		return link(context.getItemInHand(), context.getLevel(), context.getClickedPos(), context.getPlayer());
	}

	/**
	 * In the air: forgets the remembered teleporter. The game also calls this after a click on a
	 * block that is not a teleporter and takes no action; 1.2.5 did the same (a right click on a
	 * block that did not use it went on to the item's own use), so such a click forgets too.
	 */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.has(Ic2Devices.TELEPORTER_TARGET)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			stack.remove(Ic2Devices.TELEPORTER_TARGET);
			player.sendSystemMessage(Component.translatable(UNLINKED));
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult link(ItemStack stack, Level level, BlockPos pos, @Nullable Player player) {
		if (!(level.getBlockEntity(pos) instanceof TeleporterBlockEntity teleporter)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel) {
			String message = link(stack, serverLevel, teleporter);
			if (player != null) {
				player.sendSystemMessage(Component.translatable(message));
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Links {@code teleporter} with the remembered one and returns the translation key of the message. */
	private static String link(ItemStack stack, ServerLevel level, TeleporterBlockEntity teleporter) {
		BlockPos here = teleporter.getBlockPos().immutable();
		@Nullable BlockPos remembered = stack.get(Ic2Devices.TELEPORTER_TARGET);
		if (remembered != null && !TeleporterBlockEntity.isTeleporter(level, remembered)) {
			remembered = null;
		}
		String message;
		if (remembered == null) {
			remembered = here;
			message = LINKED;
		} else if (remembered.equals(here)) {
			message = SELF;
		} else if (remembered.equals(teleporter.target())) {
			message = UNCHANGED;
		} else {
			teleporter.setTarget(remembered);
			if (level.getBlockEntity(remembered) instanceof TeleporterBlockEntity other && other.target() == null) {
				other.setTarget(here);
			}
			message = ESTABLISHED;
		}
		stack.set(Ic2Devices.TELEPORTER_TARGET, remembered);
		return message;
	}
}

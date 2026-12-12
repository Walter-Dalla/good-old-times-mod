package com.goodoldtimes.ic2;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The EU meter ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Medidor de EU). Not
 * electric. A right-click on an EU node starts a measurement there, or, on the block of the last
 * reading, writes the average EU per tick conducted through it since that reading. Every click on
 * a node stores a new {@link Reading} in the {@link Ic2Tools#METER_READING} component.
 */
public class EuMeterItem extends Item implements Wrenchable.UsedFirst {
	/** Up to two decimals, the point as separator whatever the server's locale. */
	private static final DecimalFormat POWER = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

	/**
	 * The last reading of the meter.
	 *
	 * @param pos   the block read
	 * @param total the EU the network had conducted through it then
	 * @param time  the level's game time then
	 */
	public record Reading(BlockPos pos, long total, long time) {
		public static final Codec<Reading> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Reading::pos),
				Codec.LONG.fieldOf("total").forGetter(Reading::total),
				Codec.LONG.fieldOf("time").forGetter(Reading::time)).apply(instance, Reading::new));
		public static final StreamCodec<ByteBuf, Reading> STREAM_CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Reading::pos, ByteBufCodecs.VAR_LONG, Reading::total, ByteBufCodecs.VAR_LONG, Reading::time, Reading::new);
	}

	public EuMeterItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		return measure(context.getItemInHand(), context.getLevel(), context.getClickedPos(), context.getPlayer());
	}

	/** On a block with a screen, the meter reads before the screen opens. */
	@Override
	public InteractionResult useFirst(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, Direction face) {
		return measure(stack, level, pos, player);
	}

	private static InteractionResult measure(ItemStack meter, Level level, BlockPos pos, @Nullable Player player) {
		if (Ic2Energy.EU.find(level, pos, null) == null) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel) {
			long total = Ic2Energy.network(serverLevel).totalConducted(Ic2Energy.euPos(pos));
			Component line = click(meter, pos, total, level.getGameTime());
			if (player != null) {
				player.sendSystemMessage(line);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Takes a reading of {@code total} at {@code time} on {@code pos} into {@code meter} and returns
	 * the line to write: a new measurement, or the average since the last reading on the same block.
	 */
	public static Component click(ItemStack meter, BlockPos pos, long total, long time) {
		@Nullable Reading last = meter.get(Ic2Tools.METER_READING);
		meter.set(Ic2Tools.METER_READING, new Reading(pos.immutable(), total, time));
		if (last == null || !last.pos().equals(pos)) {
			return Component.translatable("message." + GoodOldTimes.MOD_ID + ".meter_start");
		}
		long ticks = Math.max(1, time - last.time());
		return Component.translatable("message." + GoodOldTimes.MOD_ID + ".meter_power", power(total - last.total(), ticks), ticks);
	}

	/** EU per tick over {@code ticks}, with up to two decimals. */
	public static String power(long energy, long ticks) {
		synchronized (POWER) {
			return POWER.format((double) energy / ticks);
		}
	}
}

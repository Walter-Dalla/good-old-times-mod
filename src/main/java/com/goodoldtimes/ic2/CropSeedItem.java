package com.goodoldtimes.ic2;

import java.util.function.Consumer;

import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropSpecies;
import com.goodoldtimes.ic2.crop.ScanRule;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

/**
 * A seed bag: a plant's species and stats, picked from a crop stick. Unscanned (scan level 0) it is
 * "Unknown Seeds"; scanned, "&lt;species&gt; Seeds", and from scan level 4 the tooltip shows growth,
 * gain and resistance. Used on an empty single stick it plants a size-1 plant with those stats.
 */
public class CropSeedItem extends Item {
	/** Scan level from which the tooltip shows the three stats. */
	public static final int STATS_SHOWN_FROM = ScanRule.STATS_FROM;

	public static final Codec<CropCard.Seed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("species").forGetter(CropCard.Seed::species),
			Codec.INT.fieldOf("growth").forGetter(CropCard.Seed::growth),
			Codec.INT.fieldOf("gain").forGetter(CropCard.Seed::gain),
			Codec.INT.fieldOf("resistance").forGetter(CropCard.Seed::resistance),
			Codec.INT.fieldOf("scan_level").forGetter(CropCard.Seed::scanLevel))
			.apply(instance, CropCard.Seed::new));

	public static final StreamCodec<ByteBuf, CropCard.Seed> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CropCard.Seed::species,
			ByteBufCodecs.VAR_INT, CropCard.Seed::growth,
			ByteBufCodecs.VAR_INT, CropCard.Seed::gain,
			ByteBufCodecs.VAR_INT, CropCard.Seed::resistance,
			ByteBufCodecs.VAR_INT, CropCard.Seed::scanLevel,
			CropCard.Seed::new);

	public CropSeedItem(Item.Properties properties) {
		super(properties);
	}

	/** A seed bag holding {@code seed}. */
	public static ItemStack of(CropCard.Seed seed) {
		ItemStack stack = new ItemStack(Ic2Crops.CROP_SEED);
		stack.set(Ic2Crops.CROP_SEED_DATA, seed);
		return stack;
	}

	@Override
	public Component getName(ItemStack stack) {
		CropCard.Seed seed = stack.get(Ic2Crops.CROP_SEED_DATA);
		if (seed != null && seed.scanLevel() >= 1 && CropSpecies.exists(seed.species())) {
			return Component.translatable(getDescriptionId() + ".known", CropSpecies.byId(seed.species()).name());
		}
		return super.getName(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip,
			TooltipFlag flag) {
		CropCard.Seed seed = stack.get(Ic2Crops.CROP_SEED_DATA);
		if (seed != null && seed.scanLevel() >= STATS_SHOWN_FROM) {
			tooltip.accept(stat("growth", ChatFormatting.DARK_GREEN, seed.growth()));
			tooltip.accept(stat("gain", ChatFormatting.GOLD, seed.gain()));
			tooltip.accept(stat("resistance", ChatFormatting.DARK_AQUA, seed.resistance()));
		}
	}

	private static Component stat(String name, ChatFormatting colour, int value) {
		return Component.translatable("tooltip.good-old-times.crop_seed." + name).withStyle(colour)
				.append(Component.literal(" " + value).withStyle(ChatFormatting.GRAY));
	}

	/** On an empty single stick: plants the bag's plant at size 1 and uses up the bag. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		CropCard.Seed seed = context.getItemInHand().get(Ic2Crops.CROP_SEED_DATA);
		if (seed == null || !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof CropBlockEntity stick)) {
			return InteractionResult.PASS;
		}
		if (context.getLevel().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!stick.tryPlantIn(seed.species(), 1, seed.growth(), seed.gain(), seed.resistance(), seed.scanLevel())) {
			return InteractionResult.PASS;
		}
		context.getItemInHand().consume(1, context.getPlayer());
		return InteractionResult.SUCCESS;
	}
}

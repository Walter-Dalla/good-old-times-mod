package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.crop.CropState;
import com.goodoldtimes.ic2.crop.ScanRule;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The cropnalyzer: used in the air it opens its screen ({@link CropnalyzerMenu}), where seed bags
 * are scanned with the energy of a battery put in it. It holds no charge of its own. Used on a crop
 * stick with a plant, the stick tells the player what grows there
 * ({@link CropBlockEntity#rightClick}).
 */
public class CropnalyzerItem extends Item {
	public static final String UNKNOWN_CROP = "message.good-old-times.cropnalyzer.unknown_crop";
	public static final String CROP_STATS = "message.good-old-times.cropnalyzer.crop_stats";

	public CropnalyzerItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			ItemStack stack = player.getItemInHand(hand);
			player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> CropnalyzerMenu.server(containerId, inventory, stack),
					Component.translatable(getDescriptionId())));
		}
		return InteractionResult.SUCCESS;
	}

	/** What a crop stick says to a cropnalyzer: "Unknown Crop", the name, or the name with the three stats. */
	public static Component report(CropState crop) {
		if (!ScanRule.namesCrop(crop)) {
			return Component.translatable(UNKNOWN_CROP);
		}
		String name = crop.card().name();
		if (!ScanRule.showsStats(crop)) {
			return Component.literal(name);
		}
		return Component.translatable(CROP_STATS, name, crop.growth, crop.gain, crop.resistance);
	}
}

package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * The scrap box of IndustrialCraft 2: used in the hand, one box is spent (none in creative mode,
 * as in 1.2.5) and one stack drawn from the weighted list {@link #LOOT} is thrown in front of the
 * player, as a dropped item is.
 */
public class ScrapboxItem extends Item {
	/** The weighted list, {@code good-old-times:gameplay/scrap_box}: one roll, rolled with the gift parameters. */
	public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, GoodOldTimes.id("gameplay/scrap_box"));

	public ScrapboxItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack box = player.getItemInHand(hand);
		if (level instanceof ServerLevel serverLevel) {
			LootParams params = new LootParams.Builder(serverLevel)
					.withParameter(LootContextParams.ORIGIN, player.position())
					.withParameter(LootContextParams.THIS_ENTITY, player)
					.create(LootContextParamSets.GIFT);
			LootTable table = serverLevel.getServer().reloadableRegistries().getLootTable(LOOT);
			for (ItemStack drop : table.getRandomItems(params)) {
				player.drop(drop, false, Prediction.SERVER_ONLY);
			}
		}
		box.consume(1, player);
		return InteractionResult.SUCCESS;
	}
}

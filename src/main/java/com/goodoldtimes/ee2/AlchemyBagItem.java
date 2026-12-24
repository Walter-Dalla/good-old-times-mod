package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.StorageAdapter;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An alchemy bag of one colour ({@code docs/modpack/equivalent-exchange-2-armazenamento.md} § Bolsa alquímica): opens
 * the content its player has for that colour ({@link AlchemyBagState}). The item itself holds nothing, but the
 * content works only while a player carries it.
 */
public class AlchemyBagItem extends Item implements Ee2KeyItem {
	/** Height of the eyes over the feet in the original, where the y of a player was the eyes'. */
	private static final double EYES = 1.62;

	private final DyeColor colour;

	public AlchemyBagItem(Properties properties, DyeColor colour) {
		super(properties);
		this.colour = colour;
	}

	public DyeColor colour() {
		return colour;
	}

	/**
	 * One tick of what the content does: repair, condensing, attraction, in this order (the chest's is another). It runs
	 * once per bag, so two bags of one colour do everything twice per tick, as in the original.
	 */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (!(owner instanceof ServerPlayer player)) {
			return;
		}
		AlchemyBagState state = AlchemyBagState.of(level.getServer());
		AlchemyBagState.Bag content = state.bag(player.getUUID(), colour);
		if (content.repair().tick(content.effects().repair())) {
			StorageAdapter.repair(content, content.getContainerSize());
		}
		if (content.effects().condense()) {
			StorageAdapter.condense(content, content.getContainerSize());
		}
		if (content.effects().attract() && !player.isSpectator() && firstToAttract(state, player) == colour) {
			Vec3 corner = new Vec3(Math.floor(player.getX()), Math.floor(player.getY() + EYES), Math.floor(player.getZ()));
			StorageAdapter.attract(level, corner, content, AttractRule.BAG);
		}
	}

	/** Of the bags a player carries that could attract, only those of one colour do: the first in the order of the dyes. */
	private static @Nullable DyeColor firstToAttract(AlchemyBagState state, Player player) {
		for (DyeColor colour : DyeColor.values()) {
			if (carries(player, colour) && state.bag(player.getUUID(), colour).effects().attract()) {
				return colour;
			}
		}
		return null;
	}

	/** Also what a click on a block that does nothing itself comes to. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer opener) {
			open(player.getItemInHand(hand), opener);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		open(stack, player);
	}

	private void open(ItemStack bag, ServerPlayer player) {
		Container content = AlchemyBagState.of(player.level().getServer()).container(player.getUUID(), colour);
		player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new AlchemicalStorageMenu(containerId, inventory, content, this::mayUse),
				bag.getHoverName()));
	}

	/**
	 * Whether the open menu stays: while the player has a bag of the colour, on the cursor too. A dead player keeps it
	 * until the respawn, when the stack on the cursor falls into the world; closed before, the stack would go into the
	 * inventory that was already dropped and be lost.
	 */
	private boolean mayUse(Player player) {
		return player.isDeadOrDying() || isOf(player.containerMenu.getCarried(), colour) || carries(player, colour);
	}

	private static boolean carries(Player player, DyeColor colour) {
		return player.getInventory().contains(stack -> isOf(stack, colour));
	}

	private static boolean isOf(ItemStack stack, DyeColor colour) {
		return stack.getItem() instanceof AlchemyBagItem bag && bag.colour == colour;
	}
}

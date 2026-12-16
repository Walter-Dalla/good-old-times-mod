package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.logic.SneakySide;

import io.netty.buffer.ByteBuf;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The side an extractor module takes its items through; no slots. The menu button of a side is its
 * place in {@link SneakySide}.
 */
public final class ExtractorMenu extends AbstractContainerMenu {
	/**
	 * What the client is told when the menu opens.
	 *
	 * @param pos    the chassis
	 * @param module the slot of the module in it
	 */
	public record Opening(BlockPos pos, int module) {
		public static final StreamCodec<ByteBuf, Opening> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Opening::pos,
				ByteBufCodecs.VAR_INT, Opening::module,
				Opening::new);
	}

	private final Opening opening;
	/** Null on the client. */
	private final @Nullable ExtractorModule extractor;
	private final @Nullable BlockEntity blockEntity;
	private final DataSlot side;

	private ExtractorMenu(int containerId, Inventory inventory, Opening opening, @Nullable ExtractorModule extractor) {
		super(LogisticsChassis.EXTRACTOR_MENU, containerId);
		this.opening = opening;
		this.extractor = extractor;
		blockEntity = inventory.player.level().getBlockEntity(opening.pos());
		side = addDataSlot(LogisticsCrafting.synced(extractor == null ? null : () -> extractor.side().ordinal()));
	}

	/** Client side: built by the menu type; the server sends the side. */
	public static ExtractorMenu client(int containerId, Inventory inventory, Opening opening) {
		return new ExtractorMenu(containerId, inventory, opening, null);
	}

	/** Server side: opens the settings of a module for a player. */
	static void open(ServerPlayer player, Opening opening, ExtractorModule extractor) {
		player.openMenu(new ExtendedMenuProvider<Opening>() {
			@Override
			public Opening getScreenOpeningData(ServerPlayer opener) {
				return opening;
			}

			@Override
			public Component getDisplayName() {
				return Component.translatable("container.good-old-times.logistics.extractor.title");
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
				return new ExtractorMenu(containerId, inventory, opening, extractor);
			}
		});
	}

	/** The slot of the module in its chassis. */
	public int module() {
		return opening.module();
	}

	/** The side chosen; on the client, as last synced. */
	public SneakySide side() {
		return SneakySide.values()[Math.clamp(side.get(), 0, SneakySide.values().length - 1)];
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (extractor == null || !extractor.joined() || button < 0 || button >= SneakySide.values().length) {
			return false;
		}
		extractor.setSide(SneakySide.values()[button]);
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return blockEntity != null && Container.stillValidBlockEntity(blockEntity, player);
	}
}

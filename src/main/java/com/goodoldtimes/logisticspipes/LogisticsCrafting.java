package com.goodoldtimes.logisticspipes;

import java.util.function.BiFunction;
import java.util.function.IntSupplier;

import com.goodoldtimes.GoodOldTimes;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;

/** Registers the crafting and satellite pipes of Logistics Pipes. */
public final class LogisticsCrafting {
	/** The screen of a satellite pipe, {@code good-old-times:logistics_satellite}; it opens with the pipe's position. */
	public static final ExtendedMenuType<SatelliteMenu, BlockPos> SATELLITE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_satellite"), new ExtendedMenuType<>(SatelliteMenu::client, BlockPos.STREAM_CODEC));

	/** The screen of a crafting pipe, {@code good-old-times:logistics_crafting}; it opens with the pipe's position. */
	public static final ExtendedMenuType<CraftingPipeMenu, BlockPos> CRAFTING_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_crafting"), new ExtendedMenuType<>(CraftingPipeMenu::client, BlockPos.STREAM_CODEC));

	private LogisticsCrafting() {
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		PipeLogics.register(LogisticsPipeKind.CRAFTING, CraftingLogic::new);
		PipeLogics.register(LogisticsPipeKind.SATELLITE, SatelliteLogic::new);
	}

	/** Opens for a player a menu whose client side needs only the position of the pipe. */
	static void open(ServerPlayer player, BlockPos pos, Component title, BiFunction<Integer, Inventory, AbstractContainerMenu> menu) {
		player.openMenu(new ExtendedMenuProvider<BlockPos>() {
			@Override
			public BlockPos getScreenOpeningData(ServerPlayer opener) {
				return pos;
			}

			@Override
			public Component getDisplayName() {
				return title;
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
				return menu.apply(containerId, inventory);
			}
		});
	}

	/** A value of a menu that only the server changes: read from {@code value} there; null = the client, which keeps what it was sent. */
	static DataSlot synced(@Nullable IntSupplier value) {
		if (value == null) {
			return DataSlot.standalone();
		}
		return new DataSlot() {
			@Override
			public int get() {
				return value.getAsInt();
			}

			@Override
			public void set(int ignored) {
			}
		};
	}
}

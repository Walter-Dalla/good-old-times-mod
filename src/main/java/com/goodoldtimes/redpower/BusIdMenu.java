package com.goodoldtimes.redpower;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The open screen of the address of a {@link BusDevice}, menu type {@code good-old-times:redpower_bus_id}, with no slot. It
 * knows the device by its position. The address goes to the client as a data slot; a new one comes back in {@link Set}.
 */
public class BusIdMenu extends AbstractContainerMenu {
	/** On the server only. */
	private final @Nullable ServerLevel level;
	private final BlockPos pos;
	private final ContainerData data;
	/** Whether who has the screen open may still use what opened it on the device. */
	private final Predicate<Player> mayUse;

	/** A switch of the screen was turned: the whole new address; id {@code good-old-times:redpower_bus_id_set}, client to server. */
	public record Set(int containerId, int address) implements CustomPacketPayload {
		public static final Type<Set> TYPE = new Type<>(GoodOldTimes.id("redpower_bus_id_set"));
		public static final StreamCodec<ByteBuf, Set> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Set::containerId, ByteBufCodecs.VAR_INT, Set::address, Set::new);

		@Override
		public Type<Set> type() {
			return TYPE;
		}
	}

	private BusIdMenu(int containerId, @Nullable ServerLevel level, BlockPos pos, ContainerData data, Predicate<Player> mayUse) {
		super(RedPowerControl.BUS_ID_MENU, containerId);
		this.level = level;
		this.pos = pos;
		this.data = data;
		this.mayUse = mayUse;
		addDataSlots(data);
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Set.TYPE, Set.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Set.TYPE, BusIdMenu::set);
		UseBlockCallback.EVENT.register(BusIdMenu::onUseBlock);
	}

	/**
	 * The screwdriver, sneaking, on any device but the processor, whose own screen has its address ({@code TileIOExpander.java:92-112},
	 * {@code TileDisplay.java:162-178}, {@code TileDiskDrive.java:103-121}, {@code TileRPWireless.java:120-135}). It wears nothing. An event,
	 * because the game asks no block when who sneaks has something in the hand.
	 */
	private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		BlockPos pos = hit.getBlockPos().immutable();
		if (player.isSpectator() || !player.isSecondaryUseActive() || !(stack.getItem() instanceof ScrewdriverItem)
				|| !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
			return InteractionResult.PASS;
		}
		BusDevice device = BusDevice.LOOKUP.find(level, pos, null);
		if (device == null || device instanceof CpuBlockEntity) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			player.openMenu(new SimpleMenuProvider((containerId, inventory, viewer) -> server(containerId, server, pos,
					user -> user.mayUseItemAt(pos, hit.getDirection(), user.getItemInHand(hand))),
					level.getBlockState(pos).getBlock().getName()));
		}
		return InteractionResult.SUCCESS;
	}

	private static BusIdMenu server(int containerId, ServerLevel level, BlockPos pos, Predicate<Player> mayUse) {
		return new BusIdMenu(containerId, level, pos, new ContainerData() {
			@Override
			public int get(int index) {
				BusDevice device = device(level, pos);
				return device == null ? 0 : device.address();
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return 1;
			}
		}, mayUse);
	}

	public static BusIdMenu client(int containerId, Inventory inventory) {
		return new BusIdMenu(containerId, null, BlockPos.ZERO, new SimpleContainerData(1), player -> true);
	}

	/** Null once the block is no device, or its chunk is gone. */
	private static @Nullable BusDevice device(ServerLevel level, BlockPos pos) {
		return LoadedLevel.isThere(level, pos) ? BusDevice.LOOKUP.find(level, pos, null) : null;
	}

	public int address() {
		return data.get(0);
	}

	/** Client side: shows an address at once, before the server answers. */
	public void showAddress(int address) {
		data.set(0, address);
	}

	/**
	 * Receiver of {@link Set}. Dropped from a spectator, from who has not this menu open now or may no longer use the
	 * screwdriver there, and once the block is out of reach or is no device.
	 */
	public static void set(Set payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (!player.isSpectator() && player.containerMenu instanceof BusIdMenu menu && menu.containerId == payload.containerId()
				&& menu.level != null && menu.stillValid(player) && menu.mayUse.test(player)) {
			BusDevice device = device(menu.level, menu.pos);
			if (device != null) {
				device.address(payload.address());
			}
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		if (level == null) {
			return true;
		}
		BlockEntity entity = device(level, pos) == null ? null : level.getBlockEntity(pos);
		return entity != null && Container.stillValidBlockEntity(entity, player);
	}
}

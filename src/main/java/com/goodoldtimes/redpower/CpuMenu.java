package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.control.CpuScreenGeometry;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * The open screen of a processor, menu type {@code good-old-times:redpower_cpu}, with no slot. Three addresses and whether
 * it runs go to the client as data slots; what the player changes comes back in {@link Set}.
 */
public class CpuMenu extends AbstractContainerMenu {
	/** Places of the data slots; the first three are also the numbers of the controls that change them. */
	public static final int DISK = CpuScreenGeometry.DISK;
	public static final int CONSOLE = CpuScreenGeometry.CONSOLE;
	public static final int ADDRESS = CpuScreenGeometry.ADDRESS;
	private static final int RUNNING = 3;
	private static final int DATA = 4;
	/** The other controls of {@link Set}: three buttons. */
	public static final int START = CpuScreenGeometry.START;
	public static final int HALT = CpuScreenGeometry.HALT;
	public static final int RESET = CpuScreenGeometry.RESET;

	/** On the server only. */
	private final @Nullable CpuBlockEntity processor;
	private final ContainerData data;

	/**
	 * A control of the screen was used: an address, from 0 to 255, or a button, whose value says nothing; id
	 * {@code good-old-times:redpower_cpu_set}, client to server.
	 */
	public record Set(int containerId, int control, int value) implements CustomPacketPayload {
		public static final Type<Set> TYPE = new Type<>(GoodOldTimes.id("redpower_cpu_set"));
		public static final StreamCodec<ByteBuf, Set> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Set::containerId, ByteBufCodecs.VAR_INT, Set::control, ByteBufCodecs.VAR_INT, Set::value, Set::new);

		@Override
		public Type<Set> type() {
			return TYPE;
		}
	}

	private CpuMenu(int containerId, @Nullable CpuBlockEntity processor, ContainerData data) {
		super(RedPowerControl.CPU_MENU, containerId);
		this.processor = processor;
		this.data = data;
		addDataSlots(data);
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Set.TYPE, Set.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Set.TYPE, CpuMenu::set);
	}

	static CpuMenu server(int containerId, CpuBlockEntity processor) {
		return new CpuMenu(containerId, processor, new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DISK -> processor.core().diskAddress;
					case CONSOLE -> processor.core().consoleAddress;
					case ADDRESS -> processor.address();
					default -> processor.core().running() ? 1 : 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA;
			}
		});
	}

	public static CpuMenu client(int containerId, Inventory inventory) {
		return new CpuMenu(containerId, null, new SimpleContainerData(DATA));
	}

	/** {@link #DISK}, {@link #CONSOLE} or {@link #ADDRESS}. */
	public int address(int which) {
		return data.get(which);
	}

	/** Client side: shows an address at once, before the server answers. */
	public void showAddress(int which, int address) {
		data.set(which, address);
	}

	public boolean isRunning() {
		return data.get(RUNNING) != 0;
	}

	/**
	 * Receiver of {@link Set}. Dropped from a spectator, from who has not this menu open now, and once the processor is gone
	 * or out of reach.
	 */
	public static void set(Set payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (!player.isSpectator() && player.containerMenu instanceof CpuMenu menu && menu.containerId == payload.containerId()
				&& menu.processor != null && menu.stillValid(player)) {
			set(menu.processor, payload.control(), payload.value());
		}
	}

	/** {@code ContainerCPU.java:75-98}; an unknown control does nothing. */
	private static void set(CpuBlockEntity processor, int control, int value) {
		switch (control) {
			case DISK -> processor.diskAddress(value);
			case CONSOLE -> processor.consoleAddress(value);
			case ADDRESS -> processor.address(value);
			case START -> processor.start();
			case HALT -> processor.halt();
			case RESET -> processor.coldBoot();
			default -> {
			}
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return processor == null || Container.stillValidBlockEntity(processor, player);
	}
}

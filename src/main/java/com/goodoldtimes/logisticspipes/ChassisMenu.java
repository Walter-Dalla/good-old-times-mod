package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import io.netty.buffer.ByteBuf;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The module slots of a chassis, one module each, one below the other, over the player's inventory.
 * The menu button {@code i} opens the menu of the module in slot {@code i}.
 */
public final class ChassisMenu extends AbstractContainerMenu {
	/** Distance between two module slots. */
	public static final int ROW_PITCH = 20;
	/** A chassis with more slots than this has the taller screen. */
	private static final int SHORT_SLOTS = 4;
	private static final int SLOTS_X = 19;
	private static final int SLOTS_Y = 9;
	private static final int INVENTORY_X = 18;
	private static final int INVENTORY_Y = 97;
	private static final int TALL_INVENTORY_Y = 174;

	/**
	 * What the client is told when the menu opens.
	 *
	 * @param slots how many modules the chassis holds
	 */
	public record Opening(BlockPos pos, int slots) {
		public static final StreamCodec<ByteBuf, Opening> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Opening::pos,
				ByteBufCodecs.VAR_INT, Opening::slots,
				Opening::new);
	}

	private final int moduleSlots;
	/** On the server, the chassis opened; null on the client. */
	private final @Nullable ChassisLogic logic;
	private final @Nullable BlockEntity blockEntity;

	private ChassisMenu(int containerId, Inventory inventory, BlockPos pos, Container modules, @Nullable ChassisLogic logic) {
		super(LogisticsChassis.CHASSIS_MENU, containerId);
		this.moduleSlots = modules.getContainerSize();
		this.logic = logic;
		this.blockEntity = inventory.player.level().getBlockEntity(pos);
		for (int slot = 0; slot < moduleSlots; slot++) {
			addSlot(new ModuleSlot(modules, slot, SLOTS_X, SLOTS_Y + slot * ROW_PITCH));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, tall() ? TALL_INVENTORY_Y : INVENTORY_Y);
	}

	/** Client side: built by the menu type, over slots of its own that the server fills. */
	static ChassisMenu client(int containerId, Inventory inventory, Opening opening) {
		return new ChassisMenu(containerId, inventory, opening.pos(), new SimpleContainer(opening.slots()), null);
	}

	/** Server side: opens the slots of a chassis for a player. */
	static void open(ServerPlayer player, ChassisLogic logic) {
		Opening opening = new Opening(logic.host.pos(), logic.moduleItems().getContainerSize());
		player.openMenu(new ExtendedMenuProvider<Opening>() {
			@Override
			public Opening getScreenOpeningData(ServerPlayer opener) {
				return opening;
			}

			@Override
			public Component getDisplayName() {
				return LogisticsBlocks.block(logic.host.kind()).getName();
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
				return new ChassisMenu(containerId, inventory, opening.pos(), logic.moduleItems(), logic);
			}
		});
	}

	/** How many modules the chassis holds. */
	public int moduleSlots() {
		return moduleSlots;
	}

	/** Whether it is the chassis with the taller screen. */
	public boolean tall() {
		return moduleSlots > SHORT_SLOTS;
	}

	/** The module item in a slot; empty for none. */
	public ItemStack moduleItem(int slot) {
		return slots.get(slot).getItem();
	}

	/** Whether the module in a slot has a menu of its own. */
	public boolean hasScreen(int slot) {
		ModuleKind kind = LogisticsItems.moduleKind(moduleItem(slot).getItem());
		return kind != null && kind.hasScreen();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		return logic != null && player instanceof ServerPlayer serverPlayer && logic.openModule(serverPlayer, button);
	}

	/** One module at a time into the first free slot, and back to the player. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		ItemStack stack = slot.getItem();
		if (slotIndex >= moduleSlots) {
			for (int free = 0; free < moduleSlots && ChassisLogic.isModule(stack); free++) {
				if (!slots.get(free).hasItem()) {
					slots.get(free).setByPlayer(stack.split(1));
					slot.setChanged();
					break;
				}
			}
		} else if (!stack.isEmpty()) {
			ItemStack moving = stack.copy();
			if (moveItemStackTo(moving, moduleSlots, slots.size(), true)) {
				slot.setByPlayer(moving);
			}
		}
		// Empty, for the game not to repeat the move with the rest of the stack.
		return ItemStack.EMPTY;
	}

	/** Until the chassis is gone or the player too far from it. */
	@Override
	public boolean stillValid(Player player) {
		return blockEntity != null && Container.stillValidBlockEntity(blockEntity, player);
	}

	private static final class ModuleSlot extends Slot {
		ModuleSlot(Container modules, int slot, int x, int y) {
			super(modules, slot, x, y, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return ChassisLogic.isModule(stack);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}
}

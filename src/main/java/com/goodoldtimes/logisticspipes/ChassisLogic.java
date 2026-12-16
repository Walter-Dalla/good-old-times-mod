package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.logic.ChassisRule;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A chassis: it points at one neighbour ({@link GenericPipeBlock#TARGET}) and acts on the inventory
 * there through the modules in its slots, in slot order. It offers items to requests through the
 * first module that does. Spec: {@code docs/modpack/logistics-pipes-chassis.md}.
 * <p>
 * Saves {@code modules}, a list of {@code slot} and {@code item}, and for each module its settings in
 * a child {@code slot<i>}.
 */
public final class ChassisLogic extends PipeLogic implements RequestService.Provides {
	private static final String MODULES_TAG = "modules";
	private static final String SLOT_TAG = "slot";
	private static final String ITEM_TAG = "item";
	/** Followed by the number of the slot. */
	private static final String SETTINGS_TAG = "slot";

	private static final Direction[] FACES = Direction.values();

	/** The menu of a module that a player opened from this chassis. */
	private record Opened(ServerPlayer player, AbstractContainerMenu menu, int slot) {
	}

	/** The module in a slot. */
	private record Installed(ModuleKind kind, PipeModule module) {
	}

	private final ModuleSlots slots;
	private final @Nullable Installed[] installed;
	/** The blocks around the pipe when its face was last checked, in the order of {@link #FACES}; nulls before the first time. */
	private final @Nullable BlockState[] neighbours = new BlockState[FACES.length];
	/** Reused by {@link #neighboursChanged}, which runs every tick. */
	private final BlockPos.MutableBlockPos neighbour = new BlockPos.MutableBlockPos();
	/** The module menus open now, one per player at most. */
	private final List<Opened> opened = new ArrayList<>();

	public ChassisLogic(PipeHost host) {
		super(host);
		int count = host.kind().moduleSlots();
		slots = new ModuleSlots(count);
		installed = new Installed[count];
	}

	/** Whether a chassis slot takes the stack. */
	public static boolean isModule(ItemStack stack) {
		return !stack.isEmpty() && LogisticsItems.moduleKind(stack.getItem()) != null;
	}

	/** The module items, one per slot; a change installs and removes the modules at once. */
	public Container moduleItems() {
		return slots;
	}

	/** The module in a slot; null for an empty or unknown slot. */
	public @Nullable PipeModule module(int slot) {
		Installed there = slot < 0 || slot >= installed.length ? null : installed[slot];
		return there == null ? null : there.module();
	}

	/**
	 * Opens the menu of the module in a slot for a player; when the player closes it, the chassis
	 * menu comes back.
	 *
	 * @return false for an empty or unknown slot and for a module without a menu
	 */
	boolean openModule(ServerPlayer player, int slot) {
		PipeModule module = module(slot);
		AbstractContainerMenu before = player.containerMenu;
		if (module == null || !host.joined() || !module.open(player) || player.containerMenu == before) {
			return false;
		}
		opened.removeIf(other -> other.player() == player);
		opened.add(new Opened(player, player.containerMenu, slot));
		return true;
	}

	/**
	 * Forgets each module menu that is open no more, and gives the chassis menu back to a player who
	 * closed one and is still here. One who opened another menu, died, left or went away gets nothing.
	 */
	private void followMenus() {
		for (Opened open : List.copyOf(opened)) {
			ServerPlayer player = open.player();
			boolean here = player.isAlive() && !player.isRemoved() && !player.hasDisconnected() && player.level() == host.level();
			if (here && player.containerMenu == open.menu()) {
				continue;
			}
			opened.remove(open);
			if (here && player.containerMenu == player.inventoryMenu && open.menu().stillValid(player)) {
				ChassisMenu.open(player, this);
			}
		}
	}

	/** Closes the open menus of the module in a slot, which is about to go: they would change a module that is no more. */
	private void closeMenus(int slot) {
		for (Opened open : List.copyOf(opened)) {
			if (open.slot() == slot) {
				opened.remove(open);
				if (open.player().containerMenu == open.menu()) {
					open.player().closeContainer();
				}
			}
		}
	}

	private List<PipeModule> modules() {
		List<PipeModule> modules = new ArrayList<>();
		for (Installed there : installed) {
			if (there != null) {
				modules.add(there.module());
			}
		}
		return modules;
	}

	/** The disabled chassis still keeps its face right; only its modules stop. */
	@Override
	public void tick() {
		followMenus();
		checkFace();
		if (host.enabled()) {
			modules().forEach(PipeModule::tick);
		}
	}

	/** On the first tick, and when a block around the pipe changed, turns to the next face if the one pointed at stopped being usable. */
	private void checkFace() {
		if (neighboursChanged()) {
			Set<MjSide> routed = host.net().routedFaces(host.routerId());
			if (!ChassisRule.valid(pointedSide(), side -> usable(side, routed))) {
				turn();
			}
		}
	}

	/**
	 * Whether a block around the pipe is another than at the last call that could see them all; while
	 * the chunk of one is not loaded, the answer waits. A neighbour above or below the world is air.
	 */
	private boolean neighboursChanged() {
		ServerLevel level = host.level();
		for (Direction face : FACES) {
			if (!level.hasChunkAt(neighbour.setWithOffset(host.pos(), face))) {
				return false;
			}
		}
		boolean changed = false;
		for (int i = 0; i < FACES.length; i++) {
			BlockState state = level.getBlockState(neighbour.setWithOffset(host.pos(), FACES[i]));
			if (state != neighbours[i]) {
				neighbours[i] = state;
				changed = true;
			}
		}
		return changed;
	}

	/** Points to the next usable face; with none, stays as it is. */
	private void turn() {
		Set<MjSide> routed = host.net().routedFaces(host.routerId());
		MjSide current = pointedSide();
		MjSide next = ChassisRule.nextOrientation(current, side -> usable(side, routed));
		if (next != null && next != current) {
			ServerLevel level = host.level();
			BlockState state = level.getBlockState(host.pos());
			level.setBlock(host.pos(), state.setValue(GenericPipeBlock.TARGET, GenericPipeBlock.Target.of(LogisticsLevel.direction(next))),
					Block.UPDATE_CLIENTS);
		}
	}

	/**
	 * Whether the arm of a face is connected and leads to no logistics pipe. One right beside the
	 * chassis counts even before the search that finds it.
	 */
	private boolean usable(MjSide side, Set<MjSide> routed) {
		Direction face = LogisticsLevel.direction(side);
		return !routed.contains(side) && GenericPipeBlock.drawn(host.level(), host.pos(), PipeKind.LOGISTICS_PIPE, face)
				&& !(host.level().getBlockState(host.pos().relative(face)).getBlock() instanceof LogisticsPipeBlock);
	}

	private @Nullable MjSide pointedSide() {
		Direction face = host.target();
		return face == null ? null : LogisticsLevel.side(face);
	}

	@Override
	public @Nullable SinkReply sinks(ItemKey item, int count) {
		Direction face = host.target();
		Storage<ItemVariant> pointed = face == null ? null : Inventories.at(host.level(), host.pos(), face, null);
		return pointed == null ? null : ChassisRule.sink(modules(), item, Inventories.room(pointed, item));
	}

	/**
	 * Asks the modules again. Of a stack larger than the room, the part that fits enters this pipe
	 * again by the pointed face, for the network to choose its destination, and the rest is refused.
	 */
	@Override
	public boolean stillWants(ItemStack stack) {
		ItemKey item = ItemKey.of(stack);
		SinkReply reply = item == null || !host.enabled() ? null : sinks(item, stack.getCount());
		if (reply == null) {
			return false;
		}
		ChassisRule.Split split = ChassisRule.split(stack.getCount(), reply.maxItems());
		if (split.routedAgain() == 0) {
			return true;
		}
		Direction face = host.target();
		host.sendUnassigned(stack.split(split.stays()), face == null ? Direction.UP : face, TransportMode.UNKNOWN);
		return false;
	}

	private RequestService.@Nullable Provides provider() {
		for (PipeModule module : modules()) {
			if (module instanceof RequestService.Provides provides) {
				return provides;
			}
		}
		return null;
	}

	@Override
	public Map<ItemKey, Integer> available() {
		RequestService.Provides provider = provider();
		return provider == null ? Map.of() : provider.available();
	}

	@Override
	public void order(ItemKey item, int count, UUID destination) {
		RequestService.Provides provider = provider();
		if (provider != null) {
			provider.order(item, count, destination);
		}
	}

	/** Sneaking, turns the chassis to the next usable face; otherwise opens its module slots. */
	@Override
	public InteractionResult wrenched(Player player) {
		if (player.isSecondaryUseActive()) {
			turn();
		} else if (player instanceof ServerPlayer serverPlayer) {
			ChassisMenu.open(serverPlayer, this);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void save(ValueOutput output) {
		ValueOutput.ValueOutputList list = output.childrenList(MODULES_TAG);
		for (int slot = 0; slot < installed.length; slot++) {
			PipeModule module = module(slot);
			if (module != null) {
				ValueOutput entry = list.addChild();
				entry.putInt(SLOT_TAG, slot);
				entry.store(ITEM_TAG, ItemStack.CODEC, slots.getItem(slot));
				module.save(output.child(SETTINGS_TAG + slot));
			}
		}
	}

	/** An entry of an unknown slot, or of an item that is no module, is left out. */
	@Override
	public void load(ValueInput input) {
		for (int slot = 0; slot < installed.length; slot++) {
			closeMenus(slot);
			slots.getItems().set(slot, ItemStack.EMPTY);
			installed[slot] = null;
		}
		for (ValueInput entry : input.childrenListOrEmpty(MODULES_TAG)) {
			int slot = entry.getIntOr(SLOT_TAG, -1);
			ItemStack stack = entry.read(ITEM_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY);
			if (slot >= 0 && slot < installed.length && isModule(stack)) {
				slots.getItems().set(slot, stack.copyWithCount(1));
				install(slot);
				PipeModule module = module(slot);
				if (module != null) {
					module.load(input.childOrEmpty(SETTINGS_TAG + slot));
				}
			}
		}
	}

	/** The module items, without their settings; the slots are left empty. */
	@Override
	public List<ItemStack> drops() {
		return slots.removeAllItems();
	}

	/** Makes the module of a slot the one its item says; the same kind as before keeps its settings. */
	private void install(int slot) {
		ItemStack stack = slots.getItem(slot);
		ModuleKind kind = stack.isEmpty() ? null : LogisticsItems.moduleKind(stack.getItem());
		Installed before = installed[slot];
		if (kind != (before == null ? null : before.kind())) {
			closeMenus(slot);
			installed[slot] = kind == null ? null : new Installed(kind, Modules.create(kind, new PipeModule.Context(host, slot)));
		}
	}

	private final class ModuleSlots extends SimpleContainer {
		ModuleSlots(int size) {
			super(size);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return isModule(stack);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			for (int slot = 0; slot < installed.length; slot++) {
				install(slot);
			}
			host.changed();
		}
	}
}

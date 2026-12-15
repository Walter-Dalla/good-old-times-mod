package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.DiamondFilter;
import com.goodoldtimes.buildcraft.transport.ItemPipeRule;
import com.goodoldtimes.buildcraft.transport.ObsidianSuction;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;
import com.goodoldtimes.buildcraft.transport.PipeTarget;
import com.goodoldtimes.buildcraft.transport.PipeTransport;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.buildcraft.transport.WoodExtraction;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The block entity of the pipes that carry items, {@code good-old-times:item_pipe}: it holds the
 * items in flight and steps {@link ItemPipeRule} on each server tick. Items come in through
 * {@link #itemStorage} on a face with a working connection, or from the neighbouring pipe; at the
 * edge an item goes into the next pipe, into the block's item storage on the facing face (what
 * does not fit drops), or drops.
 * <p>
 * Saves {@code items}, a list with, for each item, {@code stack}, {@code entry} (the face it
 * entered by), {@code exit} (once chosen), {@code progress}, {@code speed} and, for an item with a
 * {@link TravelingItem#tag}, {@code routing} (what the {@link TagCodec} writes). The update tag
 * carries the same list without {@code routing}; it is sent when an item enters, picks its exit or
 * leaves, and between two the client moves the items on by their speed.
 * <p>
 * A pipe that routes its items extends this one: {@link #routing} decides at the centre,
 * {@link #held} receives what it holds, {@link #arrived} hears an item reaching an inventory.
 */
public class ItemPipeBlockEntity extends GenericPipeBlockEntity {
	private static final String ITEMS_TAG = "items";
	private static final String STACK_TAG = "stack";
	private static final String ENTRY_TAG = "entry";
	private static final String EXIT_TAG = "exit";
	private static final String PROGRESS_TAG = "progress";
	private static final String SPEED_TAG = "speed";
	private static final String ROUTING_TAG = "routing";
	static final String FILTERS_TAG = "filters";
	static final String SLOT_TAG = "slot";
	private static final String ITEM_TAG = "item";
	/** Radius of the explosion of an overflowing pipe. */
	private static final float OVERFLOW_POWER = 1.0F;
	/** Ticks before a player can pick up an item the pipe dropped. */
	private static final int DROP_PICKUP_DELAY = 20;

	/** How the rule compares and joins item stacks. */
	private static final ItemPipeRule.Stacks<ItemStack> STACKS = new ItemPipeRule.Stacks<>() {
		@Override
		public boolean same(ItemStack a, ItemStack b) {
			return ItemStack.isSameItemSameComponents(a, b);
		}

		@Override
		public int count(ItemStack stack) {
			return stack.getCount();
		}

		@Override
		public int maxCount(ItemStack stack) {
			return stack.getMaxStackSize();
		}

		@Override
		public ItemStack withCount(ItemStack stack, int count) {
			return stack.copyWithCount(count);
		}
	};

	/** Saves and loads the private data of the items in flight, for the mod that puts it there. */
	public interface TagCodec {
		/** Writes {@code tag}, never null, to {@code out}. */
		void save(ValueOutput out, Object tag);

		/** The tag {@code in} holds; null when it holds none that can be read. */
		@Nullable Object load(ValueInput in);
	}

	private static volatile @Nullable TagCodec tagCodec;

	/** Asks {@link #routing()} at each item: the rule is built before a subclass has its fields. */
	private final ItemPipeRule.Routing<ItemStack> currentRouting = new ItemPipeRule.Routing<>() {
		@Override
		public ItemPipeRule.@Nullable Decision route(TravelingItem<ItemStack> item, List<MjSide> open) {
			ItemPipeRule.Routing<ItemStack> routing = routing();
			return routing == null ? null : routing.route(item, open);
		}

		@Override
		public float enteringSpeed(TravelingItem<ItemStack> item, float speed, boolean powered) {
			ItemPipeRule.Routing<ItemStack> routing = routing();
			return routing == null ? MATERIAL_SPEED : routing.enteringSpeed(item, speed, powered);
		}
	};
	private ItemPipeRule<ItemStack> rule;
	/** The diamond pipe's ghost filter; empty and unused for the other kinds. */
	private final DiamondFilter<ItemStack> filter = new DiamondFilter<>();
	/** The obsidian pipe's memory of the item entities it dropped (by entity id; not saved). */
	private final ObsidianSuction.Memory<Integer> droppedByMe = new ObsidianSuction.Memory<>();
	/** Client side: the items as last synced, moved on each tick. */
	private List<TravelingItem<ItemStack>> shown = List.of();
	/** Something entered, picked an exit or left: the clients need the list. */
	private boolean dirty;
	/** More than the rule's maximum entered: the pipe blows up on its next tick. */
	private boolean overflowed;
	/** The first server tick ran (placed or loaded alike; not saved). */
	private boolean started;
	/** Loaded from a save, not placed: the iron pipe keeps its face. */
	private boolean loaded;
	/** Iron: the redstone signal last seen (read from the world on the first tick, not saved). */
	private boolean lastPower;
	/** Used in place of the registered codec by a test; not saved. */
	private @Nullable TagCodec tagCodecForTest;

	public ItemPipeBlockEntity(BlockPos pos, BlockState state) {
		this(BuildCraftTransport.ITEM_PIPE, pos, state);
	}

	/** For a pipe of another block entity type. */
	protected ItemPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.rule = newRule();
	}

	private ItemPipeRule<ItemStack> newRule() {
		return new ItemPipeRule<>(kind().material(), STACKS, currentRouting);
	}

	/**
	 * Registers what saves the private data of the items in flight, in every item pipe. There is
	 * one for the whole game: a second call throws.
	 */
	public static synchronized void setTagCodec(TagCodec codec) {
		if (tagCodec != null) {
			throw new IllegalStateException("the item tag codec is already registered");
		}
		tagCodec = Objects.requireNonNull(codec);
	}

	/** Test only: this pipe saves and loads its items' tags with {@code codec}, whatever is registered. */
	public void setTagCodecForTest(TagCodec codec) {
		tagCodecForTest = codec;
	}

	private @Nullable TagCodec codec() {
		return tagCodecForTest != null ? tagCodecForTest : tagCodec;
	}

	/**
	 * What decides the exit and the speed of this pipe's items; null for a pipe that leaves them to
	 * its material and to chance. Asked again for each item.
	 */
	protected ItemPipeRule.@Nullable Routing<ItemStack> routing() {
		return null;
	}

	/** An item the {@link #routing} holds, already out of the pipe's items. By default it drops at the centre. */
	protected void held(TravelingItem<ItemStack> item) {
		dropAtCentre(item);
	}

	/**
	 * An item about to go into the inventory on {@code face} (never another pipe).
	 *
	 * @return true when the pipe took the item: nothing is inserted nor dropped
	 */
	protected boolean arrived(TravelingItem<ItemStack> item, Direction face) {
		return false;
	}

	/**
	 * The items in flight, read only: the server's; on the client, or out of any level, the last
	 * loaded ones moved on by {@link #clientTick()}.
	 */
	public List<TravelingItem<ItemStack>> items() {
		if (level == null || level.isClientSide()) {
			return Collections.unmodifiableList(shown);
		}
		return rule.items();
	}

	/**
	 * What the item lookup finds on {@code side}: on a face with a working connection, a storage
	 * that only takes, one stack per insert, and puts it in the pipe at that face; else null.
	 */
	public @Nullable Storage<ItemVariant> itemStorage(Direction side) {
		if (level == null || !GenericPipeBlock.connects(level, worldPosition, kind(), side)) {
			return null;
		}
		return new Entry(side);
	}

	/** An item handed over by the neighbouring pipe on {@code face}, with the progress it carries. */
	void receive(TravelingItem<ItemStack> item, Direction face) {
		enter(item, face);
	}

	/** Puts an item in the pipe by {@code face}; the overflow waits for the next tick. */
	protected void enter(TravelingItem<ItemStack> item, Direction face) {
		if (rule.enter(item, side(face), powered())) {
			overflowed = true;
		}
		dirty = true;
		setChanged();
	}

	/** Whether the pipe has a redstone signal (only gold cares, in the rule). */
	private boolean powered() {
		return level != null && level.hasNeighborSignal(worldPosition);
	}

	@Override
	public void serverTick() {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (!started) {
			started = true;
			firstTick();
		}
		if (overflowed) {
			overflow(serverLevel);
			return;
		}
		MjBuffer store = buffer();
		float storedBefore = store == null ? 0 : store.stored();
		work(serverLevel);
		if (isRemoved()) {
			return;
		}
		if (store != null && store.stored() != storedBefore) {
			setChanged();
		}
		if (!rule.items().isEmpty()) {
			int before = exitsChosen();
			List<TravelingItem<ItemStack>> headingToCentre = new ArrayList<>();
			for (TravelingItem<ItemStack> item : rule.items()) {
				if (item.toCentre()) {
					headingToCentre.add(item);
				}
			}
			List<ItemPipeRule.Event<ItemStack>> events = rule.tick(new WorldExits(), bound -> serverLevel.getRandom().nextInt(bound));
			boolean stripes = kind().material() == PipeMaterial.STRIPES;
			// The stripes pipe turns into the first pipe item that passes its centre, after the other items are handled.
			TravelingItem<ItemStack> convertTo = null;
			MjSide convertTowards = null;
			for (ItemPipeRule.Event<ItemStack> event : events) {
				switch (event) {
					case ItemPipeRule.Event.Out<ItemStack> out -> handOut(serverLevel, out.item(), direction(out.face()));
					case ItemPipeRule.Event.Held<ItemStack> held -> held(held.item());
					case ItemPipeRule.Event.Dropped<ItemStack> dropped -> {
						TravelingItem<ItemStack> item = dropped.item();
						if (stripes && convertTo == null && convertible(item.stack())) {
							convertTo = item;
							convertTowards = item.entry().opposite();
						} else if (stripes) {
							useAtEnd(serverLevel, item, item.entry().opposite());
						} else {
							dropAtCentre(item);
						}
					}
				}
			}
			if (stripes && convertTo == null) {
				for (TravelingItem<ItemStack> item : headingToCentre) {
					if (!item.toCentre() && rule.items().contains(item) && convertible(item.stack())) {
						convertTo = item;
						break;
					}
				}
			}
			if (convertTo != null) {
				convert(serverLevel, convertTo, convertTowards);
				return;
			}
			if (!events.isEmpty() || exitsChosen() != before) {
				dirty = true;
			}
			setChanged();
		}
		if (dirty) {
			dirty = false;
			sync();
		}
	}

	/**
	 * The pipe's first server tick, placed or loaded: the wooden pipe checks its source (keeping
	 * one still valid); the iron pipe, just placed, picks its exit, and reads the signal so that
	 * loading never turns it.
	 */
	private void firstTick() {
		if (kind().material() == PipeMaterial.WOOD) {
			setTarget(PipeTarget.woodKeep(target(), this::woodSource));
		} else if (kind().material() == PipeMaterial.IRON) {
			if (!loaded) {
				setTarget(PipeTarget.ironPlaced(this::ironExit));
			}
			lastPower = powered();
		}
	}

	/** Whether the iron pipe may send to {@code side}: a working connection that is not a wooden pipe. */
	private boolean ironExit(MjSide side) {
		if (level == null) {
			return false;
		}
		Direction face = direction(side);
		if (level.getBlockState(worldPosition.relative(face)).getBlock() instanceof GenericPipeBlock pipe
				&& pipe.kind().material() == PipeMaterial.WOOD) {
			return false;
		}
		return GenericPipeBlock.connects(level, worldPosition, kind(), face);
	}

	/** The work of the kinds with an MJ store, run by the store's tick. */
	private void work(ServerLevel serverLevel) {
		MjBuffer store = buffer();
		if (store == null) {
			return;
		}
		switch (kind().material()) {
			case WOOD -> woodTick(serverLevel, store);
			case OBSIDIAN -> store.tick(serverLevel.getGameTime(), () -> obsidianWork(serverLevel, store));
			case STRIPES -> store.tick(serverLevel.getGameTime(), () -> stripesWork(serverLevel, store));
			default -> store.tick(serverLevel.getGameTime());
		}
	}

	/**
	 * The face a pipe that counts its connections (obsidian, stripes) works through: the one
	 * opposite its only drawn connection, so an engine on it never counts; null with none or more.
	 */
	private @Nullable Direction openFace() {
		if (level == null) {
			return null;
		}
		MjSide open = ObsidianSuction.openFace(side -> GenericPipeBlock.drawn(level, worldPosition, kind(), direction(side)));
		return open == null ? null : direction(open);
	}

	/** One work of the obsidian pipe: the first catch in the boxes at distance 1 to 4, else 1 MJ used for nothing. */
	private void obsidianWork(ServerLevel serverLevel, MjBuffer store) {
		Direction open = openFace();
		if (open != null) {
			for (int distance = 1; distance <= ObsidianSuction.MAX_DISTANCE; distance++) {
				if (trySuck(serverLevel, store, open, distance)) {
					return;
				}
			}
		}
		ObsidianSuction.idle(store);
	}

	/** Tries the box at {@code distance}: the first entity it can take, or at distance 1 a storage minecart's first item. */
	private boolean trySuck(ServerLevel serverLevel, MjBuffer store, Direction open, int distance) {
		ObsidianSuction.Box box = ObsidianSuction.box(side(open), distance);
		AABB area = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).move(worldPosition);
		for (Entity entity : serverLevel.getEntitiesOfClass(Entity.class, area)) {
			if (canSuck(store, entity, distance)) {
				suck(store, entity, distance, open);
				return true;
			}
			if (distance == 1 && entity instanceof MinecartChest cart && cart.isAlive()) {
				int slot = firstFilledSlot(cart);
				// The MJ is paid before the item leaves the cart, so a failed payment loses nothing.
				if (slot >= 0 && store.use(1, 1, true) == 1.0F) {
					ItemStack one = cart.removeItem(slot, 1);
					ItemEntity fromCart = new ItemEntity(serverLevel, cart.getX(), cart.getY() + 0.3, cart.getZ(), one);
					fromCart.setPickUpDelay(10);
					serverLevel.addFreshEntity(fromCart);
					suck(store, fromCart, 1, open);
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * One work of the stripes pipe: it uses its 1 MJ and breaks the block in front of its open
	 * face, leaving air, liquids and unbreakable blocks alone; the drops enter by the open face.
	 */
	private void stripesWork(ServerLevel serverLevel, MjBuffer store) {
		if (store.use(1, 1, true) != 1.0F) {
			return;
		}
		Direction open = openFace();
		if (open == null) {
			return;
		}
		BlockPos front = worldPosition.relative(open);
		BlockState state = serverLevel.getBlockState(front);
		if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(serverLevel, front) < 0) {
			return;
		}
		List<ItemStack> drops = Block.getDrops(state, serverLevel, front, serverLevel.getBlockEntity(front), null, ItemStack.EMPTY);
		serverLevel.setBlock(front, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		for (ItemStack drop : drops) {
			if (!drop.isEmpty()) {
				enter(new TravelingItem<>(drop, ItemPipeRule.NORMAL_SPEED, TravelingItem.toCentre(side(open))), open);
			}
		}
	}

	/** Whether the stripes pipe turns into the pipe of {@code stack}: one of the other item-transport pipes. */
	private static boolean convertible(ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof GenericPipeBlock pipe
				&& pipe.kind().transport() == PipeTransport.ITEMS && pipe.kind() != PipeKind.STRIPES_TRANSPORT_PIPE;
	}

	/** An item that falls from the stripes pipe's centre is used on the world ahead of it; what is left drops. */
	private void useAtEnd(ServerLevel serverLevel, TravelingItem<ItemStack> item, MjSide towards) {
		ItemStack rest = useOnWorld(serverLevel, item.stack(), towards);
		if (!rest.isEmpty()) {
			dropAt(rest, Vec3.atLowerCornerOf(worldPosition).add(0.5, TravelingItem.FLOOR, 0.5), towards, item.speed());
		}
	}

	/**
	 * Uses {@code stack} as a player would on the block ahead of the pipe towards {@code towards}:
	 * on the top face of the block under that space when it is empty, else on its own top face. A
	 * block always lands in the empty space: when the block under it is replaceable too (air, grass)
	 * the click aims at the space itself, which is where 1.2.5 put it.
	 *
	 * @return what is left of the stack
	 */
	private ItemStack useOnWorld(ServerLevel serverLevel, ItemStack stack, MjSide towards) {
		BlockPos front = worldPosition.relative(direction(towards));
		BlockPos aimed = front;
		if (serverLevel.getBlockState(front).isAir() && !serverLevel.getBlockState(front.below()).canBeReplaced()) {
			aimed = front.below();
		}
		FakePlayer player = FakePlayer.get(serverLevel);
		player.setPos(Vec3.atCenterOf(worldPosition));
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(aimed).add(0, 0.5, 0), Direction.UP, aimed, false);
		// The fake player is shared: its hand is emptied whatever the use does.
		try {
			player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
			return player.getMainHandItem().copy();
		} finally {
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		}
	}

	/**
	 * The stripes pipe becomes the pipe of {@code pipeItem}, with every item it carried; one pipe
	 * item is spent. When the pipe item fell at the open end ({@code towards} not null) the rest of
	 * it goes on that way, and a new stripes pipe is placed ahead, as at the end.
	 */
	private void convert(ServerLevel serverLevel, TravelingItem<ItemStack> pipeItem, @Nullable MjSide towards) {
		PipeKind next = ((GenericPipeBlock) ((BlockItem) pipeItem.stack().getItem()).getBlock()).kind();
		List<TravelingItem<ItemStack>> kept = new ArrayList<>();
		for (TravelingItem<ItemStack> item : rule.items()) {
			if (item != pipeItem) {
				kept.add(item);
			}
		}
		ItemStack rest = pipeItem.stack().copyWithCount(pipeItem.stack().getCount() - 1);
		if (!rest.isEmpty()) {
			MjSide exit = towards != null ? towards : pipeItem.exit();
			TravelingItem<ItemStack> going = new TravelingItem<>(rest, pipeItem.entry(), exit, TravelingItem.toCentre(pipeItem.entry()),
					pipeItem.speed());
			going.setTag(pipeItem.tag());
			kept.add(going);
		}
		// The items move to the new pipe: nothing is left here to drop when this block goes.
		rule = newRule();
		serverLevel.setBlock(worldPosition, BuildCraftTransport.block(next).defaultBlockState(), Block.UPDATE_ALL);
		if (serverLevel.getBlockEntity(worldPosition) instanceof ItemPipeBlockEntity pipe) {
			pipe.adopt(kept);
		}
		if (towards != null) {
			useOnWorld(serverLevel, new ItemStack(BuildCraftTransport.item(PipeKind.STRIPES_TRANSPORT_PIPE)), towards);
		}
	}

	/** Takes over the items of the stripes pipe this pipe replaced, as they were. */
	private void adopt(List<TravelingItem<ItemStack>> items) {
		for (TravelingItem<ItemStack> item : items) {
			rule.load(item);
		}
		dirty = true;
		setChanged();
	}

	/** The first slot of the cart that holds anything, or -1. */
	private static int firstFilledSlot(MinecartChest cart) {
		for (int slot = 0; slot < cart.getContainerSize(); slot++) {
			if (!cart.getItem(slot).isEmpty()) {
				return slot;
			}
		}
		return -1;
	}

	/** Whether the obsidian pipe can take {@code entity} at {@code distance}: an item it did not drop itself, or an arrow. */
	private boolean canSuck(MjBuffer store, Entity entity, int distance) {
		if (!entity.isAlive()) {
			return false;
		}
		if (entity instanceof ItemEntity item) {
			return !item.getItem().isEmpty() && !droppedByMe.remembers(item.getId()) && ObsidianSuction.canSuck(store, distance);
		}
		return entity instanceof Arrow && ObsidianSuction.canSuck(store, distance);
	}

	/** Takes {@code entity} (all of it, or the part the store pays) into the pipe's centre, entering by the open face. */
	private void suck(MjBuffer store, Entity entity, int distance, Direction open) {
		ItemStack stack;
		float speed = ItemPipeRule.NORMAL_SPEED;
		if (entity instanceof ItemEntity item) {
			int count = item.getItem().getCount();
			int taken = ObsidianSuction.suck(store, count, distance);
			if (taken >= count) {
				stack = item.getItem().copy();
				item.discard();
			} else {
				stack = item.getItem().split(taken);
				item.setItem(item.getItem());
			}
			Vec3 motion = item.getDeltaMovement();
			speed = ObsidianSuction.entrySpeed(motion.x, motion.y, motion.z);
		} else if (ObsidianSuction.suckArrow(store, distance)) {
			stack = new ItemStack(Items.ARROW);
			entity.discard();
		} else {
			return;
		}
		if (!stack.isEmpty()) {
			enter(new TravelingItem<>(stack, speed, TravelingItem.toCentre(side(open))), open);
		}
	}

	/** The obsidian pipe takes an item entity touching it, for free, when it has its one connection. */
	@Override
	public void entityInside(Entity entity) {
		MjBuffer store = buffer();
		if (kind().material() != PipeMaterial.OBSIDIAN || store == null) {
			return;
		}
		Direction open = openFace();
		if (open != null && canSuck(store, entity, 0)) {
			suck(store, entity, 0, open);
		}
	}

	/**
	 * The wooden pipe's tick: the store pays the pull from the block at its source, in slot order;
	 * a {@link WoodSpecialSource} there gives its own pull instead, for no MJ.
	 */
	private void woodTick(ServerLevel serverLevel, MjBuffer store) {
		Direction source = target().side() == null ? null : direction(target().side());
		if (source != null && serverLevel.getBlockEntity(worldPosition.relative(source)) instanceof WoodSpecialSource special) {
			ItemStack taken = specialPull(store, serverLevel.getGameTime(), special, source.getOpposite());
			if (!taken.isEmpty()) {
				enter(new TravelingItem<>(taken, ItemPipeRule.NORMAL_SPEED, 0), source);
			}
			return;
		}
		Storage<ItemVariant> storage = source == null ? null
				: ItemStorage.SIDED.find(serverLevel, worldPosition.relative(source), source.getOpposite());
		ItemStack taken = WoodExtraction.tick(store, serverLevel.getGameTime(), storage == null ? null : new StorageSource(storage));
		if (taken != null && !taken.isEmpty()) {
			enter(new TravelingItem<>(taken, ItemPipeRule.NORMAL_SPEED, 0), source);
		}
	}

	/**
	 * One tick of the wooden pipe's store with a {@link WoodSpecialSource} at its source: when the
	 * store holds its activation minimum, the source gives its pull; no MJ is used for it.
	 *
	 * @param pipeSide the face of the source the pipe touches
	 * @return what the source gave, or empty
	 */
	public static ItemStack specialPull(MjBuffer store, long worldTime, WoodSpecialSource source, Direction pipeSide) {
		ItemStack[] taken = {ItemStack.EMPTY};
		store.tick(worldTime, () -> taken[0] = source.extractForPipe(pipeSide));
		return taken[0];
	}

	/** Whether the wooden pipe may pull from {@code side}: a drawn connection to a block that is no pipe and has items there. */
	private boolean woodSource(MjSide side) {
		if (level == null) {
			return false;
		}
		Direction face = direction(side);
		BlockPos neighbour = worldPosition.relative(face);
		if (level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock) {
			return false;
		}
		return ItemStorage.SIDED.find(level, neighbour, face.getOpposite()) != null
				&& GenericPipeBlock.drawn(level, worldPosition, kind(), face);
	}

	/** The face in the block state's {@link GenericPipeBlock#TARGET}; none for the kinds without it. */
	private PipeTarget target() {
		BlockState state = getBlockState();
		if (!state.hasProperty(GenericPipeBlock.TARGET)) {
			return PipeTarget.NONE;
		}
		Direction direction = state.getValue(GenericPipeBlock.TARGET).direction();
		return direction == null ? PipeTarget.NONE : PipeTarget.of(side(direction));
	}

	/** Writes {@code target} to the block state when it changed. */
	private void setTarget(PipeTarget target) {
		if (level == null || target == target()) {
			return;
		}
		BlockState state = getBlockState();
		if (!state.hasProperty(GenericPipeBlock.TARGET)) {
			return;
		}
		GenericPipeBlock.Target value = target.side() == null ? GenericPipeBlock.Target.NONE : GenericPipeBlock.Target.of(direction(target.side()));
		level.setBlock(worldPosition, state.setValue(GenericPipeBlock.TARGET, value), Block.UPDATE_CLIENTS);
	}

	@Override
	public void neighbourChanged() {
		if (level == null || level.isClientSide()) {
			return;
		}
		if (kind().material() == PipeMaterial.WOOD) {
			setTarget(PipeTarget.woodKeep(target(), this::woodSource));
		} else if (kind().material() == PipeMaterial.IRON && started) {
			// Every change of the signal, on and off alike, turns the iron pipe.
			boolean power = powered();
			if (power != lastPower) {
				lastPower = power;
				setTarget(PipeTarget.ironNext(target(), this::ironExit));
			}
		}
	}

	/** The wrench turns the wooden pipe to its next source and the iron pipe to its next exit. */
	@Override
	public boolean wrenched() {
		if (kind().material() == PipeMaterial.WOOD) {
			setTarget(PipeTarget.woodNext(target(), this::woodSource));
			return true;
		}
		if (kind().material() == PipeMaterial.IRON) {
			setTarget(PipeTarget.ironNext(target(), this::ironExit));
			return true;
		}
		return false;
	}

	/**
	 * A click on the diamond pipe opens its filter, unless the player holds a pipe (to place it
	 * against this one); the other kinds let the click go on.
	 */
	@Override
	public InteractionResult opened(Player player) {
		if (kind().material() != PipeMaterial.DIAMOND
				|| player.getMainHandItem().getItem() instanceof BlockItem item && item.getBlock() instanceof GenericPipeBlock) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> filterMenu(containerId, inventory),
					Component.translatable("container." + GoodOldTimes.MOD_ID + "." + kind().id())));
		}
		return InteractionResult.SUCCESS;
	}

	/** The server menu over this pipe's filter (what a click opens). */
	public DiamondPipeMenu filterMenu(int containerId, Inventory inventory) {
		return DiamondPipeMenu.server(containerId, inventory, new FilterSlots());
	}

	/** The diamond pipe's filter, slot by slot (index 0 to 53, row after row); the other kinds have it empty. */
	public ItemStack filterSlot(int index) {
		ItemStack ghost = filter.get(index);
		return ghost == null ? ItemStack.EMPTY : ghost;
	}

	/** The store of the kinds that take MJ from an engine. */
	@Override
	public @Nullable MjReceiver mjReceiver() {
		return buffer();
	}

	/** How many items already picked their exit, to see that one picked it this tick. */
	private int exitsChosen() {
		int chosen = 0;
		for (TravelingItem<ItemStack> item : rule.items()) {
			if (!item.toCentre()) {
				chosen++;
			}
		}
		return chosen;
	}

	/** Too many items: they are lost and the pipe blows up. */
	private void overflow(ServerLevel serverLevel) {
		overflowed = false;
		rule.clear();
		setChanged();
		// A pipe the blast leaves standing shows itself empty.
		sync();
		serverLevel.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, OVERFLOW_POWER,
				Level.ExplosionInteraction.BLOCK);
	}

	/** An item past the edge of {@code face}: into the next pipe, into the block's storage, or dropped. */
	private void handOut(ServerLevel serverLevel, TravelingItem<ItemStack> item, Direction face) {
		BlockPos neighbour = worldPosition.relative(face);
		if (serverLevel.getBlockEntity(neighbour) instanceof ItemPipeBlockEntity pipe && !pipe.isRemoved()) {
			pipe.receive(item, face.getOpposite());
			return;
		}
		ItemStack stack = item.stack();
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(serverLevel, neighbour, face.getOpposite());
		if (storage != null) {
			if (arrived(item, face)) {
				return;
			}
			long inserted;
			try (Transaction transaction = Transaction.openOuter()) {
				inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
				transaction.commit();
			}
			stack = stack.copyWithCount(stack.getCount() - (int) inserted);
		}
		if (!stack.isEmpty()) {
			if (kind().material() == PipeMaterial.STRIPES) {
				ItemStack rest = useOnWorld(serverLevel, stack, side(face));
				dropAt(rest, facePoint(face), side(face), item.speed());
			} else {
				dropAt(stack, facePoint(face), side(face), item.speed());
			}
		}
	}

	/** An item with no exit drops at the centre, thrown the way it was going. */
	protected void dropAtCentre(TravelingItem<ItemStack> item) {
		Vec3 centre = Vec3.atLowerCornerOf(worldPosition).add(0.5, TravelingItem.FLOOR, 0.5);
		dropAt(item.stack(), centre, item.entry().opposite(), item.speed());
	}

	/** The point where the item path crosses {@code face}, in the world. */
	private Vec3 facePoint(Direction face) {
		double reach = TravelingItem.toCentre(side(face));
		return Vec3.atLowerCornerOf(worldPosition).add(0.5 + face.getStepX() * reach, TravelingItem.FLOOR + face.getStepY() * reach,
				0.5 + face.getStepZ() * reach);
	}

	/** Drops a stack as an item entity at {@code at}, moving towards {@code towards} a little faster than it travelled. */
	protected @Nullable ItemEntity dropAt(ItemStack stack, Vec3 at, MjSide towards, float speed) {
		if (level == null || stack.isEmpty()) {
			return null;
		}
		Direction direction = direction(towards);
		double push = 0.1 + speed * 2.0;
		double spread = level.getRandom().nextFloat() * 0.04 - 0.02;
		ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, stack,
				level.getRandom().nextGaussian() * spread + direction.getStepX() * push,
				level.getRandom().nextGaussian() * spread + direction.getStepY() * push,
				level.getRandom().nextGaussian() * spread + direction.getStepZ() * push);
		entity.setPickUpDelay(DROP_PICKUP_DELAY);
		level.addFreshEntity(entity);
		if (kind().material() == PipeMaterial.OBSIDIAN) {
			droppedByMe.remember(entity.getId());
		}
		return entity;
	}

	/** The client moves each item on by its speed, never past the centre before the next sync. */
	@Override
	public void clientTick() {
		if (shown.isEmpty()) {
			return;
		}
		List<TravelingItem<ItemStack>> moved = new ArrayList<>(shown.size());
		for (TravelingItem<ItemStack> item : shown) {
			double progress = item.progress() + item.speed();
			if (item.entry() != null) {
				double limit = item.toCentre() ? TravelingItem.toCentre(item.entry()) : TravelingItem.pathLength(item.entry(), item.exit());
				progress = Math.min(progress, limit);
			}
			moved.add(new TravelingItem<>(item.stack(), item.entry(), item.exit(), progress, item.speed()));
		}
		shown = moved;
	}

	/** Drops what is in flight, equal items joined first. */
	@Override
	public void dropContents() {
		if (level == null || level.isClientSide()) {
			return;
		}
		for (TravelingItem<ItemStack> item : rule.clear()) {
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), item.stack());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		loaded = true;
		ItemPipeRule<ItemStack> loaded = newRule();
		TagCodec codec = codec();
		List<TravelingItem<ItemStack>> read = new ArrayList<>();
		for (ValueInput entry : input.childrenListOrEmpty(ITEMS_TAG)) {
			ItemStack stack = entry.read(STACK_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY);
			MjSide face = entry.getString(ENTRY_TAG).map(ItemPipeBlockEntity::sideNamed).orElse(null);
			if (stack.isEmpty() || face == null) {
				continue;
			}
			MjSide exit = entry.getString(EXIT_TAG).map(ItemPipeBlockEntity::sideNamed).orElse(null);
			TravelingItem<ItemStack> item = new TravelingItem<>(stack, face, exit, entry.getDoubleOr(PROGRESS_TAG, 0.0),
					entry.getFloatOr(SPEED_TAG, ItemPipeRule.NORMAL_SPEED));
			if (codec != null) {
				entry.child(ROUTING_TAG).ifPresent(routing -> item.setTag(codec.load(routing)));
			}
			loaded.load(item);
			read.add(item);
		}
		rule = loaded;
		shown = read;
		for (int i = 0; i < DiamondFilter.SIZE; i++) {
			filter.set(i, null);
		}
		for (ValueInput entry : input.childrenListOrEmpty(FILTERS_TAG)) {
			int slot = entry.getIntOr(SLOT_TAG, -1);
			ItemStack ghost = entry.read(ITEM_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY);
			if (slot >= 0 && slot < DiamondFilter.SIZE && !ghost.isEmpty()) {
				filter.set(slot, ghost.copyWithCount(1));
			}
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		TagCodec codec = codec();
		ValueOutput.ValueOutputList list = output.childrenList(ITEMS_TAG);
		for (TravelingItem<ItemStack> item : rule.items()) {
			ValueOutput entry = list.addChild();
			entry.store(STACK_TAG, ItemStack.CODEC, item.stack());
			entry.putString(ENTRY_TAG, item.entry().name().toLowerCase(Locale.ROOT));
			if (item.exit() != null) {
				entry.putString(EXIT_TAG, item.exit().name().toLowerCase(Locale.ROOT));
			}
			entry.putDouble(PROGRESS_TAG, item.progress());
			entry.putFloat(SPEED_TAG, item.speed());
			if (codec != null && item.tag() != null) {
				codec.save(entry.child(ROUTING_TAG), item.tag());
			}
		}
		if (kind().material() == PipeMaterial.DIAMOND) {
			ValueOutput.ValueOutputList filters = output.childrenList(FILTERS_TAG);
			for (int i = 0; i < DiamondFilter.SIZE; i++) {
				ItemStack ghost = filter.get(i);
				if (ghost != null) {
					ValueOutput entry = filters.addChild();
					entry.putInt(SLOT_TAG, i);
					entry.store(ITEM_TAG, ItemStack.CODEC, ghost);
				}
			}
		}
	}

	/** The saved data without the items' private data, which stays on the server. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.getListOrEmpty(ITEMS_TAG).compoundStream().forEach(item -> item.remove(ROUTING_TAG));
		return tag;
	}

	private static @Nullable MjSide sideNamed(String name) {
		for (MjSide side : MjSide.values()) {
			if (side.name().toLowerCase(Locale.ROOT).equals(name)) {
				return side;
			}
		}
		return null;
	}

	static MjSide side(Direction direction) {
		return switch (direction) {
			case DOWN -> MjSide.DOWN;
			case UP -> MjSide.UP;
			case NORTH -> MjSide.NORTH;
			case SOUTH -> MjSide.SOUTH;
			case WEST -> MjSide.WEST;
			case EAST -> MjSide.EAST;
		};
	}

	static Direction direction(MjSide side) {
		return switch (side) {
			case DOWN -> Direction.DOWN;
			case UP -> Direction.UP;
			case NORTH -> Direction.NORTH;
			case SOUTH -> Direction.SOUTH;
			case WEST -> Direction.WEST;
			case EAST -> Direction.EAST;
		};
	}

	/** What the world says around the pipe when an item reaches the centre. */
	private class WorldExits implements ItemPipeRule.Exits<ItemStack> {
		@Override
		public boolean open(MjSide face) {
			return exitOpen(direction(face));
		}

		@Override
		public boolean accepts(MjSide face, ItemStack stack) {
			return takes(direction(face), stack);
		}

		/** The diamond pipe narrows the exits by its filter; the same item is the same item, whatever its components. */
		@Override
		public List<MjSide> narrow(List<MjSide> exits, ItemStack stack) {
			if (kind().material() != PipeMaterial.DIAMOND) {
				return exits;
			}
			return filter.narrow(exits, stack, (ghost, travelling) -> ghost.is(travelling.getItem()));
		}
	}

	/** The diamond pipe's filter as the slots the menu shows: one item per slot, a copy, never dropped. */
	private final class FilterSlots implements Container {
		@Override
		public int getContainerSize() {
			return DiamondFilter.SIZE;
		}

		@Override
		public boolean isEmpty() {
			for (int i = 0; i < DiamondFilter.SIZE; i++) {
				if (filter.get(i) != null) {
					return false;
				}
			}
			return true;
		}

		@Override
		public ItemStack getItem(int slot) {
			return filterSlot(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			return ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return ItemStack.EMPTY;
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			filter.set(slot, stack.isEmpty() ? null : stack.copyWithCount(1));
			setChanged();
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public void setChanged() {
			ItemPipeBlockEntity.this.setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return Container.stillValidBlockEntity(ItemPipeBlockEntity.this, player);
		}

		@Override
		public void clearContent() {
			for (int i = 0; i < DiamondFilter.SIZE; i++) {
				filter.set(i, null);
			}
		}
	}

	/** Whether the pipe lets items out by {@code face}: a working connection; for iron, only its target. */
	private boolean exitOpen(Direction face) {
		if (kind().material() == PipeMaterial.IRON && target().side() != side(face)) {
			return false;
		}
		return level != null && GenericPipeBlock.connects(level, worldPosition, kind(), face);
	}

	/** Whether what is on {@code face} takes {@code stack}: a joined pipe, or a storage with room for some of it. */
	private boolean takes(Direction face, ItemStack stack) {
		if (level == null || !GenericPipeBlock.connects(level, worldPosition, kind(), face)) {
			return false;
		}
		BlockPos neighbour = worldPosition.relative(face);
		if (level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock) {
			return true;
		}
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, neighbour, face.getOpposite());
		return storage != null && StorageUtil.simulateInsert(storage, ItemVariant.of(stack), stack.getCount(), null) > 0;
	}

	/** A neighbour's item storage as the wooden pipe sees it: its first slot that holds something. */
	private static final class StorageSource implements WoodExtraction.Source<ItemStack> {
		private final Storage<ItemVariant> storage;
		private @Nullable StorageView<ItemVariant> first;

		StorageSource(Storage<ItemVariant> storage) {
			this.storage = storage;
		}

		@Override
		public int firstStack() {
			for (StorageView<ItemVariant> view : storage.nonEmptyViews()) {
				if (!view.isResourceBlank() && view.getAmount() > 0) {
					first = view;
					return (int) Math.min(view.getAmount(), Integer.MAX_VALUE);
				}
			}
			first = null;
			return 0;
		}

		@Override
		public ItemStack take(int count) {
			if (first == null) {
				return ItemStack.EMPTY;
			}
			ItemVariant resource = first.getResource();
			long extracted;
			try (Transaction transaction = Transaction.openOuter()) {
				extracted = first.extract(resource, count, transaction);
				transaction.commit();
			}
			return resource.toStack((int) extracted);
		}
	}

	/**
	 * The pipe's entry on one face: takes one stack per insert. What a transaction inserts waits in
	 * a list and enters the pipe only when the outer transaction commits, so an aborted or simulated
	 * insert changes nothing.
	 */
	private final class Entry extends SnapshotParticipant<Integer> implements InsertionOnlyStorage<ItemVariant> {
		private final Direction face;
		private final List<ItemStack> pending = new ArrayList<>();

		Entry(Direction face) {
			this.face = face;
		}

		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int count = (int) Math.min(maxAmount, resource.toStack().getMaxStackSize());
			if (count <= 0) {
				return 0;
			}
			updateSnapshots(transaction);
			pending.add(resource.toStack(count));
			return count;
		}

		@Override
		protected Integer createSnapshot() {
			return pending.size();
		}

		@Override
		protected void readSnapshot(Integer snapshot) {
			while (pending.size() > snapshot) {
				pending.removeLast();
			}
		}

		@Override
		protected void onFinalCommit() {
			for (ItemStack stack : pending) {
				enter(new TravelingItem<>(stack, ItemPipeRule.NORMAL_SPEED, 0), face);
			}
			pending.clear();
			sync();
		}
	}
}

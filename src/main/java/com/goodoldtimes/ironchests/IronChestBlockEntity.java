package com.goodoldtimes.ironchests;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The content of one chest: {@code variant.slots()} stacks, saved in the vanilla container
 * form ({@code Items}, {@code CustomName}, {@code lock}). Counts its viewers and animates the
 * lid with the vanilla helpers. The crystal chest also keeps its {@link #topStacks()}, sent to
 * clients in the update packet and never saved.
 */
public class IronChestBlockEntity extends BaseContainerBlockEntity implements LidBlockEntity {
	/** The 1.2.5 rule: the chest stays usable while the player is within 8 blocks of its centre. */
	public static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	/** Field of the update tag carrying the crystal chest's top stacks to clients. */
	private static final String TOP_STACKS_TAG = "TopStacks";
	private static final int EVENT_SET_OPEN_COUNT = 1;

	private final ChestVariant variant;
	private NonNullList<ItemStack> items;
	private List<ItemStack> topStacks = List.of();
	private final ChestLidController lidController = new ChestLidController();
	private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level level, BlockPos pos, BlockState state) {
			playSound(level, pos, SoundEvents.CHEST_OPEN);
		}

		@Override
		protected void onClose(Level level, BlockPos pos, BlockState state) {
			playSound(level, pos, SoundEvents.CHEST_CLOSE);
		}

		@Override
		protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int previous, int current) {
			level.blockEvent(pos, state.getBlock(), EVENT_SET_OPEN_COUNT, current);
		}

		@Override
		public boolean isOwnContainer(Player player) {
			return player.containerMenu instanceof IronChestMenu menu && menu.container() == IronChestBlockEntity.this;
		}
	};

	public IronChestBlockEntity(BlockPos pos, BlockState state) {
		super(IronChests.BLOCK_ENTITY_TYPE, pos, state);
		this.variant = state.getBlock() instanceof IronChestBlock block ? block.variant() : ChestVariant.IRON;
		this.items = NonNullList.withSize(variant.slots(), ItemStack.EMPTY);
	}

	public ChestVariant variant() {
		return variant;
	}

	/** How many players have this chest open right now (server side). */
	public int openCount() {
		return openersCounter.getOpenerCount();
	}

	/**
	 * Crystal chest only: at most {@link TopStacks#MAX} stacks, one per kind of item, the most
	 * plentiful first (rule in {@link TopStacks}); each is a copy of the item with its count capped
	 * at the item's stack size. Empty for the other variants.
	 */
	public List<ItemStack> topStacks() {
		return topStacks;
	}

	@Override
	public int getContainerSize() {
		return variant.slots();
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return IronChestMenu.server(variant, containerId, inventory, this);
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		if (variant.transparent()) {
			// Clients get the list in the update tag; the server rebuilds it from the content.
			topStacks = input.list(TOP_STACKS_TAG, ItemStack.CODEC)
					.map(list -> {
						List<ItemStack> read = new ArrayList<>();
						list.forEach(read::add);
						return List.copyOf(read);
					})
					.orElseGet(this::computeTopStacks);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			if (variant.transparent()) {
				ValueOutput.TypedOutputList<ItemStack> list = output.list(TOP_STACKS_TAG, ItemStack.CODEC);
				topStacks.forEach(list::add);
			}
			return output.buildResult();
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (variant.transparent() && level != null && !level.isClientSide()) {
			List<ItemStack> fresh = computeTopStacks();
			if (!sameStacks(fresh, topStacks)) {
				topStacks = fresh;
				level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	private List<ItemStack> computeTopStacks() {
		List<TopStacks.Entry<StackKey>> content = new ArrayList<>(items.size());
		for (ItemStack stack : items) {
			if (!stack.isEmpty()) {
				content.add(new TopStacks.Entry<>(new StackKey(stack), stack.getCount()));
			}
		}
		List<ItemStack> result = new ArrayList<>();
		for (TopStacks.Entry<StackKey> entry : TopStacks.of(content)) {
			ItemStack stack = entry.key().stack();
			result.add(stack.copyWithCount(Math.min(entry.count(), stack.getMaxStackSize())));
		}
		return List.copyOf(result);
	}

	private static boolean sameStacks(List<ItemStack> a, List<ItemStack> b) {
		if (a.size() != b.size()) {
			return false;
		}
		for (int i = 0; i < a.size(); i++) {
			ItemStack x = a.get(i);
			ItemStack y = b.get(i);
			if (x.getCount() != y.getCount() || !ItemStack.isSameItemSameComponents(x, y)) {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id == EVENT_SET_OPEN_COUNT) {
			lidController.shouldBeOpen(value > 0);
			return true;
		}
		return super.triggerEvent(id, value);
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
			openersCounter.incrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState(), user.getContainerInteractionRange());
		}
	}

	@Override
	public void stopOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
			openersCounter.decrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState());
		}
	}

	@Override
	public List<ContainerUser> getEntitiesWithContainerOpen() {
		return level == null ? List.of() : openersCounter.getEntitiesWithContainerOpen(level, worldPosition);
	}

	/** Called by the block's scheduled tick while someone has the chest open. */
	void recheckOpen() {
		if (!remove && level != null) {
			openersCounter.recheckOpeners(level, worldPosition, getBlockState());
		}
	}

	@Override
	public float getOpenNess(float partialTicks) {
		return lidController.getOpenness(partialTicks);
	}

	/** Client ticker: moves the lid towards open or closed. */
	public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, IronChestBlockEntity chest) {
		chest.lidController.tickLid();
	}

	private static void playSound(Level level, BlockPos pos, SoundEvent sound) {
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, 0.5F,
				level.getRandom().nextFloat() * 0.1F + 0.9F);
	}

	/** Item and components of a stack, compared the way stacks merge; the count is not part of it. */
	private record StackKey(ItemStack stack) {
		@Override
		public boolean equals(Object other) {
			return other instanceof StackKey key && ItemStack.isSameItemSameComponents(stack, key.stack);
		}

		@Override
		public int hashCode() {
			return ItemStack.hashItemAndComponents(stack);
		}
	}
}

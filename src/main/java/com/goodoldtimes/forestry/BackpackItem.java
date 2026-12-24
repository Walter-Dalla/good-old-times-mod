package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.storage.BackpackRule;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.BackpackRule.Pack;
import com.goodoldtimes.forestry.storage.ResupplyRule;
import com.goodoldtimes.ic2.PersonalSafeBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;

/**
 * A backpack of Forestry, or the apiarist's bag: stores the items of its {@link Kind} in its own stack
 * ({@link BackpackContents}). What it does on its own is its {@link Mode}
 * ({@code docs/modpack/forestry-mochilas.md}).
 */
public final class BackpackItem extends Item {
	public static final int TIER_1_SLOTS = 15;
	/** Slots of a woven backpack. */
	public static final int TIER_2_SLOTS = 45;
	public static final int APIARIST_SLOTS = 125;

	private static final String LANG = "backpack.good-old-times.";

	/** What a backpack is for, in the order they collect and resupply. */
	public enum Kind {
		MINER(3545213),
		DIGGER(3554501),
		FORESTER(3437607),
		HUNTER(4268565),
		ADVENTURER(8370370),
		BUILDER(14498362),
		/** The apiarist's bag: for bees, and it never resupplies the player. */
		APIARIST(12882493);

		/** The kinds of the original's backpacks proper, every one but the bag. */
		static final List<Kind> BACKPACKS = List.of(MINER, DIGGER, FORESTER, HUNTER, ADVENTURER, BUILDER);

		private final int colour;
		private final TagKey<Item> accepted;

		Kind(int colour) {
			this.colour = colour;
			accepted = TagKey.create(Registries.ITEM, GoodOldTimes.id("backpack/" + name().toLowerCase(Locale.ROOT)));
		}

		/** The tint of the cloth, RGB. */
		public int colour() {
			return colour;
		}

		/** The items the backpack stores, {@code good-old-times:backpack/<kind>}. */
		public TagKey<Item> accepted() {
			return accepted;
		}

		public boolean accepts(ItemStack stack) {
			return stack.is(accepted);
		}
	}

	private final Kind kind;
	private final int slots;

	/** One to a stack; the tooltip has its own count of the contents, in place of the game's list. */
	public BackpackItem(Properties properties, Kind kind, int slots) {
		super(properties.stacksTo(1)
				.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true)));
		this.kind = kind;
		this.slots = slots;
	}

	public Kind kind() {
		return kind;
	}

	/** How many stacks it holds. */
	public int slots() {
		return slots;
	}

	/** The stack's mode; {@link Mode#NORMAL} when it has none. */
	public static Mode mode(ItemStack stack) {
		return stack.getOrDefault(ForestryBackpacks.MODE, Mode.NORMAL);
	}

	/** Sneaking, on a chest it {@link #chest serves} and the player may open: trades with it. On anything else the click goes on to {@link #use}. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Container chest = chest(level, pos);
		if (chest == null) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && mayOpen(player, level, pos, context.getClickLocation())) {
			exchange(context.getItemInHand(), chest);
		}
		return InteractionResult.SUCCESS;
	}

	/** Whether the block there, with both halves of a double chest, opens for the player, who is told when it does not. */
	private static boolean mayOpen(Player player, Level level, BlockPos pos, Vec3 clicked) {
		BlockEntity entity = level.getBlockEntity(pos);
		for (BlockEntity half : new BlockEntity[] {entity, otherHalf(level, pos)}) {
			if (half instanceof BaseContainerBlockEntity locked && !locked.canOpen(player)) {
				BaseContainerBlockEntity.sendChestLockedNotifications(clicked, player, locked.getDisplayName());
				return false;
			}
		}
		return !(entity instanceof PersonalSafeBlockEntity safe) || safe.canAccess(player);
	}

	/** The other half of the double chest at {@code pos}; null for anything else. */
	private static @Nullable ChestBlockEntity otherHalf(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
				&& level.getBlockEntity(ChestBlock.getConnectedBlockPos(pos, state)) instanceof ChestBlockEntity other ? other : null;
	}

	/** What the backpack trades with at {@code pos}: of a double chest, the half there comes first. Null for none. */
	private @Nullable Container chest(Level level, BlockPos pos) {
		BlockEntity entity = level.getBlockEntity(pos);
		if (!(entity instanceof Container clicked)) {
			return null;
		}
		BlockState state = level.getBlockState(pos);
		boolean apiaristPair = kind == Kind.APIARIST && state.is(ForestryBackpacks.APIARIST_BAG_TARGETS);
		if (!BackpackRule.serves(entity instanceof ChestBlockEntity, clicked.getContainerSize(), entity instanceof FactoryMachineBlockEntity,
				apiaristPair)) {
			return null;
		}
		ChestBlockEntity other = entity instanceof ChestBlockEntity ? otherHalf(level, pos) : null;
		return other == null ? clicked : new CompoundContainer(clicked, other);
	}

	private void exchange(ItemStack backpack, Container chest) {
		BackpackContents.Names names = new BackpackContents.Names();
		BackpackContents contents = new BackpackContents(backpack, names);
		Pack pack = contents.pack();
		BackpackRule.exchange(pack.mode(), contents, pack.accepts(), names.slots(chest, chest.getContainerSize()));
		contents.save();
		chest.setChanged();
	}

	/** Opens the backpack; sneaking, goes to the next mode and says which. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer opener) {
			if (player.isSecondaryUseActive()) {
				ItemStack backpack = player.getItemInHand(hand);
				setMode(backpack, mode(backpack).next());
				player.sendOverlayMessage(modeLine(mode(backpack)));
			} else {
				BackpackMenu.open(opener, hand);
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static void setMode(ItemStack backpack, Mode mode) {
		if (mode == Mode.NORMAL) {
			backpack.remove(ForestryBackpacks.MODE);
		} else {
			backpack.set(ForestryBackpacks.MODE, mode);
		}
		if (mode == Mode.RESUPPLY) {
			backpack.set(ForestryBackpacks.RESUPPLY, ResupplyRule.START);
		} else {
			backpack.remove(ForestryBackpacks.RESUPPLY);
		}
	}

	/** Whether two stacks of a backpack differ at most in what changes on its own: the contents and the counter. */
	private static boolean sameButForItsWork(ItemStack before, ItemStack after) {
		return ItemStack.matchesIgnoringComponents(before, after,
				component -> component == DataComponents.CONTAINER || component == ForestryBackpacks.RESUPPLY);
	}

	/** A backpack in the hand does not bob while it collects or refills. */
	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
		return !sameButForItsWork(before, after);
	}

	/** Nor does its work interrupt the digging. */
	@Override
	public boolean allowContinuingBlockBreaking(Player player, ItemStack before, ItemStack after) {
		return sameButForItsWork(before, after);
	}

	private static Component modeLine(Mode mode) {
		return Component.translatable(LANG + "mode", Component.translatable(LANG + "mode." + ForestryBackpacks.id(mode)));
	}

	/** The mode, unless it is the normal one, and how many slots are taken. */
	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Mode mode = mode(stack);
		if (mode != Mode.NORMAL) {
			lines.accept(modeLine(mode).copy().withStyle(ChatFormatting.GRAY));
		}
		long used = BackpackContents.read(stack).stream().filter(item -> !item.isEmpty()).count();
		lines.accept(Component.translatable(LANG + "used", used, slots).withStyle(ChatFormatting.GRAY));
	}
}

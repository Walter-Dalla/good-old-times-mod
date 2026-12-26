package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.enderstorage.EnderPouchItem;
import com.goodoldtimes.ic2.MiningLaserItem;
import com.goodoldtimes.ic2.TerraformerBlueprintItem;
import com.goodoldtimes.ic2.Wrenchable;
import com.goodoldtimes.ironchests.ChestUpgradeItem;
import com.goodoldtimes.wirelessredstone.RemoteItem;
import com.mojang.authlib.GameProfile;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The player who uses the items of a deployer or an assembler, standing at its work face. Nothing stays with this
 * player: the stacks of the machine are lent for the time of one use, and all that is held then goes back.
 */
final class DeployerHand {
	/** Items a pack maker keeps from being used by a machine. */
	static final TagKey<Item> BLOCKED = TagKey.create(Registries.ITEM, GoodOldTimes.id("deployer_blocked"));

	private static final GameProfile PROFILE = new GameProfile(UUID.fromString("5d1a7e0c-6b0f-4c53-9a53-0e6d3a1c7b42"), "[Deployer]");
	private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
	private static final int HAND_SLOT = 0;
	/** How far a player of 1.2.5 reached. */
	private static final int REACH = 5;
	private static final double CREATURE_REACH = 2.5;
	/** From the middle of the block to the eyes, a hair outside the face. */
	private static final double TO_EYES = 0.51;
	/** The feet of the player below the bottom of the block, with the work face to a side. */
	private static final double FEET = -1.1;
	private static final double EYE_HEIGHT = 1.62;
	private static final int HOTBAR = Inventory.SELECTION_SIZE;

	/** The longest delay between two uses that is counted to its end, in ticks: a minute. */
	private static final long LONGEST_DELAY = 1200;
	/** When the player of a level last used something. */
	private static final Map<ServerLevel, Long> LAST_USE = new WeakHashMap<>();
	/** The items whose use ended in an error, each told in the log once. */
	private static final Set<Item> FAILED = new HashSet<>();

	private DeployerHand() {
	}

	/**
	 * Uses the stack of one slot in front of the machine. The slots {@code first} to {@code first + count - 1} are lent
	 * with it, and take what the use gives.
	 *
	 * @return whether the item did something
	 */
	static boolean use(MachineBlockEntity machine, int first, int count, int acting) {
		ItemStack stack = machine.inventory().getItem(acting);
		ServerLevel level = machine.server();
		BlockPos front = machine.getBlockPos().relative(machine.workFace());
		if (stack.isEmpty() || stack.is(BLOCKED) || !LoadedLevel.isThere(level, front)
				|| !LoadedLevel.isThere(level, front.relative(machine.workFace(), REACH))) {
			return false;
		}
		Item item = stack.getItem();
		FakePlayer player = FakePlayer.get(level, PROFILE);
		// What one use places may set off another machine, whose use then runs inside this one.
		Lent outer = Lent.from(player);
		try {
			stand(player, machine);
			lend(machine, player, first, count, acting);
			coolDown(player, level);
			return tryUse(player, level, machine, front);
		} catch (RuntimeException error) {
			if (FAILED.add(item)) {
				GoodOldTimes.LOGGER.error("The use of {} by the machine at {} failed", item, machine.getBlockPos(), error);
			}
			return false;
		} finally {
			player.stopUsingItem();
			takeBack(machine, player, front, first, count, acting);
			outer.giveBack(player);
		}
	}

	/** What the player held and where, before a use. */
	private record Lent(ItemStack[] stacks, int selected, Vec3 position, float yaw, float pitch) {
		static Lent from(FakePlayer player) {
			Inventory inventory = player.getInventory();
			ItemStack[] stacks = new ItemStack[inventory.getContainerSize()];
			for (int slot = 0; slot < stacks.length; slot++) {
				stacks[slot] = inventory.getItem(slot);
				inventory.setItem(slot, ItemStack.EMPTY);
			}
			return new Lent(stacks, inventory.getSelectedSlot(), player.position(), player.getYRot(), player.getXRot());
		}

		void giveBack(FakePlayer player) {
			for (int slot = 0; slot < stacks.length; slot++) {
				player.getInventory().setItem(slot, stacks[slot]);
			}
			player.getInventory().setSelectedSlot(selected);
			player.snapTo(position, yaw, pitch);
			player.setYHeadRot(yaw);
		}
	}

	private static void stand(FakePlayer player, MachineBlockEntity machine) {
		Direction face = machine.workFace();
		if (player.gameMode() != GameType.SURVIVAL) {
			player.setGameMode(GameType.SURVIVAL);
		}
		player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE).setBaseValue(REACH);
		BlockPos pos = machine.getBlockPos();
		double feet = switch (face) {
			case UP -> FEET + TO_EYES;
			case DOWN -> 0.5 - TO_EYES - EYE_HEIGHT;
			default -> FEET;
		};
		float yaw = face.getAxis().isVertical() ? 0 : face.toYRot();
		player.snapTo(pos.getX() + 0.5 + TO_EYES * face.getStepX(), pos.getY() + feet, pos.getZ() + 0.5 + TO_EYES * face.getStepZ(),
				yaw, -90 * face.getStepY());
		player.setYHeadRot(yaw);
	}

	/**
	 * This player has no tick of its own, in which delays run out: the time since the last use is made up for here. The
	 * item's own cooldown is of today's game and goes at once; what is left is a delay that a mod counts by itself.
	 */
	private static void coolDown(FakePlayer player, ServerLevel level) {
		ItemCooldowns cooldowns = player.getCooldowns();
		long now = level.getGameTime();
		Long last = LAST_USE.put(level, now);
		long passed = last == null ? 0 : Math.min(now - last, LONGEST_DELAY);
		for (long tick = 0; tick < passed; tick++) {
			cooldowns.tick();
		}
		cooldowns.removeCooldown(cooldowns.getCooldownGroup(player.getMainHandItem()));
	}

	/**
	 * Where the player holds the machine's stacks that are not in the hand: never in the column over the hand, from
	 * which an emptied hand is refilled.
	 */
	private static int aside(int index) {
		return HOTBAR + 1 + index + index / (HOTBAR - 1);
	}

	private static void lend(MachineBlockEntity machine, FakePlayer player, int first, int count, int acting) {
		Inventory inventory = player.getInventory();
		inventory.setSelectedSlot(HAND_SLOT);
		for (int index = 0; index < count; index++) {
			int slot = first + index;
			inventory.setItem(slot == acting ? HAND_SLOT : aside(index), machine.inventory().getItem(slot));
			machine.inventory().setItem(slot, ItemStack.EMPTY);
		}
	}

	private static void takeBack(MachineBlockEntity machine, FakePlayer player, BlockPos front, int first, int count, int acting) {
		Inventory inventory = player.getInventory();
		Container slots = machine.inventory();
		List<ItemStack> more = new ArrayList<>();
		for (int index = 0; index < count; index++) {
			int slot = first + index;
			ItemStack stack = inventory.removeItemNoUpdate(slot == acting ? HAND_SLOT : aside(index));
			if (!machine.isRemoved() && slots.getItem(slot).isEmpty()) {
				slots.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
			} else {
				more.add(stack);
			}
		}
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			more.add(inventory.removeItemNoUpdate(slot));
		}
		for (ItemStack stack : more) {
			if (!machine.isRemoved()) {
				put(slots, first, count, stack);
			}
			if (!stack.isEmpty()) {
				Containers.dropItemStack(machine.getLevel(), front.getX(), front.getY(), front.getZ(), stack);
			}
		}
	}

	/** Puts as much of the stack as fits in the slots: first with others like it, then where there is nothing. */
	private static void put(Container slots, int first, int count, ItemStack stack) {
		for (int slot = first; slot < first + count && !stack.isEmpty(); slot++) {
			ItemStack there = slots.getItem(slot);
			int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
			if (moved > 0 && ItemStack.isSameItemSameComponents(there, stack)) {
				there.grow(moved);
				stack.shrink(moved);
				slots.setChanged();
			}
		}
		for (int slot = first; slot < first + count && !stack.isEmpty(); slot++) {
			if (slots.getItem(slot).isEmpty()) {
				slots.setItem(slot, stack.split(stack.getMaxStackSize()));
			}
		}
	}

	private static boolean tryUse(FakePlayer player, ServerLevel level, MachineBlockEntity machine, BlockPos front) {
		ItemStack stack = player.getMainHandItem();
		boolean worked;
		if (actsBeforeTheBlock(stack.getItem())) {
			worked = useFirst(player, level, stack, onTopOf(front));
		} else if (stack.is(ItemTags.DYES) || stack.is(Items.BONE_MEAL) || stack.getItem() instanceof MinecartItem) {
			worked = useOn(player, stack, front);
		} else {
			worked = useOnGround(player, level, stack, front);
		}
		return worked || useInTheAir(player, level, machine, front) || useOnCreature(player, level, machine);
	}

	private static BlockHitResult onTopOf(BlockPos pos) {
		return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
	}

	/** The items that acted before the block did in 1.2.5, and on no block after. The blueprint of a terraformer was a plain one. */
	private static boolean actsBeforeTheBlock(Item item) {
		return item instanceof Wrenchable.UsedFirst && !(item instanceof TerraformerBlueprintItem) || item instanceof ScrewdriverItem
				|| item instanceof ChestUpgradeItem || item instanceof RemoteItem || item instanceof EnderPouchItem || item instanceof MiningLaserItem
				|| item instanceof DiskItem;
	}

	private static boolean useFirst(FakePlayer player, ServerLevel level, ItemStack stack, BlockHitResult hit) {
		InteractionResult result = switch (stack.getItem()) {
			case Wrenchable.UsedFirst item -> item.useFirst(stack, level, hit.getBlockPos(), player, HAND, hit.getDirection());
			case EnderPouchItem item -> item.useOn(new UseOnContext(player, HAND, hit));
			case MiningLaserItem item -> item.useOn(new UseOnContext(player, HAND, hit));
			case DiskItem _ -> DiskDriveBlock.insert(level, hit.getBlockPos(), player, HAND, stack) ? InteractionResult.SUCCESS : InteractionResult.PASS;
			default -> UseBlockCallback.EVENT.invoker().interact(player, level, HAND, hit);
		};
		return result.consumesAction();
	}

	/** An item that only begins to be used, held for a while, did nothing. */
	private static boolean useOn(FakePlayer player, ItemStack stack, BlockPos pos) {
		return stack.useOn(new UseOnContext(player, HAND, onTopOf(pos))).consumesAction() && !player.isUsingItem();
	}

	private static boolean useOnGround(FakePlayer player, ServerLevel level, ItemStack stack, BlockPos front) {
		BlockPos ground = front.below();
		BlockState below = level.getBlockState(ground);
		BlockState ahead = level.getBlockState(front);
		// In 1.2.5 a liquid and fire were not replaced by a click on them: the block went over them.
		if (stack.getItem() instanceof BlockItem && (below.getBlock() instanceof LiquidBlock || below.getBlock() instanceof BaseFireBlock)) {
			return ahead.canBeReplaced() && useOn(player, stack, front);
		}
		// A creature was born over the block clicked, even over air.
		if (stack.getItem() instanceof SpawnEggItem && below.getCollisionShape(level, ground).isEmpty()
				&& ahead.getCollisionShape(level, front).isEmpty()) {
			return useOn(player, stack, front);
		}
		// Today the jukebox takes the record; it was the record that put itself in.
		if (stack.has(DataComponents.JUKEBOX_PLAYABLE) && JukeboxPlayable.tryInsertIntoJukebox(level, ground, stack, player).consumesAction()) {
			return true;
		}
		return useOn(player, stack, ground);
	}

	/** Did something only if the stack became another or its count changed: food and a bow do nothing. */
	private static boolean useInTheAir(FakePlayer player, ServerLevel level, MachineBlockEntity machine, BlockPos front) {
		ItemStack stack = player.getMainHandItem();
		int count = stack.getCount();
		InteractionResult result = machine.workFace() == Direction.DOWN && stack.getItem() instanceof BucketItem bucket
				&& bucket.getContent() != Fluids.EMPTY ? emptyStraightDown(player, level, stack, bucket, front) : stack.use(level, player, HAND);
		@Nullable ItemStack given = result instanceof InteractionResult.Success success ? success.heldItemTransformedTo() : null;
		ItemStack after = given != null ? given : player.getMainHandItem();
		player.setItemInHand(HAND, after.isEmpty() ? ItemStack.EMPTY : after);
		if (undress(player)) {
			return false;
		}
		return after != stack || after.getCount() != count;
	}

	/** Facing down, the original emptied a bucket right in front, whatever was below. */
	private static InteractionResult emptyStraightDown(FakePlayer player, ServerLevel level, ItemStack stack, BucketItem bucket, BlockPos front) {
		if (!bucket.emptyContents(player, level, front, null)) {
			return InteractionResult.FAIL;
		}
		bucket.checkExtraContent(player, level, stack, front);
		return InteractionResult.SUCCESS.heldItemTransformedTo(BucketItem.getEmptySuccessItem(stack, player));
	}

	/** Puts what the use put on the body back in the hand; 1.2.5 did not dress a player so. */
	private static boolean undress(FakePlayer player) {
		boolean dressed = false;
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			ItemStack worn = slot.isArmor() ? player.getItemBySlot(slot) : ItemStack.EMPTY;
			if (worn.isEmpty()) {
				continue;
			}
			dressed = true;
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				player.setItemSlot(slot, ItemStack.EMPTY);
				player.setItemInHand(HAND, worn);
			} else if (ItemStack.isSameItemSameComponents(held, worn)) {
				player.setItemSlot(slot, ItemStack.EMPTY);
				held.grow(worn.getCount());
			}
		}
		return dressed;
	}

	private static boolean useOnCreature(FakePlayer player, ServerLevel level, MachineBlockEntity machine) {
		Vec3 from = Vec3.atCenterOf(machine.getBlockPos());
		Vec3 look = machine.workFace().getUnitVec3().scale(CREATURE_REACH);
		Entity nearest = null;
		Vec3 met = from;
		for (Entity entity : level.getEntities(player, new AABB(from, from).expandTowards(look).inflate(1), Entity::isPickable)) {
			AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
			if (box.contains(from)) {
				nearest = entity;
				met = from;
				break;
			}
			Optional<Vec3> hit = box.clip(from, from.add(look));
			if (hit.isPresent() && (nearest == null || from.distanceTo(hit.get()) < from.distanceTo(met))) {
				nearest = entity;
				met = hit.get();
			}
		}
		if (nearest == null) {
			return false;
		}
		ItemStack stack = player.getMainHandItem();
		int count = stack.getCount();
		try {
			boolean taken = player.interactOn(nearest, HAND, met.subtract(nearest.position())).consumesAction() && !player.isUsingItem();
			return taken || player.getMainHandItem() != stack || stack.getCount() != count;
		} finally {
			// No screen opens for this player, and a villager who waits for one trades with nobody else.
			if (nearest instanceof Merchant merchant && merchant.getTradingPlayer() == player) {
				merchant.setTradingPlayer(null);
			}
		}
	}
}

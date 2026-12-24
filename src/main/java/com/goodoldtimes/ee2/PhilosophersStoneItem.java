package com.goodoldtimes.ee2;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.stone.StoneAreaRule;
import com.goodoldtimes.ee2.stone.StoneAreaRule.Face;
import com.goodoldtimes.ee2.stone.StoneExchangeRule;
import com.goodoldtimes.ee2.stone.StoneExchangeRule.Beside;
import com.goodoldtimes.ee2.stone.StoneExchangeRule.Change;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Philosopher's Stone: used on a block it turns the blocks of an area into their kin ({@link StoneAreaRule},
 * {@link StoneExchangeRule}), used in the air it freezes water and hardens lava in reach, both free of any cost. The
 * release key fires a {@link PhilosopherEssenceEntity}, the extra key opens a crafting grid.
 * Rule: {@code docs/modpack/equivalent-exchange-2-pedra.md}.
 */
public class PhilosophersStoneItem extends Item implements Ee2KeyItem {
	/** Ticks between two uses, on a block or in the air. */
	public static final int COOLDOWN = 10;
	/** How far the use in the air looks for a liquid, in blocks. */
	private static final double LIQUID_REACH = 5.0;
	/** One block in this many smokes. */
	private static final int SMOKE_CHANCE = 8;
	private static final Component PORTABLE_CRAFTING = Component.translatable("container." + GoodOldTimes.MOD_ID + ".ee2.portable_crafting");
	private static final String MODE_MESSAGE = "message." + GoodOldTimes.MOD_ID + ".ee2.stone_mode.";

	/** What a key, a use or a tick writes on the stone. */
	private static final List<DataComponentType<?>> WORK = List.of(Ee2Components.MODE, Ee2Components.CHARGE, Ee2Components.CHARGE_GOAL,
			Ee2Components.CHARGE_TICKS, Ee2Stone.READY);

	public PhilosophersStoneItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public int maxCharge() {
		return StoneAreaRule.MAX_CHARGE;
	}

	/** The shape mode of {@code stack}, one of {@link StoneAreaRule}'s. */
	public static int mode(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.MODE, StoneAreaRule.CUBE);
	}

	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		int mode = StoneAreaRule.nextMode(mode(stack));
		stack.set(Ee2Components.MODE, mode);
		player.sendSystemMessage(Component.translatable(MODE_MESSAGE + switch (mode) {
			case StoneAreaRule.LINE -> "line";
			case StoneAreaRule.PANEL -> "panel";
			default -> "cube";
		}));
	}

	/** Fires the projectile that transmutes a mob. Neither waits for the cooldown nor starts it, and costs nothing by itself. */
	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		player.swing(InteractionHand.MAIN_HAND, stack.getInteractAnimation(), true);
		playTransmute(level, player);
		PhilosopherEssenceEntity.fire(level, player);
	}

	/** Opens a crafting grid that needs no table. */
	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new PortableCraftingMenu(id, inventory, ContainerLevelAccess.create(level, user.blockPosition())),
				PORTABLE_CRAFTING));
	}

	/**
	 * The game's crafting grid, open wherever the player goes. The access only gives it the level: without one it
	 * would craft nothing and lose what is in the grid when it closes.
	 */
	private static final class PortableCraftingMenu extends CraftingMenu {
		private PortableCraftingMenu(int id, Inventory inventory, ContainerLevelAccess access) {
			super(id, inventory, access);
		}

		@Override
		public boolean stillValid(Player player) {
			return true;
		}
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		// The client only learns that the click was taken: the server swings the arm when the stone works.
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)
				|| !startCooldown(stack, level)) {
			return InteractionResult.CONSUME;
		}
		playTransmute(level, player);
		Direction side = context.getClickedFace();
		Face face = Face.values()[side.get3DDataValue()];
		BlockPos origin = context.getClickedPos();
		if (StoneAreaRule.clicksBelow(id(level.getBlockState(origin)), face)) {
			origin = origin.below();
		}
		String clicked = id(level.getBlockState(origin));
		List<int[]> offsets = StoneExchangeRule.changesAlone(clicked) ? List.of(new int[3])
				: StoneAreaRule.offsets(face, mode(stack), charge(stack));
		for (int[] offset : offsets) {
			BlockPos pos = origin.offset(offset[0], offset[1], offset[2]);
			BlockState state = level.getBlockState(pos);
			if (StoneExchangeRule.sameOrigin(clicked, id(state)) && mayChange(level, player, pos, side, stack)) {
				exchange(level, player, pos, state, side, stack);
			}
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	/** Changes the block visited at {@code pos}, which is {@code state}, and the one beside it that goes along. */
	private static void exchange(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, Direction side, ItemStack stack) {
		String block = id(state);
		BlockState above = level.getBlockState(pos.above());
		boolean waterEvaporates = level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos);
		Change change = StoneExchangeRule.exchange(block, player.isShiftKeyDown(), waterEvaporates, above.isAir() ? id(Blocks.AIR.defaultBlockState()) : id(above));
		if (change != null) {
			BlockState changed = StoneExchangeRule.changesAlone(block) ? sameTreePart(block(change.block()), state) : block(change.block()).defaultBlockState();
			Beside beside = change.beside();
			if (beside == null) {
				level.setBlockAndUpdate(pos, changed);
			} else {
				BlockPos other = pos.above(beside.y());
				if (!mayChange(level, player, other, side, stack)) {
					return;
				}
				BlockState otherChanged = block(beside.block()).defaultBlockState();
				// The plant first and without an update: it would fall from a soil that has not changed yet.
				if (beside.y() > 0) {
					setQuietly(level, other, otherChanged);
					level.setBlockAndUpdate(pos, changed);
				} else {
					setQuietly(level, pos, changed);
					level.setBlockAndUpdate(other, otherChanged);
				}
			}
		}
		if (StoneExchangeRule.smokes(block)) {
			smoke(level, pos);
		}
	}

	/**
	 * {@code block} with the axis of a log, or the distance to the trunk of leaves. As in the original, the new leaves
	 * do not count as placed by a player; only the placed ones without a trunk near still do, or they would vanish.
	 */
	private static BlockState sameTreePart(Block block, BlockState before) {
		BlockState state = block.withPropertiesOf(before);
		if (!state.hasProperty(LeavesBlock.PERSISTENT)) {
			return state;
		}
		boolean hedge = before.getValue(LeavesBlock.PERSISTENT) && before.getValue(LeavesBlock.DISTANCE) == LeavesBlock.DECAY_DISTANCE;
		return state.setValue(LeavesBlock.PERSISTENT, hedge);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		Vec3 eye = player.getEyePosition();
		// Only a liquid's source stops the ray; what flows is looked through.
		BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getViewVector(1.0F).scale(LIQUID_REACH)), ClipContext.Block.OUTLINE,
				ClipContext.Fluid.SOURCE_ONLY, player));
		boolean ready = !(level instanceof ServerLevel server) || startCooldown(stack, server);
		Block liquid = hit.getType() == HitResult.Type.BLOCK ? level.getBlockState(hit.getBlockPos()).getBlock() : Blocks.AIR;
		if (liquid != Blocks.WATER && liquid != Blocks.LAVA) {
			return InteractionResult.PASS;
		}
		if (ready && level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
			harden(server, serverPlayer, hit.getBlockPos(), liquid, stack);
		}
		return InteractionResult.CONSUME;
	}

	/** Water with air above becomes ice, a lava source with air above obsidian, as far as the charge from {@code centre}. */
	private static void harden(ServerLevel level, ServerPlayer player, BlockPos centre, Block liquid, ItemStack stack) {
		int radius = charge(stack);
		BlockState hard = (liquid == Blocks.WATER ? Blocks.ICE : Blocks.OBSIDIAN).defaultBlockState();
		for (int x = -radius; x <= radius; x++) {
			for (int y = -radius; y <= radius; y++) {
				for (int z = -radius; z <= radius; z++) {
					BlockPos pos = centre.offset(x, y, z);
					BlockState state = level.getBlockState(pos);
					if (state.is(liquid) && (liquid == Blocks.WATER || state.getFluidState().isSource())
							&& level.getBlockState(pos.above()).isAir() && mayChange(level, player, pos, Direction.UP, stack)) {
						level.setBlockAndUpdate(pos, hard);
						smoke(level, pos);
					}
				}
			}
		}
	}

	private static int charge(ItemStack stack) {
		return Math.min(ChargeRule.level(stack), StoneAreaRule.MAX_CHARGE);
	}

	/** Whether the stone may be used now; if so, the next use waits {@link #COOLDOWN} ticks. */
	private static boolean startCooldown(ItemStack stack, ServerLevel level) {
		if (coolingDown(stack, level)) {
			return false;
		}
		stack.set(Ee2Stone.READY, level.getGameTime() + COOLDOWN);
		return true;
	}

	/** A time further away than one cooldown comes from another world, and does not count. */
	private static boolean coolingDown(ItemStack stack, ServerLevel level) {
		Long ready = stack.get(Ee2Stone.READY);
		return ready != null && level.getGameTime() < ready && ready - level.getGameTime() <= COOLDOWN;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (stack.has(Ee2Stone.READY) && !coolingDown(stack, level)) {
			stack.remove(Ee2Stone.READY);
		}
		if (owner instanceof ServerPlayer player) {
			Ee2Power.play(level, player, ChargeRule.tickStack(stack, maxCharge()));
		}
	}

	/** Spawn protection, the world border and adventure mode. */
	private static boolean mayChange(ServerLevel level, ServerPlayer player, BlockPos pos, Direction side, ItemStack stack) {
		return level.mayInteract(player, pos) && player.mayUseItemAt(pos, side, stack);
	}

	private static void playTransmute(ServerLevel level, ServerPlayer player) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), Ee2Sounds.TRANSMUTE, SoundSource.PLAYERS, 0.6F, 1.0F);
	}

	private static void setQuietly(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	private static void smoke(ServerLevel level, BlockPos pos) {
		if (level.getRandom().nextInt(SMOKE_CHANCE) == 0) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX(), pos.getY() + 1, pos.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	private static String id(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
	}

	private static Block block(String id) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
	}

	/** Crafting gives back a new stone, as the original: the charge and the mode are lost. */
	@Override
	public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
		return new ItemStackTemplate(this);
	}

	/** Whether two stones differ at most in {@link #WORK}. */
	private static boolean sameButForItsWork(ItemStack before, ItemStack after) {
		return ItemStack.matches(withoutItsWork(before), withoutItsWork(after));
	}

	/** Not {@code matchesIgnoringComponents}: the game says no there when one of the stacks lacks an ignored component. */
	private static ItemStack withoutItsWork(ItemStack stack) {
		ItemStack bare = stack.copy();
		WORK.forEach(bare::remove);
		return bare;
	}

	/** A stone in the hand does not bob while it charges or cools down. */
	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
		return !sameButForItsWork(before, after);
	}

	/** Nor does that interrupt the digging. */
	@Override
	public boolean allowContinuingBlockBreaking(Player player, ItemStack before, ItemStack after) {
		return sameButForItsWork(before, after);
	}

	/** The bar shows the charge, empty on a stone without any. */
	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(fill(stack) * Item.MAX_BAR_WIDTH);
	}

	/** The durability bar's colours: green full, red empty. */
	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(fill(stack) / 3.0F, 1.0F, 1.0F);
	}

	private float fill(ItemStack stack) {
		return Math.min(ChargeRule.fill(ChargeRule.state(stack), maxCharge()), 1.0F);
	}
}

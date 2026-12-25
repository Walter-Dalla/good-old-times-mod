package com.goodoldtimes.ee2.device;

import java.util.HashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2KeyItem;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.power.FuelMeter;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * A divining rod ({@code docs/modpack/equivalent-exchange-2-dispositivos.md}, Varas de adivinhação): tells the average
 * EMC of the column behind the clicked face and, from the medium one on, the best values.
 */
public class DiviningRodItem extends Item implements Ee2KeyItem {
	private static final String TEXT = "message.good-old-times.ee2.divining.";
	private static final String[] RANGES = {"short", "mid", "long"};
	/** The column is this wide across the face. */
	private static final int WIDTH = 3;

	private final int kind;

	/** @param kind one of {@link DiviningRule}'s */
	public DiviningRodItem(Item.Properties properties, int kind) {
		super(properties);
		this.kind = kind;
	}

	/** Tells the range, also on the low rod, which has only one. */
	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		int range = DiviningRule.nextRange(kind, range(stack));
		if (range == 0) {
			stack.remove(Ee2Components.MODE);
		} else {
			stack.set(Ee2Components.MODE, range);
		}
		player.sendSystemMessage(Component.translatable(TEXT + "range." + RANGES[range], DiviningRule.depth(range), WIDTH, WIDTH));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player) || coolingDown(stack, level)) {
			return InteractionResult.CONSUME;
		}
		int range = range(stack);
		PowerPayer.setFuel(stack, FuelMeter.divine(PowerPayer.fuel(stack), DiviningRule.cost(range), () -> PowerPayer.buyReagent(player)));
		Face face = Face.values()[context.getClickedFace().get3DDataValue()];
		tell(player, read(level, Shape.rod(AreaBinding.cell(context.getClickedPos()), face, DiviningRule.depth(range))));
		stack.set(Ee2Stone.READY, level.getGameTime() + DiviningRule.cooldown(kind));
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (stack.has(Ee2Stone.READY) && !coolingDown(stack, level)) {
			stack.remove(Ee2Stone.READY);
		}
	}

	/** Reads the blocks of the shape that are loaded. */
	public static DiviningRule.Reading read(ServerLevel level, Shape shape) {
		DiviningRule.Reading reading = new DiviningRule.Reading();
		Map<Block, Integer> smelted = new HashMap<>();
		shape.walk((cell, first) -> {
			BlockPos pos = AreaBinding.pos(cell);
			if (level.hasChunkAt(pos)) {
				add(reading, level, pos, smelted);
			}
			return true;
		});
		return reading;
	}

	private void tell(ServerPlayer player, DiviningRule.Reading reading) {
		player.sendSystemMessage(Component.translatable(TEXT + "average", reading.average()));
		if (kind == DiviningRule.MEDIUM) {
			player.sendSystemMessage(Component.translatable(TEXT + "best", reading.best()));
		} else if (kind == DiviningRule.HIGH) {
			player.sendSystemMessage(Component.translatable(TEXT + "best_three", reading.best(), reading.second(), reading.third()));
		}
	}

	/**
	 * Adds the block's own value; without one, that of what it drops ({@link DivinedDropRule} first); without one, that
	 * of what it is smelted into. The drop is drawn once to see whether it has a value and again for the value, as in
	 * the original, so the value may be 0.
	 */
	private static void add(DiviningRule.Reading reading, ServerLevel level, BlockPos pos, Map<Block, Integer> smelted) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return;
		}
		int known = known(level, state);
		if (known != DivinedDropRule.ASK_THE_GAME) {
			if (known > 0) {
				reading.add(known(level, state));
			}
			return;
		}
		int own = BlockValue.of(state.getBlock());
		if (own > 0) {
			reading.add(own);
		} else if (dropped(level, pos, state) > 0) {
			reading.add(dropped(level, pos, state));
		} else {
			int value = smelted.computeIfAbsent(state.getBlock(), block -> smelted(level, block));
			if (value > 0) {
				reading.add(value);
			}
		}
	}

	private static int known(ServerLevel level, BlockState state) {
		Block block = state.getBlock();
		return DivinedDropRule.value(BuiltInRegistries.BLOCK.getKey(block).toString(), name -> property(state, name), emc(block), emc(Items.INK_SAC),
				emc(block == Blocks.BROWN_MUSHROOM_BLOCK ? Items.BROWN_MUSHROOM : Items.RED_MUSHROOM), level.getRandom()::nextInt);
	}

	private static int dropped(ServerLevel level, BlockPos pos, BlockState state) {
		int value = 0;
		for (ItemStack drop : Block.getDrops(state, level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY)) {
			value += Ee2Emc.of(drop) * drop.getCount();
		}
		return value;
	}

	private static int smelted(ServerLevel level, Block block) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(block));
		return input.isEmpty() ? 0 : level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level)
				.map(recipe -> Ee2Emc.of(recipe.value().assemble(input))).orElse(0);
	}

	private static int emc(ItemLike item) {
		return Ee2Emc.of(new ItemStack(item));
	}

	/** The name of the value of a property; empty for one the block does not have. */
	private static String property(BlockState state, String name) {
		Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
		return property == null ? "" : valueName(state, property);
	}

	private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
		return property.getName(state.getValue(property));
	}

	private int range(ItemStack stack) {
		return Math.min(stack.getOrDefault(Ee2Components.MODE, 0), kind);
	}

	/** A time further away than one wait comes from another world, and does not count. */
	private boolean coolingDown(ItemStack stack, ServerLevel level) {
		Long ready = stack.get(Ee2Stone.READY);
		return ready != null && level.getGameTime() < ready && ready - level.getGameTime() <= DiviningRule.cooldown(kind);
	}
}

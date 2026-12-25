package com.goodoldtimes.ee2;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.machine.MachineSlots;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the machines of Equivalent Exchange 2. */
public final class Ee2Machines {
	/** Hardness 3.5 (BlockEEChest.java:64-73), no blast resistance of its own, light 10 (TileCondenser.java:895-897). */
	public static final CondenserBlock ENERGY_CONDENSER = CoreBlocks.register("energy_condenser", CondenserBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.requiresCorrectToolForDrops()
					.strength(3.5F, 0.0F)
					.lightLevel(state -> 10)
					.noOcclusion()
					.isRedstoneConductor((state, level, pos) -> false)
					.isSuffocating((state, level, pos) -> false)
					.isViewBlocking((state, level, pos, box) -> false),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem ENERGY_CONDENSER_ITEM = CoreItems.register("energy_condenser",
			properties -> new BlockItem(ENERGY_CONDENSER, properties), new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockEntityType<CondenserBlockEntity> ENERGY_CONDENSER_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("energy_condenser"),
			FabricBlockEntityTypeBuilder.create(CondenserBlockEntity::new, ENERGY_CONDENSER).build());
	public static final MenuType<CondenserMenu> CONDENSER_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("ee2_condenser"), new MenuType<>(CondenserMenu::new, FeatureFlags.VANILLA_SET));

	private Ee2Machines() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, ENERGY_CONDENSER_ITEM);
	}

	/**
	 * The slots of a block entity as the rules of the machines work on them. It writes past the container, so that no
	 * stack is cut to the size of a slot, and only remembers that something changed.
	 */
	abstract static class StackSlots implements MachineSlots<ItemStack> {
		private final Supplier<NonNullList<ItemStack>> items;
		private boolean changed;

		StackSlots(Supplier<NonNullList<ItemStack>> items) {
			this.items = items;
		}

		/** Whether a slot was written since the last call. */
		boolean takeChanged() {
			boolean was = changed;
			changed = false;
			return was;
		}

		@Override
		public @Nullable ItemStack get(int slot) {
			ItemStack stack = items.get().get(slot);
			return stack.isEmpty() ? null : stack;
		}

		@Override
		public void set(int slot, @Nullable ItemStack stack) {
			items.get().set(slot, stack == null ? ItemStack.EMPTY : stack);
			changed = true;
		}

		@Override
		public int count(ItemStack stack) {
			return stack.getCount();
		}

		@Override
		public int maxCount(ItemStack stack) {
			return Math.min(64, stack.getMaxStackSize());
		}

		@Override
		public ItemStack withCount(ItemStack stack, int count) {
			return stack.copyWithCount(count);
		}

		@Override
		public boolean same(ItemStack one, ItemStack other) {
			return ItemStack.isSameItemSameComponents(one, other);
		}
	}
}

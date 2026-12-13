package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.factory.MachineOutput;
import com.goodoldtimes.buildcraft.silicon.AssemblyRule;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The assembly table in the world: ties an {@link AssemblyRule} to its {@link #SLOTS} slots and to
 * the {@code good-old-times:assembly} recipes of the server. Lasers hand it MJ through
 * {@link #receiveLaserEnergy}; the rule ticks on the server, and each finished result goes to a
 * neighbouring inventory, else into a pipe, else drops at the table's centre, 0.7 high
 * ({@link MachineOutput}). Every face exposes the 12 slots to pipes.
 * <p>
 * The potential outputs are the recipes the slots allow, ordered by recipe id so that the server
 * and the screen agree on each index ({@link #toggle}).
 * <p>
 * Saves the slots ({@code Items}), {@code energyStored}, {@code planned} (recipe ids, in plan
 * order) and {@code recipe} (the current one, absent when none). The update tag carries
 * {@code planned}, {@code recipe} and {@code potential} (each a {@code recipe} id and its
 * {@code result} stack), sent whenever one of them changes.
 */
public class AssemblyTableBlockEntity extends BaseContainerBlockEntity implements ExtendedMenuProvider<BlockPos> {
	/** Slots of the table. */
	public static final int SLOTS = 12;
	/** A finished result dropped in the world starts this high above the table's base. */
	public static final double DROP_HEIGHT = 0.7;
	private static final String ENERGY_TAG = "energyStored";
	private static final String PLANNED_TAG = "planned";
	private static final String RECIPE_TAG = "recipe";
	private static final String POTENTIAL_TAG = "potential";

	/** One potential output as the screen shows it: the recipe and a stack of its result. */
	public record Potential(ResourceKey<Recipe<?>> recipe, ItemStack result) {
		static final Codec<Potential> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Recipe.KEY_CODEC.fieldOf("recipe").forGetter(Potential::recipe),
				ItemStack.OPTIONAL_CODEC.fieldOf("result").forGetter(Potential::result))
				.apply(instance, Potential::new));
	}

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private final AssemblyRule<Item, ResourceKey<Recipe<?>>> rule = new AssemblyRule<>(this::spec);
	private final AssemblyRule.Slots<Item> slots = new TableSlots();
	private List<Potential> potential = List.of();
	/** Server side: the kinds the potential outputs were last worked out for, and what was last sent and saved. */
	private int potentialKinds;
	private boolean potentialKnown;
	private int syncedState;
	private int savedState;

	public AssemblyTableBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftSilicon.ASSEMBLY_TABLE_BLOCK_ENTITY, pos, state);
		this.syncedState = syncState();
		this.savedState = savedState();
	}

	/** Hands {@code energy} MJ to the table; a laser calls it each tick it fires at the table. */
	public void receiveLaserEnergy(float energy) {
		rule.receiveLaserEnergy(energy);
		setChanged();
	}

	/** Whether a recipe is being assembled: lasers only fire at a table that has one. */
	public boolean hasCurrentRecipe() {
		return rule.current() != null;
	}

	/** The recipe being assembled, or {@code null}; on the client, as last synced. */
	public @Nullable ResourceKey<Recipe<?>> currentRecipe() {
		return rule.current();
	}

	/** Whether {@code recipe} is planned; on the client, as last synced. */
	public boolean isPlanned(ResourceKey<Recipe<?>> recipe) {
		return rule.isPlanned(recipe);
	}

	/** The planned recipes in plan order; on the client, as last synced. */
	public List<ResourceKey<Recipe<?>>> plannedRecipes() {
		return rule.planned();
	}

	/** The recipes the slots allow, ordered by recipe id; on the client, as last synced. */
	public List<Potential> potentialOutputs() {
		return potential;
	}

	/** {@code ratio} scaled by the stored energy over the current recipe's (server side); 0 with no recipe. */
	public float completionRatio(float ratio) {
		return rule.completionRatio(ratio);
	}

	/** MJ handed over and not spent yet (server side). */
	public float energyStored() {
		return rule.energyStored();
	}

	/**
	 * Plans the potential output at {@code index}, or cancels it when it is planned (server side).
	 *
	 * @return whether {@code index} named a potential output
	 */
	public boolean toggle(int index) {
		refreshPotential();
		if (index < 0 || index >= potential.size()) {
			return false;
		}
		ResourceKey<Recipe<?>> recipe = potential.get(index).recipe();
		if (rule.isPlanned(recipe)) {
			rule.cancelPlanOutput(recipe);
		} else {
			rule.planOutput(recipe);
		}
		setChanged();
		syncIfChanged();
		return true;
	}

	/** Server ticker: one tick of the rule, then saving and syncing what changed. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, AssemblyTableBlockEntity table) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		table.rule.tick(table.slots, recipe -> table.deliver(server, recipe));
		table.refreshPotential();
		int saved = table.savedState();
		if (saved != table.savedState) {
			table.savedState = saved;
			table.setChanged();
		}
		table.syncIfChanged();
	}

	/** The spec of a recipe id among the server's assembly recipes; null on the client or for any other id. */
	private AssemblyRule.@Nullable Spec<Item> spec(ResourceKey<Recipe<?>> key) {
		AssemblyRecipe recipe = recipe(key);
		return recipe == null ? null : recipe.spec();
	}

	private @Nullable AssemblyRecipe recipe(ResourceKey<Recipe<?>> key) {
		if (!(level instanceof ServerLevel server)) {
			return null;
		}
		return server.recipeAccess().byKey(key)
				.map(RecipeHolder::value)
				.filter(AssemblyRecipe.class::isInstance)
				.map(AssemblyRecipe.class::cast)
				.orElse(null);
	}

	/** Sends the result of a finished recipe out. */
	private void deliver(ServerLevel server, ResourceKey<Recipe<?>> key) {
		AssemblyRecipe recipe = recipe(key);
		if (recipe != null) {
			deliver(server, recipe.result().create());
		}
	}

	/**
	 * Sends {@code result} out as a finished result: what fits into neighbouring inventories, else
	 * into a pipe, and only what is left drops above the table's centre, {@link #DROP_HEIGHT} high.
	 * Public for the gametests, which hand it any stack.
	 */
	public void deliver(ServerLevel server, ItemStack result) {
		MachineOutput.Site<ItemStack> around = FactoryMachine.site(server, worldPosition);
		FactoryMachine.output(server).deliver(new MachineOutput.Site<>() {
			@Override
			public boolean inventoryAccepts(int side, ItemStack stack) {
				return around.inventoryAccepts(side, stack);
			}

			@Override
			public ItemStack insertIntoInventory(int side, ItemStack stack) {
				return around.insertIntoInventory(side, stack);
			}

			@Override
			public boolean pipeAccepts(int side, ItemStack stack) {
				return around.pipeAccepts(side, stack);
			}

			@Override
			public void sendIntoPipe(int side, ItemStack stack) {
				around.sendIntoPipe(side, stack);
			}

			@Override
			public void toss(ItemStack stack) {
				server.addFreshEntity(new ItemEntity(server, worldPosition.getX() + 0.5, worldPosition.getY() + DROP_HEIGHT,
						worldPosition.getZ() + 0.5, stack.copy()));
			}
		}, result);
	}

	/** Works the potential outputs out again when the kinds in the slots changed (server side). */
	private void refreshPotential() {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		int kinds = kindsDigest();
		if (potentialKnown && kinds == potentialKinds) {
			return;
		}
		potentialKnown = true;
		potentialKinds = kinds;
		List<RecipeHolder<?>> all = new ArrayList<>();
		for (RecipeHolder<?> holder : server.recipeAccess().getRecipes()) {
			if (holder.value() instanceof AssemblyRecipe) {
				all.add(holder);
			}
		}
		all.sort(Comparator.comparing(holder -> holder.id().identifier().toString()));
		List<ResourceKey<Recipe<?>>> keys = new ArrayList<>();
		all.forEach(holder -> keys.add(holder.id()));
		List<Potential> fresh = new ArrayList<>();
		for (ResourceKey<Recipe<?>> key : rule.potentialOutputs(keys, slots)) {
			AssemblyRecipe recipe = recipe(key);
			if (recipe != null) {
				fresh.add(new Potential(key, recipe.result().create()));
			}
		}
		potential = List.copyOf(fresh);
	}

	private int kindsDigest() {
		Object[] kinds = new Object[SLOTS];
		for (int i = 0; i < SLOTS; i++) {
			kinds[i] = slots.kind(i);
		}
		return Arrays.hashCode(kinds);
	}

	private void syncIfChanged() {
		int synced = syncState();
		if (synced != syncedState && level != null) {
			syncedState = synced;
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** A digest of what the client is sent. */
	private int syncState() {
		List<ResourceKey<Recipe<?>>> potentialKeys = new ArrayList<>();
		potential.forEach(entry -> potentialKeys.add(entry.recipe()));
		return Objects.hash(rule.planned(), rule.current(), potentialKeys);
	}

	/** A digest of what is saved by the rule, to mark the block changed only when it moved. */
	private int savedState() {
		return Objects.hash(rule.planned(), rule.current(), rule.energyStored());
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		super.setItem(slot, stack);
		if (level instanceof ServerLevel) {
			rule.slotSet(slots);
		}
	}

	/**
	 * The slots vanish with the table, as in BuildCraft 3.1.5, whose table had no removal hook: the
	 * vanilla container drop is skipped.
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + BuildCraftSilicon.ASSEMBLY_TABLE_ID);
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
		return AssemblyTableMenu.server(containerId, inventory, this);
	}

	/** The screen finds the table by its position. */
	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return worldPosition;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		List<ResourceKey<Recipe<?>>> planned = new ArrayList<>();
		input.list(PLANNED_TAG, Recipe.KEY_CODEC).ifPresent(list -> list.forEach(planned::add));
		rule.load(input.getFloatOr(ENERGY_TAG, 0.0F), planned, input.read(RECIPE_TAG, Recipe.KEY_CODEC).orElse(null));
		// Only the update tag carries the potential outputs; the server works them out again.
		input.list(POTENTIAL_TAG, Potential.CODEC).ifPresent(list -> {
			List<Potential> read = new ArrayList<>();
			list.forEach(read::add);
			potential = List.copyOf(read);
		});
		potentialKnown = false;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putFloat(ENERGY_TAG, rule.energyStored());
		writePlan(output);
	}

	private void writePlan(ValueOutput output) {
		ValueOutput.TypedOutputList<ResourceKey<Recipe<?>>> planned = output.list(PLANNED_TAG, Recipe.KEY_CODEC);
		rule.planned().forEach(planned::add);
		ResourceKey<Recipe<?>> current = rule.current();
		if (current != null) {
			output.store(RECIPE_TAG, Recipe.KEY_CODEC, current);
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The plan, the current recipe and the potential outputs only. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			writePlan(output);
			ValueOutput.TypedOutputList<Potential> list = output.list(POTENTIAL_TAG, Potential.CODEC);
			potential.forEach(list::add);
			return output.buildResult();
		}
	}

	/** The slots as the rule sees them: the item of each, taken out one at a time. */
	private final class TableSlots implements AssemblyRule.Slots<Item> {
		@Override
		public int size() {
			return SLOTS;
		}

		@Override
		public @Nullable Item kind(int slot) {
			ItemStack stack = items.get(slot);
			return stack.isEmpty() ? null : stack.getItem();
		}

		@Override
		public void removeOne(int slot) {
			removeItem(slot, 1);
		}
	}
}

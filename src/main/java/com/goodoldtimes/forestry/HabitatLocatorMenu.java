package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.apiculture.ClimateRule;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.HabitatRule;
import com.goodoldtimes.forestry.apiculture.HabitatRule.Place;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * The habitat locator's screen. A bee put in {@link #SPECIMEN} costs one honey, analyzed or not, moves to
 * {@link #READ} and lights the habitats she can live in. The locator keeps the nearest of them as its target: it
 * searches when the honey is spent, since a disconnection saves the player before it closes the screen, and again when
 * the screen closes, from where the player is then.
 */
public final class HabitatLocatorMenu extends HoneyToolMenu {
	private static final int SLOTS_X = 152;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 102;

	/** One bit for each lit icon of {@link HabitatRule}. */
	private final DataSlot lit = addDataSlot(DataSlot.standalone());
	private final Player player;
	/** The genes of the last bee read while the screen is open. */
	private @Nullable Genome genome;

	private HabitatLocatorMenu(int containerId, Inventory inventory, InteractionHand hand) {
		super(ForestryApiary.HABITAT_LOCATOR_MENU, containerId, inventory, hand, 1, SLOTS_X, INVENTORY_X, INVENTORY_Y);
		player = inventory.player;
	}

	private HabitatLocatorMenu(int containerId, Inventory inventory) {
		super(ForestryApiary.HABITAT_LOCATOR_MENU, containerId, inventory, ForestryApiary.HABITAT_LOCATOR, 1, SLOTS_X, INVENTORY_X, INVENTORY_Y);
		player = inventory.player;
	}

	/** Server side: the screen over the locator in {@code hand}. */
	public static HabitatLocatorMenu server(int containerId, Inventory inventory, InteractionHand hand) {
		return new HabitatLocatorMenu(containerId, inventory, hand);
	}

	/** Client side: built by the menu type. */
	public static HabitatLocatorMenu client(int containerId, Inventory inventory) {
		return new HabitatLocatorMenu(containerId, inventory);
	}

	@Override
	protected void read() {
		BeeData bee = bee(SPECIMEN);
		if (bee == null || getSlot(READ).hasItem() || !spendHoney()) {
			return;
		}
		moveSpecimen();
		genome = bee.genome();
		lit.set(habitats(player.level(), genome));
		search();
	}

	/** Whether the icon is lit: the bee read can live in one of its biomes. */
	public boolean lit(int icon) {
		return (lit.get() >> icon & 1) != 0;
	}

	private static int habitats(Level level, Genome genome) {
		int habitats = 0;
		for (Holder.Reference<Biome> biome : level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
			int icon = HabitatRule.icon(biome.key().identifier().toString());
			if (icon >= 0 && accepts(genome, biome)) {
				habitats |= 1 << icon;
			}
		}
		return habitats;
	}

	private static boolean accepts(Genome genome, Holder<Biome> biome) {
		return ClimateRule.accepts(genome, ForestryBees.levelOf(ForestryBees.TEMPERATURE, biome),
				ForestryBees.levelOf(ForestryBees.HUMIDITY, biome));
	}

	/** Searches again from where the player closes the screen. With no bee read, the locator keeps the target it had. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		search();
		genome = null;
	}

	/** Sets the target for the last bee read; nothing without one. */
	private void search() {
		ItemStack tool = tool();
		if (tool != null && genome != null) {
			tool.set(ForestryApiary.HABITAT_TARGET, find(player.level(), player.blockPosition(), genome));
		}
	}

	/**
	 * The nearest place the bee can live in, at the height of the player; null when there is none. A place in a chunk
	 * that is not loaded is answered by the world generator's noise, so nothing is loaded or generated; the biome is
	 * that of the top of the world, where no cave biome is.
	 */
	private static @Nullable GlobalPos find(Level level, BlockPos from, Genome genome) {
		int top = level.getMaxY();
		return HabitatRule.search(new Place(from.getX(), from.getZ()),
				place -> accepts(genome, level.getBiome(place.x(), top, place.z())),
				place -> {
					Holder<Biome> biome = level.getBiome(place.x(), top, place.z());
					return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH);
				},
				place -> level.hasChunkAt(new BlockPos(place.x(), top, place.z())))
				.map(place -> GlobalPos.of(level.dimension(), new BlockPos(place.x(), from.getY(), place.z()))).orElse(null);
	}
}

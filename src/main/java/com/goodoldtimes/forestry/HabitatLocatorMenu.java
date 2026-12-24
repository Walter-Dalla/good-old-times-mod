package com.goodoldtimes.forestry;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.apiculture.ClimateRule;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.HabitatRule;
import com.goodoldtimes.forestry.apiculture.HabitatRule.Place;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;

/**
 * The habitat locator's screen. A bee put in {@link #SPECIMEN} costs one honey, analyzed or not, moves to
 * {@link #READ} and lights the habitats she can live in. When the screen closes, the locator searches for the nearest
 * of them and keeps it as its target.
 */
public final class HabitatLocatorMenu extends HoneyToolMenu {
	private static final int SLOTS_X = 152;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 102;

	/** One bit for each lit icon of {@link HabitatRule}. */
	private final DataSlot lit = addDataSlot(DataSlot.standalone());
	/** Null on the client. */
	private final @Nullable ServerLevel level;
	/** The genes of the last bee read while the screen is open. */
	private @Nullable Genome genome;

	private HabitatLocatorMenu(int containerId, Inventory inventory, InteractionHand hand, ServerLevel level) {
		super(ForestryApiary.HABITAT_LOCATOR_MENU, containerId, inventory, hand, 1, SLOTS_X, INVENTORY_X, INVENTORY_Y);
		this.level = level;
	}

	private HabitatLocatorMenu(int containerId, Inventory inventory) {
		super(ForestryApiary.HABITAT_LOCATOR_MENU, containerId, inventory, ForestryApiary.HABITAT_LOCATOR, 1, SLOTS_X, INVENTORY_X, INVENTORY_Y);
		level = null;
	}

	/** Server side: the screen over the locator in {@code hand}. */
	public static HabitatLocatorMenu server(int containerId, Inventory inventory, InteractionHand hand, ServerLevel level) {
		return new HabitatLocatorMenu(containerId, inventory, hand, level);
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
		lit.set(habitats(level, genome));
	}

	/** Whether the icon is lit: the bee read can live in one of its biomes. */
	public boolean lit(int icon) {
		return (lit.get() >> icon & 1) != 0;
	}

	private static int habitats(ServerLevel level, Genome genome) {
		int habitats = 0;
		for (Holder.Reference<Biome> biome : level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
			int icon = HabitatRule.icon(biome.key().identifier().getPath());
			if (icon >= 0 && accepts(genome, biome)) {
				habitats |= 1 << icon;
			}
		}
		return habitats;
	}

	private static boolean accepts(Genome genome, Holder<Biome> biome) {
		return ClimateRule.accepts(genome, climate(ForestryBees.TEMPERATURE, biome), climate(ForestryBees.HUMIDITY, biome));
	}

	/** The level whose tag holds the biome, or null when none does. */
	private static <E extends Enum<E>> @Nullable E climate(Map<E, TagKey<Biome>> levels, Holder<Biome> biome) {
		for (Map.Entry<E, TagKey<Biome>> level : levels.entrySet()) {
			if (biome.is(level.getValue())) {
				return level.getKey();
			}
		}
		return null;
	}

	/** With no bee read, the locator keeps the target it had. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		ItemStack tool = tool();
		if (tool == null || level == null || genome == null) {
			return;
		}
		tool.set(ForestryApiary.HABITAT_TARGET, find(level, player.blockPosition(), genome));
		genome = null;
	}

	/**
	 * The nearest place the bee can live in, at the height of the player; null when there is none. A place in a chunk
	 * that is not loaded is answered by the world generator's noise, so nothing is loaded or generated; the biome is
	 * that of the top of the world, where no cave biome is.
	 */
	private static @Nullable GlobalPos find(ServerLevel level, BlockPos from, Genome genome) {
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

package com.goodoldtimes.forestry;

import java.util.function.Consumer;

import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A queen, a princess or a drone. Which bee it is, and so its name, glint and tooltip, comes from its
 * {@link ForestryBees#BEE} component; a stack without one is a bee of unknown species.
 */
public final class BeeItem extends Item {
	private static final String LANG = "bee.good-old-times.";
	private static final int OPAQUE = 0xFF000000;
	private static final int WHITE = 0xFFFFFF;

	public BeeItem(Properties properties) {
		super(properties);
	}

	/** The painted body the stack shows; the plain one if it holds no bee. */
	public static BeeData.Look look(ItemStack stack) {
		BeeData bee = stack.get(ForestryBees.BEE);
		return bee == null ? BeeData.Look.PLAIN : bee.look();
	}

	/** The opaque colour of the stack's outline: the primary one of the species, white if it holds no bee. */
	public static int colour(ItemStack stack) {
		BeeData bee = stack.get(ForestryBees.BEE);
		return OPAQUE | (bee == null ? WHITE : bee.species().primaryColour());
	}

	/** The species, then the kind of bee; each language sets the order. */
	@Override
	public Component getName(ItemStack stack) {
		BeeData bee = stack.get(ForestryBees.BEE);
		Component species = bee == null ? Component.translatable(LANG + "unknown") : species(bee.genome().species());
		return Component.translatable(LANG + "name", species, Component.translatable(getDescriptionId()));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		BeeData bee = stack.get(ForestryBees.BEE);
		return bee != null && bee.species().glint() || super.isFoil(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		BeeData bee = stack.get(ForestryBees.BEE);
		if (bee == null || !bee.analyzed()) {
			line(lines, "unknown_genome");
			return;
		}
		Genome genome = bee.genome();
		BeeTables.Species species = bee.species();
		if (!species.id().equals(genome.inactive(Gene.SPECIES))) {
			line(lines, "hybrid", species(species.id()), species(genome.inactive(Gene.SPECIES)));
		}
		line(lines, "speed", active(genome, Gene.SPEED));
		line(lines, "lifespan", active(genome, Gene.LIFESPAN));
		line(lines, "temperature", Component.translatable(LANG + "temperature." + species.temperature()),
				active(genome, Gene.TEMPERATURE_TOLERANCE));
		line(lines, "humidity", Component.translatable(LANG + "humidity." + species.humidity()), active(genome, Gene.HUMIDITY_TOLERANCE));
		line(lines, "flowers", active(genome, Gene.FLOWER_PROVIDER));
	}

	private static void line(Consumer<Component> lines, String key, Object... values) {
		lines.accept(Component.translatable(LANG + "tooltip." + key, values).withStyle(ChatFormatting.GRAY));
	}

	private static Component species(String id) {
		return Component.translatable(LANG + "species." + id);
	}

	/** The name of the allele that counts. */
	private static Component active(Genome genome, Gene gene) {
		return Component.translatable(LANG + "allele." + genome.active(gene));
	}
}

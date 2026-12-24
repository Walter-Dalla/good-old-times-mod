package com.goodoldtimes.client.forestry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.BeealyzerGeometry.Combination;
import com.goodoldtimes.client.forestry.BeealyzerGeometry.Point;
import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Part;
import com.goodoldtimes.forestry.BeealyzerMenu;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BeeTables.Allele;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.BeeTables.Territory;
import com.goodoldtimes.forestry.apiculture.BeeTables.Tolerance;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The beealyzer's screen: on the dark display, how to use it, or the page of the bee read ({@link BeealyzerMenu#page}):
 * her traits, the climate she lives in, what she makes, and the mutations her species take part in. Of a gene it shows
 * the active allele, then the inactive one, red when dominant and blue when recessive.
 */
public class BeealyzerScreen extends AbstractContainerScreen<BeealyzerMenu> {
	/** What the screen writes; the short names of what does not fit a column are under {@code short.}. */
	static final String KEY = "gui.good-old-times.beealyzer.";
	private static final String BEE = "bee.good-old-times.";
	private static final Identifier SHEET = GoodOldTimes.id("textures/gui/container/forestry_factory/beealyzer.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int LABEL = 0xFFABABAB;
	private static final int DOMINANT = 0xFFEC3661;
	private static final int RECESSIVE = 0xFF3687EC;

	/** The pure drones that stand for the species of the mutations. */
	private final Map<String, ItemStack> drones = new HashMap<>();

	public BeealyzerScreen(BeealyzerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, BeealyzerGeometry.WIDTH, BeealyzerGeometry.HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, SHEET, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	/** Everything on the display; the origin is the corner of the panel. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		BeealyzerMenu.Page page = menu.page();
		if (page == null) {
			overview(graphics);
			return;
		}
		Genome genome = page.bee().genome();
		switch (page.number()) {
			case 1 -> traits(graphics, genome);
			case 2 -> climate(graphics, genome);
			case 3 -> products(graphics, genome);
			default -> mutations(graphics, genome);
		}
	}

	private void overview(GuiGraphicsExtractor graphics) {
		label(graphics, "title", 60, 18, WHITE);
		label(graphics, "help_1", BeealyzerGeometry.LABEL_X, 42, WHITE);
		label(graphics, "help_2", BeealyzerGeometry.LABEL_X, 54, WHITE);
		label(graphics, "pages", BeealyzerGeometry.LABEL_X, 78, WHITE);
		for (int page = 1; page <= BeealyzerMenu.PAGES; page++) {
			label(graphics, "page_" + page, BeealyzerGeometry.LABEL_X, 78 + 12 * page, WHITE);
		}
	}

	/** Page I. */
	private void traits(GuiGraphicsExtractor graphics, Genome genome) {
		columns(graphics, "species", "lifespan", "speed", "flowers", "fertility", "area", "effect");
		for (boolean active : new boolean[] {true, false}) {
			Species species = species(genome, active);
			value(graphics, active, 1, name("species." + species.id()), species.dominant());
			named(graphics, genome, Gene.LIFESPAN, active, 2);
			named(graphics, genome, Gene.SPEED, active, 3);
			named(graphics, genome, Gene.FLOWER_PROVIDER, active, 4);
			Allele fertility = allele(genome, Gene.FERTILITY, active);
			value(graphics, active, 5, fertility.value() + " x", fertility.dominant());
			blit(graphics, BeealyzerGeometry.drone(columnX(active), BeealyzerGeometry.rowY(5)));
			Allele territory = allele(genome, Gene.TERRITORY, active);
			Territory area = (Territory) territory.value();
			value(graphics, active, 6, area.x() + "x" + area.y() + "x" + area.z(), territory.dominant());
			named(graphics, genome, Gene.EFFECT, active, 7);
		}
	}

	/** Page II. The answers of the last three rows have the colour of a recessive allele, as both alleles are. */
	private void climate(GuiGraphicsExtractor graphics, Genome genome) {
		columns(graphics, "temperature", "temperature_tolerance", "humidity", "humidity_tolerance", "nocturnal", "rain", "cave");
		for (boolean active : new boolean[] {true, false}) {
			Species species = species(genome, active);
			value(graphics, active, 1, translated(BEE + "temperature." + species.temperature()), species.dominant());
			tolerance(graphics, genome, Gene.TEMPERATURE_TOLERANCE, active, 2);
			value(graphics, active, 3, translated(BEE + "humidity." + species.humidity()), species.dominant());
			tolerance(graphics, genome, Gene.HUMIDITY_TOLERANCE, active, 4);
			named(graphics, genome, Gene.NOCTURNAL, active, 5);
			named(graphics, genome, Gene.TOLERANT_FLYER, active, 6);
			named(graphics, genome, Gene.CAVE_DWELLING, active, 7);
		}
	}

	/** Page III. */
	private void products(GuiGraphicsExtractor graphics, Genome genome) {
		label(graphics, "products", BeealyzerGeometry.LABEL_X, BeealyzerGeometry.PRODUCTS_LABEL_Y, LABEL);
		label(graphics, "specialties", BeealyzerGeometry.LABEL_X, BeealyzerGeometry.SPECIALTIES_LABEL_Y, LABEL);
		items(graphics, BeealyzerGeometry.products(genome), BeealyzerGeometry.PRODUCTS_Y);
		items(graphics, species(genome, true).specialties(), BeealyzerGeometry.SPECIALTIES_Y);
	}

	private static void items(GuiGraphicsExtractor graphics, List<Product> products, int y) {
		for (int index = 0; index < products.size(); index++) {
			Point at = BeealyzerGeometry.item(index, y);
			graphics.fakeItem(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(products.get(index).item()))), at.x(), at.y());
		}
	}

	/** Page IV. */
	private void mutations(GuiGraphicsExtractor graphics, Genome genome) {
		label(graphics, "mutations", BeealyzerGeometry.LABEL_X, BeealyzerGeometry.MUTATIONS_LABEL_Y, LABEL);
		List<Combination> combinations = BeealyzerGeometry.combinations(genome, menu::knows);
		for (int index = 0; index < combinations.size(); index++) {
			Combination combination = combinations.get(index);
			Point at = BeealyzerGeometry.mutation(index);
			if (combination.known()) {
				graphics.fakeItem(drone(combination.partner()), at.x(), at.y());
				graphics.fakeItem(drone(combination.result()), at.x() + BeealyzerGeometry.RESULT_DX, at.y());
			} else {
				BeealyzerGeometry.unknown(at).forEach(part -> blit(graphics, part));
			}
			blit(graphics, BeealyzerGeometry.arrow(combination.chance(), at));
		}
	}

	private ItemStack drone(String species) {
		return drones.computeIfAbsent(species, id -> ForestryBees.stack(ForestryBees.DRONE, Genome.template(id)));
	}

	/** The headings of a page of genes and the labels of its rows. */
	private void columns(GuiGraphicsExtractor graphics, String... rows) {
		label(graphics, "active", BeealyzerGeometry.ACTIVE_X, BeealyzerGeometry.rowY(0), LABEL);
		label(graphics, "inactive", BeealyzerGeometry.INACTIVE_X, BeealyzerGeometry.rowY(0), LABEL);
		for (int row = 0; row < rows.length; row++) {
			label(graphics, rows[row], BeealyzerGeometry.LABEL_X, BeealyzerGeometry.rowY(row + 1), LABEL);
		}
	}

	private static Species species(Genome genome, boolean active) {
		return BeeTables.SPECIES.get(active ? genome.active(Gene.SPECIES) : genome.inactive(Gene.SPECIES));
	}

	private static Allele allele(Genome genome, Gene gene, boolean active) {
		return BeeTables.ALLELES.get(active ? genome.active(gene) : genome.inactive(gene));
	}

	private static int columnX(boolean active) {
		return active ? BeealyzerGeometry.ACTIVE_X : BeealyzerGeometry.INACTIVE_X;
	}

	/** The name of the allele of a gene. */
	private void named(GuiGraphicsExtractor graphics, Genome genome, Gene gene, boolean active, int row) {
		Allele allele = allele(genome, gene, active);
		value(graphics, active, row, name("allele." + allele.id()), allele.dominant());
	}

	private void tolerance(GuiGraphicsExtractor graphics, Genome genome, Gene gene, boolean active, int row) {
		Allele allele = allele(genome, gene, active);
		Tolerance tolerance = (Tolerance) allele.value();
		int x = columnX(active);
		int y = BeealyzerGeometry.rowY(row);
		blit(graphics, BeealyzerGeometry.tolerance(tolerance.direction(), x, y));
		graphics.text(font, "(" + tolerance.degree() + ")", x + BeealyzerGeometry.TOLERANCE_DEGREE_DX, y, colour(allele.dominant()), false);
	}

	private void value(GuiGraphicsExtractor graphics, boolean active, int row, String text, boolean dominant) {
		graphics.text(font, text, columnX(active), BeealyzerGeometry.rowY(row), colour(dominant), false);
	}

	private static int colour(boolean dominant) {
		return dominant ? DOMINANT : RECESSIVE;
	}

	/** The name of a species or an allele, as short as its column asks. */
	private String name(String id) {
		return BeealyzerGeometry.fitting(translated(BEE + id), Component.translatableWithFallback(KEY + "short." + id,
				translated(BEE + id)).getString(), font::width);
	}

	private static String translated(String key) {
		return Component.translatable(key).getString();
	}

	private void label(GuiGraphicsExtractor graphics, String key, int x, int y, int colour) {
		graphics.text(font, Component.translatable(KEY + key), x, y, colour, false);
	}

	private static void blit(GuiGraphicsExtractor graphics, Part part) {
		graphics.blit(GuiPipeline.TEXTURED, SHEET, part.x(), part.y(), part.u(), part.v(), part.width(), part.height(), TEXTURE_SIZE,
				TEXTURE_SIZE);
	}
}

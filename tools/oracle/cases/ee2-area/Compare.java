import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.IntStream;

import com.goodoldtimes.ee2.area.AreaAction;
import com.goodoldtimes.ee2.area.AreaAction.Kind;
import com.goodoldtimes.ee2.area.AreaAction.Target;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.AreaRule.Tool;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.area.Shape.Look;

import ee.EEBase;
import ee.EEItem;
import ee.EEMaps;
import ee.ItemCatalystStone;
import ee.ItemDarkAxe;
import ee.ItemDarkHammer;
import ee.ItemDarkPickaxe;
import ee.ItemDarkShears;
import ee.ItemDarkSpade;
import ee.ItemEECharged;
import ee.ItemHyperCatalyst;
import ee.ItemRedAxe;
import ee.ItemRedHammer;
import ee.ItemRedKatar;
import ee.ItemRedMace;
import ee.ItemRedPickaxe;
import ee.ItemRedShears;
import ee.ItemRedSpade;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.World.Count;

/**
 * Uses each matter tool and catalyst of the original and ours on equal worlds, with equal fuel, and compares, in order:
 * every cell taken with the balance after it, every purchase tried with what it gave, and at which visit it was made
 * (not in a vein, where the original counts no visits). Every charge, face and look; then worlds of the item's kinds of
 * block, a few of them hollow, whole or ending in air; then each start balance with each fuel.
 */
public class Compare {
	private static final int AIR = 0;
	private static final int BEDROCK = 7;
	private static final int FLOWING_LAVA = 10;
	private static final int GRAVEL = 13;
	private static final int LOG = 17;
	private static final int LEAVES = 18;
	private static final int REDSTONE_ORE = 73;
	private static final int LIT_REDSTONE_ORE = 74;
	private static final List<Integer> SHEARED = List.of(LEAVES, 30, 31, 32, 106);
	private static final List<Integer> SHOVELLED = List.of(2, 3, 12, GRAVEL, 60, 78, 80, 82);
	private static final List<Integer> ORES = List.of(14, 15, 16, 21, 56, REDSTONE_ORE, LIT_REDSTONE_ORE);
	/** Bedrock and the furnace too: a pickaxe is their tool, and the actions refuse them for another reason. */
	private static final List<Integer> PICKED = List.of(1, 4, BEDROCK, 14, 15, 16, 21, 49, 56, 61, 67, REDSTONE_ORE, LIT_REDSTONE_ORE, 87);

	private static final int[] TREES = {AIR, 1, LOG, LEAVES, 30, 31, 32, 106};
	private static final int[] ROCKS = {AIR, 1, 3, 4, BEDROCK, 15, 49, 54, 61, 67, LOG, 87};
	private static final int[] SOILS = {AIR, 1, 2, 3, 12, 54, 60, 78, 80, 82, 15, 61, 67};
	private static final int[] VEINS = {AIR, 1, 15, 16, REDSTONE_ORE, LIT_REDSTONE_ORE};
	private static final int[] GRAVELS = {AIR, 12, GRAVEL};
	private static final int[] TUNNELS = {AIR, 1, 3, BEDROCK, 9, FLOWING_LAVA, 11, 49, 54, 61, LEAVES, 78};

	private static final Cell CLICKED = new Cell(40, 70, -25);
	/** Where a player with the head in {@link #CLICKED} stands; the original's y is the eyes'. */
	private static final double[] PLAYER = {40.3, 70.9, -24.6};
	private static final int[] BALANCES = {-729, -1, 0, 1};

	private static final Map<String, long[]> COUNTS = new TreeMap<>();
	private static int differences;

	static {
		material(Material.STONE, 1, 4, BEDROCK, 14, 15, 16, 21, 49, 56, 61, 67, REDSTONE_ORE, LIT_REDSTONE_ORE, 87);
		material(Material.DIRT, 3, 60);
		material(Material.GRASS, 2);
		material(Material.SAND, 12, GRAVEL);
		material(Material.SNOW_LAYER, 78);
		material(Material.CLAY, 82);
		for (int id : new int[] {9, FLOWING_LAVA, 11, 30, 31, 32, 54, 80, 106}) {
			Block.of(id);
		}
		for (int id : new int[] {54, 61}) {
			Block.of(id).tileEntity = true;
		}
		for (int id : new int[] {9, FLOWING_LAVA, 11, 30, 31, 32, 54, 60, 67, 78, 106}) {
			Block.of(id).cube = false;
		}
		Block.of(BEDROCK).hardness = -1.0F;
		Block.of(9).hardness = 100.0F;
		Block.of(11).hardness = 100.0F;
		Block.of(FLOWING_LAVA).hardness = 0.0F;
		Block.of(49).hardness = 50.0F;
		Block.of(80).hardness = 10.0F;
		Block.of(31).hardness = 0.0F;
	}

	private static void material(Material material, int... ids) {
		for (int id : ids) {
			Block.of(id).material = material;
		}
	}

	/** A use of the original's item on the world. */
	private interface Original {
		void use(ItemStack tool, PlayerEntity player, World world);
	}

	/**
	 * One use.
	 *
	 * @param count how the original's visits are counted, and {@code read} how many blocks it reads before the walk
	 */
	private record Use(String name, ItemEECharged item, int charge, float pitch, float yaw, Original original, List<AreaAction> ours, int[] blocks,
			int centre, Count count, int read) {
	}

	private enum Fuel {
		COAL(new ItemStack(Item.COAL, 64, 0), new ItemStack(Item.COAL, 64, 0)),
		CHARCOAL(new ItemStack(Item.COAL, 64, 1), new ItemStack(Item.COAL, 64, 1), new ItemStack(Item.COAL, 64, 1)),
		POOR_STARS(star(20), star(20)),
		ENDS_SOON(star(70), new ItemStack(Item.REDSTONE, 1, 0), new ItemStack(Item.COAL, 2, 1)),
		NOTHING;

		private final ItemStack[] stacks;

		Fuel(ItemStack... stacks) {
			this.stacks = stacks;
		}

		private static ItemStack star(int points) {
			ItemStack star = new ItemStack(EEItem.kleinStar1);
			star.points = points;
			return star;
		}

		PlayerEntity player(Use use, World world) {
			PlayerEntity player = new PlayerEntity();
			player.world = world;
			player.x = PLAYER[0];
			player.y = PLAYER[1];
			player.z = PLAYER[2];
			player.pitch = use.pitch;
			player.yaw = use.yaw;
			for (int i = 0; i < stacks.length; i++) {
				ItemStack copy = stacks[i].getItem() == null ? new ItemStack(stacks[i].id, stacks[i].size, stacks[i].meta)
						: new ItemStack(stacks[i].getItem(), stacks[i].size, stacks[i].meta);
				copy.points = stacks[i].points;
				// Not from the first slot: an empty one comes before.
				player.inventory.items[3 + 5 * i] = copy;
			}
			return player;
		}
	}

	/** The original's block as ours sees it. The lit redstone ore is one block with the unlit one today. */
	private record Old(int id) implements Target {
		@Override
		public String block() {
			return switch (id) {
				case AIR -> "minecraft:air";
				case BEDROCK -> "minecraft:bedrock";
				case GRAVEL -> "minecraft:gravel";
				case LIT_REDSTONE_ORE -> "old:" + REDSTONE_ORE;
				default -> "old:" + id;
			};
		}

		@Override
		public boolean is(Kind kind) {
			return switch (kind) {
				case ORE -> ORES.contains(id);
				case LOG -> id == LOG;
				case LEAVES -> id == LEAVES;
				case SHEARED -> SHEARED.contains(id);
				case PICKAXE -> PICKED.contains(id);
				case SHOVEL -> SHOVELLED.contains(id);
			};
		}

		@Override
		public boolean air() {
			return id == AIR;
		}

		@Override
		public boolean blockEntity() {
			return id != AIR && Block.BY_ID[id].tileEntity;
		}

		@Override
		public boolean cube() {
			return id != AIR && Block.BY_ID[id].cube;
		}

		@Override
		public boolean flowingLava() {
			return id == FLOWING_LAVA;
		}

		/** All lava takes the same time to break today. */
		@Override
		public float hardness() {
			return id == AIR ? 0.0F : id == FLOWING_LAVA ? 100.0F : Block.BY_ID[id].hardness;
		}

		@Override
		public boolean locked() {
			return false;
		}
	}

	private static List<Use> uses() {
		List<Use> uses = new ArrayList<>();
		for (int charge = 0; charge <= 7; charge++) {
			for (int face = 0; face < 6; face++) {
				if (charge <= 3) {
					clicked(uses, new ItemCatalystStone(), charge, face, new ItemCatalystStone()::useOn);
				}
				clicked(uses, new ItemHyperCatalyst(), charge, face, new ItemHyperCatalyst()::useOn);
			}
			for (Look look : Look.values()) {
				if (charge <= 3) {
					through(uses, new ItemCatalystStone(), charge, look, new ItemCatalystStone()::doRelease);
				}
				through(uses, new ItemHyperCatalyst(), charge, look, new ItemHyperCatalyst()::doBreak2);
			}
		}
		for (int charge = 1; charge <= 4; charge++) {
			if (charge <= 2) {
				tools(uses, charge, new ItemDarkPickaxe()::useOn, new ItemDarkPickaxe()::doBreak, new ItemDarkSpade()::useOn, new ItemDarkHammer()::useOn,
						new ItemDarkAxe()::useOn, new ItemDarkAxe()::doBreak, new ItemDarkShears()::doBreak, new ItemDarkShears()::useOn);
			}
			if (charge <= 3) {
				tools(uses, charge, new ItemRedPickaxe()::useOn, new ItemRedPickaxe()::doBreak, new ItemRedSpade()::useOn, new ItemRedHammer()::useOn,
						new ItemRedAxe()::useOn, new ItemRedAxe()::doBreak, new ItemRedShears()::doBreak, new ItemRedShears()::useOn);
			}
			ItemRedKatar katar = new ItemRedKatar();
			ItemRedMace mace = new ItemRedMace();
			uses.add(use("katar shears", katar, charge, 0, 0, click(katar::onItemUseShears, 1), AreaRule.shears(CLICKED, charge), TREES, LEAVES, Count.READS, 0));
			uses.add(use("katar axe", katar, charge, 0, 0, click(katar::onItemUseAxe, 1), AreaRule.axe(CLICKED, charge), TREES, LOG, Count.READS, 0));
			for (int face = 0; face < 6; face++) {
				Face side = Face.values()[face];
				uses.add(use("star hammer", mace, charge, 0, 0, click(mace::onItemUseHammer, face), AreaRule.hammer(Tool.MORNING_STAR, CLICKED, side, charge),
						ROCKS, 1, Count.READS, 0));
				uses.add(use("star plane", mace, charge, 0, 0, click(mace::onItemUseShovel, face), AreaRule.plane(Tool.MORNING_STAR, CLICKED, side, charge),
						SOILS, 3, Count.READS, 1));
			}
			uses.add(use("star gravel", mace, charge, 0, 0, click(mace::onItemUseShovel, 1), AreaRule.gravelVein(CLICKED), GRAVELS, GRAVEL, Count.NONE, 0));
			for (int ore : new int[] {15, REDSTONE_ORE, LIT_REDSTONE_ORE}) {
				uses.add(use("star vein", mace, charge, 0, 0, (tool, player, world) -> mace.startSearchPick(world, tool, player, ore, CLICKED.x(), CLICKED.y(),
						CLICKED.z(), false), AreaRule.oreVein(CLICKED), VEINS, ore, Count.NONE, 0));
			}
			uses.add(use("star veins", mace, charge, 0, 0, (tool, player, world) -> mace.doPickaxeBreak(tool, world, player), AreaRule.oreVeins(CLICKED),
					VEINS, 15, Count.NONE, 0));
		}
		for (Look look : Look.values()) {
			for (Look heading : List.of(Look.SOUTH, Look.WEST, Look.NORTH, Look.EAST)) {
				if (look.y != 0 || look == heading) {
					mining(uses, look, heading);
				}
			}
		}
		return uses;
	}

	private interface Click {
		boolean on(ItemStack tool, PlayerEntity player, World world, int x, int y, int z, int face);
	}

	private interface InAir {
		void use(ItemStack tool, World world, PlayerEntity player);
	}

	private static Original click(Click item, int face) {
		return (tool, player, world) -> item.on(tool, player, world, CLICKED.x(), CLICKED.y(), CLICKED.z(), face);
	}

	private static Original air(InAir item) {
		return (tool, player, world) -> item.use(tool, world, player);
	}

	private static Use use(String name, ItemEECharged item, int charge, float pitch, float yaw, Original original, AreaAction ours, int[] blocks, int centre,
			Count count, int read) {
		return new Use(name, item, charge, pitch, yaw, original, List.of(ours), blocks, centre, count, read);
	}

	private static void clicked(List<Use> uses, ItemEECharged item, int charge, int face, Click click) {
		uses.add(use("catalyst click", item, charge, 0, 0, click(click, face), AreaRule.catalyst(CLICKED, Face.values()[face], charge), TUNNELS, 1,
				Count.CATALYST, 0));
	}

	private static void through(List<Use> uses, ItemEECharged item, int charge, Look look, InAir use) {
		float pitch = pitch(look);
		float yaw = yaw(look);
		uses.add(use("catalyst air", item, charge, pitch, yaw, air(use), AreaRule.catalyst(Cell.head(PLAYER[0], PLAYER[1] - Shape.EYES, PLAYER[2]),
				Look.of(pitch, yaw), charge), TUNNELS, 1, Count.CATALYST, 0));
	}

	private static float pitch(Look look) {
		return look == Look.DOWN ? 70.0F : look == Look.UP ? -55.0F : 12.0F;
	}

	/** A turn more than needed, and not quite straight. */
	private static float yaw(Look heading) {
		return heading.y != 0 ? 0.0F : 360.0F + 90.0F * (heading.ordinal() - 2) - 31.0F;
	}

	private static void tools(List<Use> uses, int charge, Click pickaxe, InAir pickaxeInAir, Click shovel, Click hammer, Click axe, InAir axeInAir,
			InAir shears, Click shearsClick) {
		ItemEECharged any = new ItemEECharged();
		for (int ore : new int[] {1, 15, REDSTONE_ORE, LIT_REDSTONE_ORE}) {
			uses.add(use("pickaxe click", any, charge, 0, 0, click(pickaxe, 1), AreaRule.oreVein(CLICKED), VEINS, ore, Count.NONE, 0));
		}
		uses.add(use("pickaxe air", any, charge, 0, 0, air(pickaxeInAir), AreaRule.oreVeins(CLICKED), VEINS, 15, Count.NONE, 0));
		uses.add(use("shovel gravel", any, charge, 0, 0, click(shovel, 1), AreaRule.gravelVein(CLICKED), GRAVELS, GRAVEL, Count.NONE, 0));
		for (int face = 0; face < 6; face++) {
			Face side = Face.values()[face];
			uses.add(use("shovel plane", any, charge, 0, 0, click(shovel, face), AreaRule.plane(Tool.SHOVEL, CLICKED, side, charge), SOILS, 3,
					Count.READS, 1));
			uses.add(use("hammer", any, charge, 0, 0, click(hammer, face), AreaRule.hammer(Tool.HAMMER, CLICKED, side, charge), ROCKS, 1, Count.READS, 0));
		}
		uses.add(use("axe click", any, charge, 0, 0, click(axe, 1), AreaRule.axe(CLICKED, charge), TREES, LOG, Count.READS, 0));
		uses.add(use("axe air", any, charge, 0, 0, air(axeInAir), AreaRule.axe(CLICKED, charge), TREES, LOG, Count.READS, 0));
		uses.add(use("shears air", any, charge, 0, 0, air(shears), AreaRule.shears(CLICKED, charge), TREES, LEAVES, Count.READS, 0));
		uses.add(use("shears click", any, charge, 0, 0, click(shearsClick, 1), AreaRule.shearsClick(CLICKED, charge), TREES, LEAVES, Count.READS, 0));
		// One click runs both. The player stands three blocks from what was clicked.
		Cell leaf = CLICKED.offset(3, 0, 0);
		uses.add(new Use("shears click, then air", any, charge, 0, 0, (tool, player, world) -> {
			shearsClick.on(tool, player, world, leaf.x(), leaf.y(), leaf.z(), 1);
			shears.use(tool, world, player);
		}, List.of(AreaRule.shearsClick(leaf, charge), AreaRule.shears(CLICKED, charge)), TREES, LEAVES, Count.READS, 0));
	}

	/** The mining modes. Free, and by the look. */
	private static void mining(List<Use> uses, Look look, Look heading) {
		float pitch = pitch(look);
		float yaw = yaw(heading);
		int x = CLICKED.x();
		int y = CLICKED.y();
		int z = CLICKED.z();
		Look ours = Look.of(pitch, yaw);
		Look oursHeading = Look.heading(yaw);
		ItemDarkPickaxe pickaxe = new ItemDarkPickaxe();
		ItemRedSpade shovel = new ItemRedSpade();
		ItemRedMace mace = new ItemRedMace();
		ItemDarkHammer hammer = new ItemDarkHammer();
		mode(uses, "deep", pitch, yaw, (t, p, w) -> pickaxe.doLongImpact(w, t, x, y, z, EEBase.direction(p)), Tool.PICKAXE, Shape.deep(CLICKED, ours));
		mode(uses, "deep", pitch, yaw, (t, p, w) -> shovel.doLongImpact(w, t, x, y, z, EEBase.direction(p)), Tool.SHOVEL, Shape.deep(CLICKED, ours));
		mode(uses, "deep", pitch, yaw, (t, p, w) -> mace.doLongImpact(w, t, x, y, z, EEBase.direction(p)), Tool.MORNING_STAR, Shape.deep(CLICKED, ours));
		mode(uses, "wide", pitch, yaw, (t, p, w) -> pickaxe.doWideImpact(w, t, x, y, z, EEBase.heading(p)), Tool.PICKAXE, Shape.wide(CLICKED, oursHeading));
		mode(uses, "wide", pitch, yaw, (t, p, w) -> shovel.doWideImpact(w, t, x, y, z, EEBase.heading(p)), Tool.SHOVEL, Shape.wide(CLICKED, oursHeading));
		mode(uses, "wide", pitch, yaw, (t, p, w) -> mace.doWideImpact(w, t, x, y, z, EEBase.heading(p)), Tool.MORNING_STAR,
				Shape.wide(CLICKED, oursHeading));
		mode(uses, "tall", pitch, yaw, (t, p, w) -> pickaxe.doTallImpact(w, t, p, x, y, z, EEBase.direction(p)), Tool.PICKAXE,
				Shape.tall(CLICKED, ours, oursHeading));
		mode(uses, "tall", pitch, yaw, (t, p, w) -> shovel.doTallImpact(w, t, p, x, y, z, EEBase.direction(p)), Tool.SHOVEL,
				Shape.tall(CLICKED, ours, oursHeading));
		mode(uses, "tall", pitch, yaw, (t, p, w) -> mace.doTallImpact(w, t, p, x, y, z, EEBase.direction(p)), Tool.MORNING_STAR,
				Shape.tall(CLICKED, ours, oursHeading));
		mode(uses, "around", pitch, yaw, (t, p, w) -> hammer.doMegaImpact(w, t, x, y, z, EEBase.direction(p)), Tool.HAMMER, Shape.around(CLICKED, ours));
		mode(uses, "around", pitch, yaw, (t, p, w) -> mace.doMegaImpact(w, t, x, y, z, EEBase.direction(p)), Tool.MORNING_STAR,
				Shape.around(CLICKED, ours));
	}

	private static void mode(List<Use> uses, String name, float pitch, float yaw, Original original, Tool tool, Shape shape) {
		uses.add(use("mode " + name, new ItemEECharged(), 0, pitch, yaw, original, AreaRule.mining(tool, shape), tool == Tool.SHOVEL ? SOILS : ROCKS, AIR,
				Count.NONE, 0));
	}

	public static void main(String[] args) {
		// The first two worlds are plain, and tell little.
		int[] worlds = Arrays.asList(args).contains("--sample") ? new int[] {0, 2, 3} : IntStream.range(0, 12).toArray();
		for (int id = 1; id < 256; id++) {
			if (Block.BY_ID[id] != null && EEMaps.isOreBlock(id) != ORES.contains(id)) {
				throw new IllegalStateException("ore " + id);
			}
		}
		Random random = new Random(26);
		for (Use use : uses()) {
			for (int n : worlds) {
				World.Start start = world(use, n, random.nextLong());
				int exact = exactly(use, start);
				for (Fuel fuel : Fuel.values()) {
					for (int balance : BALANCES) {
						compare(use, start, fuel, balance);
					}
					compare(use, start, fuel, exact);
					compare(use, start, fuel, Math.max(0, exact - 1));
				}
			}
			if (use.name.startsWith("shears click")) {
				// Past the lowest number of the original's 16 bits.
				compare(use, (x, y, z) -> LEAVES, Fuel.COAL, -32760);
			}
		}
		COUNTS.forEach((name, count) -> System.out.println(name + ": uses " + count[0] + ", cells " + count[1] + ", purchases " + count[2]
				+ ", differences=" + count[3]));
		boolean empty = COUNTS.values().stream().anyMatch(count -> count[1] == 0);
		if (empty) {
			System.out.println("a use took no cell at all");
		}
		System.out.println("cases=" + COUNTS.values().stream().mapToLong(count -> count[0]).sum() + " differences=" + differences);
		System.exit(differences == 0 && !empty ? 0 : 1);
	}

	/** The n-th world of a use: one block, all air but the clicked one, or a mix of the use's blocks that may end in air. */
	private static World.Start world(Use use, int n, long seed) {
		Random random = new Random(seed);
		int[] palette = new int[2 + random.nextInt(5)];
		for (int i = 0; i < palette.length; i++) {
			palette[i] = random.nextInt(3) == 0 ? use.centre : use.blocks[random.nextInt(use.blocks.length)];
		}
		// A vein must end; a tunnel is as deep as 64.
		boolean vein = use.blocks == VEINS || use.blocks == GRAVELS;
		int end = vein ? 4 + random.nextInt(3) : random.nextInt(3) == 0 ? 1 + random.nextInt(12) : 1000;
		return (x, y, z) -> {
			int far = Math.max(Math.abs(x - CLICKED.x()), Math.max(Math.abs(y - CLICKED.y()), Math.abs(z - CLICKED.z())));
			if (far == 0) {
				return use.centre;
			}
			if (far > end || n == 1) {
				return AIR;
			}
			if (n == 0) {
				return use.centre == AIR ? use.blocks[1] : use.centre;
			}
			return palette[new Random(seed ^ (x * 73856093L + y * 19349663L + z * 83492791L) * 0x5DEECE66DL).nextInt(palette.length)];
		};
	}

	/** How much fuel the original spends on this world when it has plenty. */
	private static int exactly(Use use, World.Start start) {
		World world = new World(start);
		ItemStack tool = tool(use, 30000);
		world.tool = tool;
		use.original.use(tool, Fuel.NOTHING.player(use, world), world);
		return 30000 - tool.fuel;
	}

	private static ItemStack tool(Use use, int balance) {
		ItemStack tool = new ItemStack(use.item);
		tool.charge = use.charge;
		tool.fuel = (short) balance;
		return tool;
	}

	private static void compare(Use use, World.Start start, Fuel fuel, int balance) {
		World theirs = new World(start);
		theirs.tool = tool(use, balance);
		theirs.count = use.count;
		theirs.visit = -1 - use.read;
		use.original.use(theirs.tool, fuel.player(use, theirs), theirs);
		theirs.flush();

		World ours = new World(start);
		PlayerEntity player = fuel.player(use, ours);
		// Bought by the original too, on an item of its own: only when to buy is ours.
		ItemStack purse = tool(use, 0);
		List<String> log = new ArrayList<>();
		List<Integer> purchases = new ArrayList<>();
		int left = balance;
		int visits = 0;
		for (AreaAction action : use.ours) {
			List<Integer> events = new ArrayList<>();
			AreaRule.Outcome outcome = AreaRule.run(action, new AreaRule.Site() {
				@Override
				public Target read(Cell cell) {
					return new Old(ours.at(cell.x(), cell.y(), cell.z()));
				}

				@Override
				public boolean act(Cell cell) {
					ours.clear(cell.x(), cell.y(), cell.z());
					events.add(-1);
					return true;
				}
			}, left, () -> {
				purse.fuel = 0;
				EEBase.ConsumeReagent(purse, player, false);
				events.add((int) purse.fuel);
				return purse.fuel;
			});
			int step = 0;
			for (int event : events) {
				if (event >= 0) {
					log.add("buy " + event);
				} else {
					AreaRule.Step taken = outcome.steps().get(step++);
					log.add(taken.cell().x() + " " + taken.cell().y() + " " + taken.cell().z() + " " + taken.balance());
				}
			}
			for (int visit : outcome.purchases()) {
				purchases.add(visits + visit);
			}
			visits += cells(action, use);
			left = outcome.balance();
		}

		boolean same = log.equals(theirs.log) && left == theirs.tool.fuel && (use.count == Count.NONE || purchases.equals(theirs.purchases));
		long[] count = COUNTS.computeIfAbsent(use.name, name -> new long[4]);
		count[0]++;
		count[1] += theirs.taken;
		count[2] += theirs.purchases.size();
		if (!same) {
			count[3]++;
			if (differences++ < 5) {
				int at = 0;
				while (at < log.size() && at < theirs.log.size() && log.get(at).equals(theirs.log.get(at))) {
					at++;
				}
				System.out.println("  DIFF " + use.name + " " + use.item.getClass().getSimpleName() + " charge=" + use.charge + " look=" + use.pitch + "," + use.yaw
						+ " fuel=" + fuel + " balance=" + balance + "\n    ours     " + tail(log, at) + " left " + left + " bought at " + purchases
						+ "\n    original " + tail(theirs.log, at) + " left " + theirs.tool.fuel + " bought at " + theirs.purchases);
			}
		}
	}

	/** How many visits an action counts; only a use of two needs it. */
	private static int cells(AreaAction action, Use use) {
		if (use.ours.size() == 1) {
			return 0;
		}
		int[] cells = new int[1];
		action.visits().walk((cell, start) -> cells[0]++ < 0);
		return cells[0];
	}

	private static List<String> tail(List<String> log, int at) {
		return log.subList(at, Math.min(at + 4, log.size()));
	}
}

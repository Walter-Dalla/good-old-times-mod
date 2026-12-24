import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Result;
import ee.EEBase;
import ee.EEItem;
import ee.EEMaps;
import ee.ItemKleinStar;
import ee.Rules;
import ee.SlotConsume;
import ee.SlotTransmute;
import ee.SlotTransmuteInput;
import ee.TransTabletData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Runs TransmutationRule beside the original's tablet on random sequences of steps (a piece put in or out of an input or
 * the target slot, a stack burned, a result taken, latent energy set) and compares after each one the inputs, the results
 * in their order, the latent and the shown energy, the lock, what is known, what was thrown back and the learned flash.
 * {@code --fault <n>} runs one wrong rule; {@code --faults} runs each, both on a tenth of the
 * grids, and exits 0 only when all are caught.
 *
 * <p>Left out, as they differ on purpose:
 * <ul>
 * <li>the tome burned under the fuel lock: ours teaches, the original's is lost;
 * <li>taking what the energy does not pay: ours must refuse and change nothing, the original's is not run;
 * <li>the age of the energy: the original's is up to 10 ticks old, so it is computed again before each of its steps;
 * <li>latent energy above an int, which the original loses: the energies here stay below it.
 * </ul>
 */
public class Compare {
	private static final int GRIDS = 20_000;
	private static final int FAULT_GRIDS = GRIDS / 10;
	private static final int STEPS = 25;
	private static final int PICKAXE = 278;
	private static final int JUNK = 3;
	private static final int EIN = 2557;
	private static final int ZWEI = 2558;
	private static final int TOME = 3000;

	/** Legacy id and meta of every item with a value. */
	private static final List<int[]> VALUED = new ArrayList<>();
	private static final List<EmcTable.Entry> ENTRIES = new ArrayList<>();
	private static final Set<String> FUELS = new HashSet<>();

	public static void main(String[] args) {
		fillTheTables();
		if (args.length == 1 && args[0].equals("--faults")) {
			boolean allCaught = true;
			for (int fault = 1; fault < Rules.NAMES.length; fault++) {
				int found = compare(fault);
				System.out.println("fault " + fault + ", " + Rules.NAMES[fault] + ": differences=" + found + (found == 0 ? " NOT CAUGHT" : ""));
				allCaught &= found > 0;
			}
			System.exit(allCaught ? 0 : 1);
		}
		System.exit(compare(args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0) == 0 ? 0 : 1);
	}

	private static void fillTheTables() {
		// Loads the stars and the tome.
		EEItem.alchemyTome.isDamageable();
		new Item(JUNK);
		new Item(PICKAXE).setMaxDamage(1561);
		value(4, 0, 1, 0, false);
		for (int meta = 0; meta < 4; meta++) {
			value(5, meta, 8, 3, false);
		}
		value(21, 0, 100, 0, false);
		// Past the highest meta: never offered, only a target.
		value(21, 5, 77, 0, false);
		value(263, 0, 128, 1, true);
		value(263, 1, 32, 1, true);
		value(331, 0, 64, 0, true);
		value(264, 0, 8192, 0, false);
		value(265, 0, 256, 0, false);
		value(266, 0, 2048, 0, false);
		value(PICKAXE, 0, 24584, 0, false);
		Random values = new Random(7);
		for (int id = 400; id < 425; id++) {
			value(id, 0, 1 + values.nextInt(id % 2 == 0 ? 40 : 9000), 0, id % 4 == 0);
		}
		value(EIN, 0, 24576, 0, false);
		value(ZWEI, 0, 98304, 0, false);
	}

	private static void value(int id, int meta, int emc, int highestMeta, boolean fuel) {
		if (Item.BY_ID[id] == null) {
			new Item(id);
		}
		EEMaps.addEMC(id, meta, emc);
		EEMaps.addMeta(id, highestMeta);
		if (fuel) {
			EEMaps.addFuelItem(id, meta);
			FUELS.add(key(id, meta));
		}
		VALUED.add(new int[] {id, meta});
		ENTRIES.add(new EmcTable.Entry(key(id, meta), emc, id, meta, meta <= highestMeta));
	}

	private static String key(int id, int meta) {
		return Item.BY_ID[id].isDamageable() ? "" + id : id + ":" + meta;
	}

	private static int compare(int fault) {
		Rules rules = Rules.of(fault, new EmcTable(ENTRIES), FUELS::contains);
		Random random = new Random(42);
		int steps = 0;
		int takes = 0;
		int refused = 0;
		int burns = 0;
		int thrownBack = 0;
		int fullGrids = 0;
		int differences = 0;
		for (int i = 0; i < (fault == 0 ? GRIDS : FAULT_GRIDS); i++) {
			TransTabletData original = new TransTabletData("tablet");
			TransTabletData.datas.clear();
			original.player = new PlayerEntity();
			EEBase.tablet = original;
			TransmutationGrid grid = new TransmutationGrid();
			setLatent(original, grid, random.nextInt(3) > 0 ? 0 : random.nextInt(random.nextInt(4) == 0 ? 400_000 : 3000));
			for (int n = random.nextInt(45); n > 0; n--) {
				int[] known = VALUED.get(random.nextInt(VALUED.size()));
				original.pushKnowledge(known[0], known[1]);
				grid.learn(key(known[0], known[1]));
			}
			for (int step = 0; step < STEPS; step++) {
				steps++;
				int thrownBefore = original.player.world.thrown;
				original.learned = 0;
				boolean learned = false;
				int rejected = 0;
				String wrong = null;
				int kind = random.nextInt(10);
				if (kind < 4) {
					int slot = random.nextInt(9);
					ItemStack stack = random.nextInt(4) == 0 ? null : stack(random);
					if (stack != null) {
						boolean allowed = new SlotTransmuteInput(original, slot, 0, 0).isItemAllowed(stack);
						wrong = allowed == rules.accepts(grid, piece(stack)) ? null : "accepts " + piece(stack);
						// A piece the slot refuses still gets in now and then, to be rejected.
						stack = allowed || random.nextInt(4) == 0 ? stack : null;
					}
					original.items[slot] = stack;
					if (slot == TransmutationGrid.TARGET) {
						grid.setTarget(piece(stack));
					} else {
						grid.setInput(slot, piece(stack));
					}
				} else if (kind == 4) {
					ItemStack stack = stack(random);
					SlotConsume burn = new SlotConsume(original, 9, 0, 0);
					boolean allowed = burn.isItemAllowed(stack);
					wrong = allowed == rules.acceptsToBurn(grid, piece(stack)) ? null : "acceptsToBurn " + piece(stack);
					// A tome ends what there is to learn, so few are burned.
					if (allowed && (stack.id != TOME || !original.isFuelLocked() && random.nextInt(6) == 0)) {
						burns++;
						learned = rules.burn(grid, piece(stack));
						burn.setItem(stack);
					}
				} else if (kind < 8) {
					int slot = 10 + random.nextInt(random.nextBoolean() ? 3 : 16);
					ItemStack result = original.items[slot];
					original.currentEnergy = inputEnergy(original);
					boolean paid = result != null && original.currentEnergy + original.latentEnergy >= EEMaps.getEMC(result);
					Rules.Answer answer = rules.take(grid, slot);
					wrong = paid == (answer != null) ? null : "take from " + slot;
					if (paid) {
						takes++;
						new SlotTransmute(original, slot, 0, 0).onItemRemoved(new ItemStack(result.id, 1, result.getMetadata()));
					} else {
						refused++;
					}
					if (answer != null) {
						learned = answer.learned();
						rejected = answer.rejected().size();
					}
					// Before the update that follows, so what the take itself did is seen.
					wrong = wrong != null || inputs(original).equals(inputs(grid)) ? wrong : "after taking from " + slot;
				} else if (kind == 8) {
					setLatent(original, grid, random.nextInt(5000));
				}
				original.currentEnergy = inputEnergy(original);
				original.onUpdate(original.player.world, original.player);
				Rules.Answer answer = rules.update(grid);
				learned |= answer.learned();
				rejected += answer.rejected().size();
				thrownBack += rejected;
				fullGrids += original.items[25] == null ? 0 : 1;

				String theirs = inputs(original) + results(original) + " energy " + original.getDisplayEnergy() + " learned " + (original.learned > 0)
						+ " thrown " + (original.player.world.thrown - thrownBefore) + " knows " + known(original);
				String ours = inputs(grid) + results(grid) + " energy " + rules.energy(grid) + " learned " + learned
						+ " thrown " + rejected + " knows " + known(grid);
				if (wrong != null || !theirs.equals(ours)) {
					differences++;
					if (fault == 0 && differences <= 3) {
						System.out.println("step kind " + kind + ": " + wrong + "\n  original " + theirs + "\n  ours     " + ours);
					}
					// What follows would only repeat the difference.
					break;
				}
			}
		}
		if (fault == 0) {
			System.out.println("cases=" + steps + " takes=" + takes + " refused=" + refused + " burns=" + burns + " thrown back=" + thrownBack
					+ " full grids=" + fullGrids + " differences=" + differences);
		}
		return differences;
	}

	private static void setLatent(TransTabletData original, TransmutationGrid grid, int latent) {
		original.latentEnergy = latent;
		grid.setLatent(latent);
	}

	private static ItemStack stack(Random random) {
		int kind = random.nextInt(20);
		if (kind < 2) {
			ItemStack star = new ItemStack(kind == 0 ? EIN : ZWEI, 1, 0);
			int capacity = kind == 0 ? 50_000 : 200_000;
			star.points = switch (random.nextInt(4)) {
				case 0 -> 0;
				case 1 -> random.nextInt(300);
				default -> random.nextInt(capacity + 1);
			};
			((ItemKleinStar) star.getItem()).onUpdate(star);
			return star;
		}
		if (kind == 2) {
			return new ItemStack(PICKAXE, 1, random.nextInt(1562));
		}
		if (kind == 3) {
			return new ItemStack(TOME, 1, 0);
		}
		if (kind == 4) {
			return new ItemStack(JUNK, 1 + random.nextInt(5), 0);
		}
		int[] valued = VALUED.get(random.nextInt(VALUED.size()));
		return new ItemStack(valued[0], Item.BY_ID[valued[0]].isDamageable() ? 1 : 1 + random.nextInt(3), valued[1]);
	}

	private static Piece piece(ItemStack stack) {
		if (stack == null) {
			return null;
		}
		boolean star = EEBase.isKleinStar(stack.id);
		long capacity = star ? ((ItemKleinStar) stack.getItem()).getMaxPoints(stack) : 0;
		return new Piece(key(stack.id, stack.getMetadata()), stack.size, damage(stack), EEMaps.getEMC(stack), EEMaps.isFuel(stack), star, stack.points,
				capacity, stack.id == TOME);
	}

	/** The original shows a star's charge as damage; ours has only the points. */
	private static int damage(ItemStack stack) {
		return stack.isDamageable() && !EEBase.isKleinStar(stack.id) ? stack.getMetadata() : 0;
	}

	private static int inputEnergy(TransTabletData original) {
		int energy = original.kleinEMCTotal();
		for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
			ItemStack stack = original.items[slot];
			energy += stack == null || EEBase.isKleinStar(stack.id) ? 0 : EEMaps.getEMC(stack);
		}
		return energy;
	}

	private static String inputs(TransTabletData original) {
		StringBuilder text = new StringBuilder();
		for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
			text.append(piece(original.items[slot])).append(' ');
		}
		return text + "latent " + original.latentEnergy + " lock " + (original.isFuelLocked() ? "FUEL" : original.isMatterLocked() ? "MATTER" : "NONE");
	}

	private static String inputs(TransmutationGrid grid) {
		StringBuilder text = new StringBuilder();
		for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
			text.append(grid.input(slot)).append(' ');
		}
		return text + "latent " + grid.latent() + " lock " + grid.lock();
	}

	private static List<Result> results(TransTabletData original) {
		List<Result> results = new ArrayList<>();
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			ItemStack stack = original.items[slot];
			results.add(stack == null ? null : new Result(key(stack.id, stack.getMetadata()), damage(stack), EEMaps.getEMC(stack)));
		}
		return results;
	}

	private static List<Result> results(TransmutationGrid grid) {
		List<Result> results = new ArrayList<>();
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			results.add(grid.result(slot));
		}
		return results;
	}

	private static List<String> known(TransTabletData original) {
		return VALUED.stream().filter(item -> original.playerKnows(item[0], item[1])).map(item -> key(item[0], item[1])).toList();
	}

	private static List<String> known(TransmutationGrid grid) {
		return VALUED.stream().map(item -> key(item[0], item[1])).filter(grid::knows).toList();
	}
}

import java.util.Random;
import java.util.function.IntSupplier;

import com.goodoldtimes.ee2.power.FuelMeter;
import com.goodoldtimes.ee2.power.FuelMeter.Levels;
import com.goodoldtimes.ee2.power.FuelMeter.Paid;

/**
 * Every item of power whose way of buying fuel is one of FuelMeter's, beside it: the same meter, charge and purse, and
 * after one use the same meter, the same answer and the same purchases made. The meters go over the whole range of 16
 * bits, with most of them near 0 and near both ends.
 *
 * <p>With --sample, fewer uses: enough for a planted fault.
 */
public class Compare {
	private static final int[] FUELS = {4, 8, 16, 24, 48, 64, 192, 256, 1024};
	private static final int[] ROD_COSTS = {2, 4, 8};

	/** Pieces of fuel in random order, the same for both sides; 0 when they are gone. */
	private static final class Purse implements IntSupplier {
		private final long seed;
		private final int pieces;
		private final int unit;
		private int bought;

		Purse(long seed, int pieces, int unit) {
			this.seed = seed;
			this.pieces = pieces;
			this.unit = unit;
		}

		@Override
		public int getAsInt() {
			if (bought == pieces) {
				return 0;
			}
			bought++;
			return unit > 0 ? unit : FUELS[(int) Math.floorMod(seed * 31 + bought * 7L, (long) FUELS.length)];
		}
	}

	/** What a use leaves: the meter and what it answered. */
	private record Result(int balance, int answer) {
	}

	private interface Original {
		int use(ItemStack stack, PlayerEntity player);
	}

	private interface Ours {
		Result use(int balance, IntSupplier purchase);
	}

	private static boolean sample;
	private static long wrong;

	public static void main(String[] args) {
		sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		ItemDarkHammerCell hammer = new ItemDarkHammerCell();
		ItemCatalystStoneCell catalyst = new ItemCatalystStoneCell();
		Ours cell = (balance, purchase) -> new Result(FuelMeter.beforeCell(balance, purchase), 0);
		compare("hammer, a cell", hammer, cell, (stack, player) -> {
			hammer.cell(stack, player, 0, 0, 0);
			return 0;
		});
		compare("catalyst, a cell", catalyst, cell, (stack, player) -> {
			catalyst.cell(stack, player, 0, 1, 1);
			return 0;
		});
		for (int mode = 0; mode < ROD_COSTS.length; mode++) {
			int level = mode;
			ItemDiviningRod rod = new ItemDiviningRod();
			compare("divining rod " + level, rod, (balance, purchase) -> new Result(FuelMeter.divine(balance, ROD_COSTS[level], purchase), 1), (stack, player) -> {
				rod.setShort(stack, "mode", level);
				return rod.useOn(stack, player, new World(), 0, 0, 0, 0) ? 1 : 0;
			});
		}
		Ours sword = (balance, purchase) -> result(FuelMeter.swordLevel(balance, purchase));
		ItemDarkSwordRelease dark = new ItemDarkSwordRelease();
		ItemRedSwordRelease red = new ItemRedSwordRelease();
		ItemRedKatarRelease katar = new ItemRedKatarRelease();
		compare("dark sword, a level", dark, sword, (stack, player) -> dark.ConsumeReagent(1, stack, player, false) ? 1 : 0);
		compare("red sword, a level", red, sword, (stack, player) -> red.ConsumeReagent(1, stack, player, false) ? 1 : 0);
		compare("katar, a level", katar, sword, (stack, player) -> katar.ConsumeReagent(1, stack, player, false) ? 1 : 0);
		for (int charge = 0; charge <= 4; charge++) {
			int levels = charge;
			Ours shears = (balance, purchase) -> {
				Levels paid = FuelMeter.shear(balance, levels, purchase);
				return new Result(paid.balance(), paid.levels());
			};
			ItemDarkShearsShear darkShears = new ItemDarkShearsShear();
			ItemRedShearsShear redShears = new ItemRedShearsShear();
			ItemRedKatarShear katarShears = new ItemRedKatarShear();
			darkShears.charge = redShears.charge = katarShears.charge = charge;
			compare("dark shears, charge " + charge, darkShears, shears, darkShears::shear);
			compare("red shears, charge " + charge, redShears, shears, redShears::shear);
			compare("katar on an animal, charge " + charge, katarShears, shears, katarShears::shear);
		}
		Ours stone = (balance, purchase) -> result(FuelMeter.stoneUse(balance, purchase));
		ItemBodyStone body = new ItemBodyStone();
		ItemSoulStone soul = new ItemSoulStone();
		ItemLifeStone life = new ItemLifeStone();
		compare("body stone", body, stone, (stack, player) -> body.burnFuel(stack, player, true) ? 1 : 0);
		compare("soul stone", soul, stone, (stack, player) -> soul.burnFuel(stack, player, true) ? 1 : 0);
		compare("life stone", life, stone, (stack, player) -> life.burnFuel(stack, player, true) ? 1 : 0);
		System.exit(wrong == 0 ? 0 : 1);
	}

	private static Result result(Paid paid) {
		return new Result(paid.balance(), paid.paid() ? 1 : 0);
	}

	private static void compare(String what, ItemEECharged item, Ours ours, Original original) {
		Random random = new Random(11);
		int cases = sample ? 20_000 : 1_000_000;
		long differences = 0;
		for (int n = 0; n < cases; n++) {
			int balance = balance(random);
			long seed = random.nextInt(1000);
			int pieces = random.nextInt(3) == 0 ? random.nextInt(4) : random.nextInt(40);
			// Coal alone, charcoal alone, or anything.
			int unit = new int[] {4, 16, 0}[random.nextInt(3)];
			ItemStack stack = new ItemStack();
			item.setFuelRemaining(stack, balance);
			PlayerEntity player = new PlayerEntity();
			Purse theirPurse = new Purse(seed, pieces, unit);
			player.purchase = theirPurse;
			int answer = original.use(stack, player);
			Result theirs = new Result(item.getFuelRemaining(stack), answer);
			Purse ourPurse = new Purse(seed, pieces, unit);
			Result made = ours.use(balance, ourPurse);
			if (!made.equals(theirs) || ourPurse.bought != theirPurse.bought) {
				if (differences++ < 2) {
					System.out.println("  DIFF " + what + " meter=" + balance + " purse=" + pieces + "x" + unit + ": original " + theirs + " bought "
							+ theirPurse.bought + ", ours " + made + " bought " + ourPurse.bought);
				}
			}
		}
		wrong += differences;
		System.out.println(what + ": cases=" + cases + " differences=" + differences);
	}

	private static int balance(Random random) {
		return switch (random.nextInt(4)) {
			case 0 -> random.nextInt(65536) - 32768;
			case 1 -> random.nextBoolean() ? Short.MIN_VALUE + random.nextInt(20) : Short.MAX_VALUE - random.nextInt(20);
			default -> random.nextInt(80) - 40;
		};
	}
}

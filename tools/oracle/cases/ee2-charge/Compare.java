import java.util.Random;

import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.charge.ChargeRule.Cue;
import com.goodoldtimes.ee2.charge.ChargeRule.State;
import com.goodoldtimes.ee2.charge.ChargeRule.Step;

import ee.EEBase;
import ee.EEProxy;
import ee.ItemEECharged;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Presses the charge key, sneaking or not, and lets ticks pass in random order on one item of the original and on
 * ours, and after every step compares level, goal, ticks, bar and sound. Items have no on/off state and a maximum of
 * 1 to 6: with 0 the original's items answer neither the tick nor the key.
 */
public class Compare {
	private static final int SEQUENCES = 100_000;
	private static final int STEPS = 200;

	private static final class Charged extends ItemEECharged {
		Charged(int max) {
			super(0, max);
		}
	}

	public static void main(String[] args) {
		Faults rule = Faults.planted(args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0);
		Random random = new Random(20);
		World world = new World();
		int differences = 0;
		int full = 0;
		for (int n = 0; n < SEQUENCES; n++) {
			int max = 1 + random.nextInt(6);
			int keys = 2 + random.nextInt(40);
			Charged item = new Charged(max);
			PlayerEntity player = new PlayerEntity();
			player.held = new ItemStack(item);
			// The first tick in the inventory sets the bar of a new item, before any key can be pressed.
			item.tick(player.held, world, player, 0, true);
			State ours = State.EMPTY;
			for (int step = 0; step < STEPS; step++) {
				int action = random.nextInt(keys);
				EEProxy.sound = null;
				Cue cue = null;
				if (action < 2) {
					player.sneaking = action == 1 && random.nextInt(3) == 0;
					EEBase.doCharge(world, player);
					if (player.sneaking) {
						Step made = rule.uncharge(ours, max);
						ours = made.state();
						cue = made.cue();
					} else {
						ours = rule.raise(ours, max);
					}
				} else {
					item.tick(player.held, world, player, 0, random.nextBoolean());
					Step made = rule.tick(ours, max);
					ours = made.state();
					cue = made.cue();
				}
				State theirs = new State(item.chargeLevel(player.held), item.chargeGoal(player.held), item.chargeTicks(player.held));
				float bar = (float) (player.held.getMaxDamage() - player.held.getMetadata()) / player.held.getMaxDamage();
				full += theirs.level() == max ? 1 : 0;
				if (!ours.equals(theirs) || ChargeRule.fill(ours, max) != bar || !sameSound(cue)) {
					if (differences++ < 5) {
						System.out.println("  DIFF max=" + max + " step=" + step + " ours=" + ours + " " + cue + " original=" + theirs + " bar=" + bar
								+ " " + EEProxy.sound + " " + EEProxy.volume + " " + EEProxy.pitch);
					}
					break;
				}
			}
		}
		System.out.println("steps at the maximum level: " + full);
		System.out.println("cases=" + SEQUENCES + " differences=" + differences);
		System.exit(differences == 0 && full > 0 ? 0 : 1);
	}

	/** Whether {@code cue} is what the original just played, if anything. */
	private static boolean sameSound(Cue cue) {
		if (cue == null || EEProxy.sound == null) {
			return cue == null && EEProxy.sound == null;
		}
		String name = switch (cue.sound()) {
			case TICK -> "ee.sound.chargetick";
			case FLASH -> "ee.sound.flash";
			case BREAK -> "ee.sound.break";
		};
		return name.equals(EEProxy.sound) && cue.volume() == EEProxy.volume && cue.pitch() == EEProxy.pitch;
	}
}

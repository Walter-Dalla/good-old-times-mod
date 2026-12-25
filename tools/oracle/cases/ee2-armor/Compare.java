import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import com.goodoldtimes.ee2.armor.MatterArmorRule;
import com.goodoldtimes.ee2.armor.MatterArmorRule.Cause;
import com.goodoldtimes.ee2.armor.MatterArmorRule.Matter;
import com.goodoldtimes.ic2.item.ArmorRule;
import com.goodoldtimes.ic2.item.ArmorRule.Slot;

import ee.ItemDarkArmor;
import ee.ItemRedArmor;
import ee.ItemRedArmorPlus;
import forge.ArmorProperties;
import forge.ISpecialArmor;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Runs the matter armour beside the original's: every way to wear pieces of the three sets, mixed ones too, against
 * every whole hit from 1 to 60 and some with a fraction, of each kind of source; and the points each piece shows.
 */
public class Compare {
	private static final int HITS = 60;
	private static final int FRACTIONS = 200;
	private static final double LAST_BITS = 1e-9;
	/** The slots in the order of the original's inventory, boots first, as the step of the mod lists them. */
	private static final Slot[] SLOTS = {Slot.BOOTS, Slot.LEGGINGS, Slot.CHESTPLATE, Slot.HELMET};
	/** By the ordinal of {@link Matter}. */
	private static final Item[] ORIGINALS = {new ItemDarkArmor(), new ItemRedArmor(), new ItemRedArmorPlus()};

	public static void main(String[] args) {
		int cases = 0;
		int differences = 0;
		Random random = new Random(26);
		for (int suit = 0; suit < 256; suit++) {
			Matter[] worn = new Matter[SLOTS.length];
			for (int i = 0; i < worn.length; i++) {
				int choice = suit >> 2 * i & 3;
				worn[i] = choice == 0 ? null : Matter.values()[choice - 1];
			}
			for (Cause cause : Cause.values()) {
				for (int n = 1; n <= HITS + FRACTIONS; n++) {
					double hit = n <= HITS ? n : random.nextFloat() * HITS;
					cases++;
					int theirs = original(worn, cause, hit);
					double ours = ours(worn, cause, hit);
					if (!leaves(ours, theirs) && differences++ < 5) {
						System.out.println("  DIFF hit=" + hit + " " + cause + " " + Arrays.toString(worn) + " ours=" + ours * 25 + " original=" + theirs);
					}
				}
			}
		}
		for (Matter matter : Matter.values()) {
			for (int i = 0; i < SLOTS.length; i++) {
				cases++;
				ISpecialArmor item = (ISpecialArmor) ORIGINALS[matter.ordinal()];
				int theirs = ((ItemDarkArmor) item).getArmorDisplay(new PlayerEntity(), null, i);
				if (theirs != MatterArmorRule.shown(SLOTS[i])) {
					differences++;
					System.out.println("  DIFF shown " + matter + " " + SLOTS[i] + " original=" + theirs);
				}
			}
		}
		System.out.println("cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	/** What is left of the hit, in points. */
	private static double ours(Matter[] worn, Cause cause, double hit) {
		List<ArmorRule.Piece> pieces = new ArrayList<>();
		for (int i = 0; i < worn.length; i++) {
			if (worn[i] != null) {
				pieces.add(MatterArmorRule.piece(worn[i], SLOTS[i], cause));
			}
		}
		return ArmorRule.apply(hit, pieces).left();
	}

	/** What is left of the hit in whole 25ths of a point: the result and the remainder the original keeps for the next hit. */
	private static int original(Matter[] worn, Cause cause, double hit) {
		ItemStack[] inventory = new ItemStack[worn.length];
		for (int i = 0; i < worn.length; i++) {
			inventory[i] = worn[i] == null ? null : new ItemStack(ORIGINALS[worn[i].ordinal()]);
		}
		DamageSource source = switch (cause) {
			case FALL -> DamageSource.FALL;
			case PAST_ARMOR -> DamageSource.PAST_ARMOR;
			case OTHER -> DamageSource.OTHER;
		};
		MobEntity wearer = new MobEntity();
		int result = ArmorProperties.ApplyArmor(wearer, inventory, source, hit);
		return Math.max(0, result * 25 + wearer.residualDamage);
	}

	/**
	 * Whether the original's whole 25ths are those of what our rule leaves. The original cuts the fraction off, so where
	 * the parts add up to a whole number the last bit of a double decides its answer: there both neighbours are right.
	 */
	private static boolean leaves(double left, int whole) {
		double scaled = left * 25;
		return Math.floor(scaled - LAST_BITS) == whole || Math.floor(scaled + LAST_BITS) == whole;
	}
}

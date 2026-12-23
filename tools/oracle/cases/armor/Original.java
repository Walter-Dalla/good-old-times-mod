import java.util.List;

import com.goodoldtimes.ic2.item.ArmorRule;

import forge.ArmorProperties;
import forge.ISpecialArmor;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Hands a list of pieces to the original's armour step and records what it did. */
final class Original {
	/** @param left what the original let through, in 25ths of a point: its result and the remainder
	 *             it kept; 0 where it goes below, when the pieces held more than the hit */
	record Outcome(int left, int[] wear) {
	}

	private static final class Worn extends Item implements ISpecialArmor {
		private final ArmorProperties properties;
		private int wear;

		Worn(ArmorRule.Piece piece) {
			properties = new ArmorProperties(piece.priority(), piece.share(), piece.max());
		}

		@Override
		public ArmorProperties getProperties(MobEntity entity, ItemStack stack, DamageSource source, double damage, int slot) {
			return properties;
		}

		@Override
		public void damageArmor(MobEntity entity, ItemStack stack, DamageSource source, int damage, int slot) {
			wear += damage;
		}
	}

	private Original() {
	}

	/** Null for a suit on which the original never ends. */
	static Outcome apply(double hit, List<ArmorRule.Piece> pieces) {
		MobEntity wearer = new MobEntity();
		Worn[] worn = pieces.stream().map(Worn::new).toArray(Worn[]::new);
		ItemStack[] inventory = new ItemStack[worn.length];
		for (int i = 0; i < worn.length; i++) {
			inventory[i] = new ItemStack(worn[i]);
		}
		int result;
		try {
			result = ArmorProperties.ApplyArmor(wearer, inventory, new DamageSource(), hit);
		} catch (ArmorProperties.Endless e) {
			return null;
		}
		int[] wear = new int[worn.length];
		for (int i = 0; i < worn.length; i++) {
			wear[i] = worn[i].wear;
		}
		return new Outcome(Math.max(0, result * 25 + wearer.residualDamage), wear);
	}
}

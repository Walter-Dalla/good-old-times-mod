import com.goodoldtimes.redpower.micro.Micro;
import eloraam.core.*;
import eloraam.base.ItemHandsaw;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HitResult;
import java.util.*;

/** Runs Micro beside the original's own methods and counts the differences. With --sample, fewer random cases: enough for a planted fault. */
public class Compare {
	// original numbering of a shape: the cover value at a place, and the item damage
	static final int[] COVER = {0, 1, 6, 2, 7, 8, 9}, HOLLOW = {3, 4, 10, 5, 11, 12, 13}, SMALL = {0, 1, 3, 2, 4, 5, 6};
	static int value(Micro.Shape s) {
		return (switch (s.family()) { case COVER -> COVER; case HOLLOW -> HOLLOW; case COLUMN -> new int[] {0, 1, 2}; default -> SMALL; })[s.eighths() - 1];
	}
	static int somePlace(Micro.Family f) { return switch (f) { case COVER, HOLLOW -> 0; case CORNER -> 6; case STRIP -> 14; case COLUMN -> 26; }; }
	static int damage(Micro.Shape s) {
		if (s.equals(new Micro.Shape(Micro.Family.COVER, 1))) return 0;
		return CoverLib.coverValueToDamage(somePlace(s.family()), value(s) << 8) >> 8;
	}
	static final Map<Integer, Micro.Shape> BY_DAMAGE = new TreeMap<>();

	static long runs, diffs, accepted, total;
	static void place(int[] at, Micro.Shape[] with, int n, int wires, boolean jacket) {
		Micro.Shape[] parts = new Micro.Shape[29]; short[] covs = new short[29]; int mask = 0;
		for (int i = 0; i < n; i++) { parts[at[i]] = with[i]; covs[at[i]] = (short) (value(with[i]) << 8 | 5); mask |= 1 << at[i]; }
		boolean a = CoverLib.checkPlacement(mask, covs, wires, jacket), b = Micro.fits(parts, wires, jacket);
		runs++; if (a) accepted++;
		if (a != b && diffs++ < 5) System.out.println("  DIFF " + Arrays.toString(Arrays.copyOf(at, n)) + Arrays.toString(Arrays.copyOf(with, n)) + " wires=" + wires + " jacket=" + jacket + " original=" + a);
	}
	static void report(String what) { System.out.printf("%-44s cases=%,d accepted=%,d differences=%,d%n", what, runs, accepted, diffs); total += diffs; runs = diffs = accepted = 0; }

	public static void main(String[] x) {
		boolean sample = x.length == 1 && x[0].equals("--sample");
		if (x.length > 0 && !sample) throw new IllegalArgumentException(String.join(" ", x));
		for (Micro.Shape s : Micro.SHAPES) BY_DAMAGE.put(damage(s), s);
		System.out.println("shapes=" + Micro.SHAPES.size() + " damages=" + BY_DAMAGE.keySet());
		List<int[]> one = new ArrayList<>(); List<Micro.Shape> sh = new ArrayList<>();
		for (int p = 0; p < 29; p++) for (Micro.Shape s : Micro.SHAPES)
			if (s.family() == Micro.familyAt(p, false) || s.family() == Micro.familyAt(p, true)) {
				one.add(new int[] {p}); sh.add(s);
				float t = CoverLib.getThickness(p, value(s) << 8);
				if (t != s.eighths() / 8F || damage(s) != CoverLib.coverValueToDamage(p, value(s) << 8) >> 8) diffs++;
				runs++;
			}
		report("thickness and drop of each part");
		int n = one.size(); int[] at = new int[12]; Micro.Shape[] w = new Micro.Shape[12];
		for (int wires = 0; wires < 64; wires++) for (int j = 0; j < 2; j++) for (int a = 0; a < n; a++) {
			at[0] = one.get(a)[0]; w[0] = sh.get(a); place(at, w, 1, wires, j == 1);
			for (int b = a + 1; b < n; b++) { at[1] = one.get(b)[0]; if (at[1] == at[0]) continue; w[1] = sh.get(b); place(at, w, 2, wires, j == 1); }
		}
		report("1 and 2 parts, all wires, jacket");
		for (int a = 0; a < n; a++) for (int b = a + 1; b < n; b++) for (int c = b + 1; c < n; c++) {
			at[0] = one.get(a)[0]; at[1] = one.get(b)[0]; at[2] = one.get(c)[0];
			if (at[0] == at[1] || at[1] == at[2]) continue;
			w[0] = sh.get(a); w[1] = sh.get(b); w[2] = sh.get(c); place(at, w, 3, 0, false);
		}
		report("3 parts, every combination");
		Random r = new Random(1);
		for (int i = 0; i < (sample ? 300_000 : 6_000_000); i++) { // grown part by part, so that full blocks are reached
			int k = 0, used = 0, wires = r.nextInt(3) == 0 ? 1 << r.nextInt(6) | (r.nextBoolean() ? 1 << r.nextInt(6) : 0) : 0; boolean j = wires != 0 && r.nextBoolean();
			for (int t = 0; t < 14 && k < 10; t++) {
				int a = r.nextInt(n); if (r.nextInt(3) > 0 && sh.get(a).eighths() > 2) continue;
				int p = one.get(a)[0]; if ((used >> p & 1) != 0) continue;
				at[k] = p; w[k] = sh.get(a); long ok = accepted; place(at, w, k + 1, wires, j);
				if (accepted > ok) { k++; used |= 1 << p; }
			}
		}
		report("blocks grown at random up to 10 parts");

		double[] grid = sample ? new double[] {0, 0.2, 0.25, 0.5, 0.75, 1} : new double[] {0, 0.125, 0.2, 0.25, 0.3, 0.375, 0.5, 0.6, 0.625, 0.75, 0.8, 0.875, 1};
		for (Micro.Shape s : Micro.SHAPES) for (int face = 0; face < 6; face++) for (int hit = -1; hit < 32; hit++)
			for (double px : grid) for (double py : grid) for (double pz : grid) for (int deny = 0; deny < 4; deny++) {
				int d = deny; int[] calls = {0};
				CoverLib.can = (m, v) -> (d >> calls[0]++ & 1) == 0;
				HitResult h = new HitResult(0, 0, 0, face, new Vec3d(px, py, pz)); h.subHit = hit;
				HitResult got = CoverLib.getPlacement(null, h, damage(s) << 8 | 5);
				List<Micro.Try> tries = Micro.tries(s.family(), face, px, py, pz, hit);
				Micro.Try mine = null;
				for (int i = 0; i < tries.size(); i++) if ((d >> i & 1) == 0) { mine = tries.get(i); break; }
				runs++; if (got != null) accepted++;
				boolean same = got == null ? mine == null : mine != null && got.subHit == mine.place() && (got.x != 0 || got.y != 0 || got.z != 0) == mine.next();
				if (!same && diffs++ < 5) System.out.println("  DIFF " + s + " face=" + face + " hit=" + hit + " at " + px + "," + py + "," + pz + " deny=" + d + " mine=" + mine + " original=" + (got == null ? null : got.subHit));
			}
		report("place of a click");

		CoverRecipe rec = new CoverRecipe();
		List<Integer> all = new ArrayList<>(BY_DAMAGE.keySet());
		for (int i = 0; i < (sample ? 1_000_000 : 20_000_000); i++) {
			CraftingInventory inv = new CraftingInventory();
			int mode = i % 4, base = all.get(r.nextInt(31)), mat = r.nextInt(6);
			int cells = mode == 0 ? 1 : mode == 1 ? 1 + r.nextInt(2) : 2 + r.nextInt(8);
			boolean ring = mode == 3 && r.nextInt(4) == 0;
			for (int c = 0; c < 9; c++) {
				if (ring ? c == 4 : cells <= 0 || r.nextInt(9 - c) >= cells) continue;
				cells--;
				Micro.Shape bs = BY_DAMAGE.get(base);
				int dmg = ring || r.nextInt(3) > 0 ? base : damage(new Micro.Shape(bs.family(), 1 + r.nextInt(bs.family() == Micro.Family.COLUMN ? 3 : 7)));
				if (r.nextInt(40) == 0) dmg = all.get(r.nextInt(31));
				inv.g[c] = r.nextInt(15) == 0 && !ring ? new ItemStack(r.nextInt(10) == 0 ? 950 : mat, 1, 0) : new ItemStack(999, 1, dmg << 8 | (r.nextInt(60) == 0 ? 7 : mat));
			}
			if (mode == 1 || r.nextInt(50) == 0) { ItemStack saw = new ItemStack(990, 1, 0); saw.item = new ItemHandsaw(r.nextInt(3)); inv.g[r.nextInt(9)] = saw; }
			ItemStack o = rec.findResult(inv), m = craft(inv.g);
			runs++; if (o != null) accepted++;
			boolean same = o == null ? m == null : m != null && o.id == m.id && o.md == m.md && o.size == m.size;
			if (!same && diffs++ < 5) { StringBuilder s = new StringBuilder("  DIFF"); for (ItemStack g : inv.g) s.append(g == null ? " -" : " " + g.id + ":" + (g.md >> 8) + "/" + (g.md & 255)); System.out.println(s + " original=" + (o == null ? null : o.size + "x" + o.id + ":" + (o.md >> 8)) + " mine=" + (m == null ? null : m.size + "x" + m.id + ":" + (m.md >> 8))); }
		}
		report("crafting grids");
		System.exit(total == 0 ? 0 : 1);
	}

	/** The recipe as the new mod would write it: reads the grid, asks the engine. */
	static ItemStack craft(ItemStack[] g) {
		int saw = -1; List<Integer> pieces = new ArrayList<>();
		for (int c = 0; c < 9; c++) if (g[c] != null) { if (g[c].item instanceof ItemHandsaw) { if (saw >= 0) return null; saw = c; } else pieces.add(c); }
		if (pieces.isEmpty()) return null;
		int first = pieces.get(0); boolean micro = g[first].id == 999;
		Integer mat = micro ? (Integer) (g[first].md & 255) : CoverLib.getMaterial(g[first]);
		Micro.Shape s = micro ? BY_DAMAGE.get(g[first].md >> 8) : null;
		Micro.Result res;
		if (saw >= 0) {
			if (pieces.size() != 1 || mat == null || ((ItemHandsaw) g[saw].item).s < CoverLib.getHardness(mat)) return null;
			int dc = Math.abs(saw % 3 - first % 3), dr = Math.abs(saw / 3 - first / 3);
			if (dc + dr != 1) return null;
			res = Micro.cut(s, dc == 1);
		} else if (!micro) return null;
		else if (pieces.size() == 1) res = Micro.turn(s);
		else {
			int sum = 0; boolean equal = true;
			for (int c : pieces) {
				if (g[c].id != 999 || (g[c].md & 255) != mat) return null;
				Micro.Shape o = BY_DAMAGE.get(g[c].md >> 8);
				if (o.family() != s.family()) return null;
				equal &= o.equals(s); sum += o.eighths();
			}
			res = Micro.join(s.family(), pieces.size(), sum, s.eighths(), equal && pieces.size() == 8 && g[4] == null);
		}
		if (res == null) return null;
		return res.shape() == null ? new ItemStack(mat, res.count(), 0) : new ItemStack(999, res.count(), damage(res.shape()) << 8 | mat);
	}
}

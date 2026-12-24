import com.goodoldtimes.wirelessredstone.ether.NeedleRule;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule.Emitter;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule.Needle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Random;
import java.util.Set;

/**
 * Paints the triangulator's needle with the original and with NeedleRule at many angles and in every colour, and
 * swings both needles among the same emitters. Also counts the distinct drawings the original makes, which must be
 * as many as ours.
 *
 * <p>Only the needle: the spinning one is left to chance in the original and in ours, and is not compared.
 *
 * <p>With --sample, fewer angles and ticks: enough for a planted fault.
 */
public class Compare {
	private static long drawings;
	private static long wrongDrawings;
	private static final Set<String> DISTINCT = new HashSet<>();

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		Random random = new Random(1);
		int round = 200_000;
		for (int i = 0; i < round; i++) {
			draw((float) (i * Math.PI * 2 / round), -1);
		}
		// No colour, -1, and the 14 colours.
		for (int i = sample ? 100_000 : 3_000_000; i > 0; i--) {
			draw((float) ((random.nextDouble() - 0.5) * (i % 3 == 0 ? 4000 : 14)), i % 15 - 1);
		}
		// Every number near a quarter of the circle, where a whole line of the drawing goes over an edge.
		for (int quarter = -20; quarter <= 20; quarter++) {
			float up = (float) (quarter * Math.PI / 2);
			float down = up;
			for (int i = 0; i < 3000; i++) {
				draw(up, -1);
				draw(down, -1);
				up = Math.nextUp(up);
				down = Math.nextDown(down);
			}
		}
		System.out.println("drawings: cases=" + drawings + " differences=" + wrongDrawings);
		int missing = Math.abs(DISTINCT.size() - NeedleRule.FRAMES);
		System.out.println("distinct drawings: cases=" + DISTINCT.size() + " differences=" + missing);

		int ticks = sample ? 100_000 : 3_000_000;
		long wrongTicks = swing(random, ticks);
		System.out.println("ticks of the needle: cases=" + ticks + " differences=" + wrongTicks);
		System.exit(wrongDrawings + missing + wrongTicks == 0 ? 0 : 1);
	}

	private static void draw(float angle, int colour) {
		Arrays.fill(TriangTexManager.imageData, (byte) 0);
		RedstoneEther.colour = colour;
		RedstoneEtherAddonManager.angle = angle;
		TriangTexManager.writePointer(1);
		byte[] image = TriangTexManager.imageData;
		if (colour == -1) {
			DISTINCT.add(Arrays.toString(image));
		}
		byte[] pixels = NeedleRule.pixels(NeedleRule.frame(angle));
		drawings++;
		for (int i = 0; i < pixels.length; i++) {
			int theirs = (image[i * 4 + 3] & 255) << 24 | (image[i * 4] & 255) << 16 | (image[i * 4 + 1] & 255) << 8 | image[i * 4 + 2] & 255;
			int ours = pixels[i] == NeedleRule.EMPTY ? 0 : pixels[i] == NeedleRule.SIDE ? NeedleRule.sideColour(colour) : NeedleRule.tipColour(colour);
			if (theirs != ours) {
				if (wrongDrawings++ < 3) {
					System.out.println("  DIFF angle " + angle + " colour " + colour + " pixel " + i + ": original " + Integer.toHexString(theirs) + ", ours " + Integer.toHexString(ours));
				}
				return;
			}
		}
	}

	/** The player walks and turns among blocks and devices; now and then the frequency goes off or on. */
	private static long swing(Random random, int ticks) {
		PlayerEntity player = CoreUtils.mc.player;
		TriangFreqManager original = new TriangFreqManager(1);
		Needle ours = Needle.STILL;
		List<Emitter> emitters = new ArrayList<>();
		long wrong = 0;
		for (int tick = 0; tick < ticks; tick++) {
			if (tick % 40 == 0) {
				RedstoneEther.on = random.nextInt(6) > 0;
				RedstoneEther.blocks.clear();
				RedstoneEther.devices.clear();
				emitters.clear();
				for (int left = 1 + random.nextInt(4); left > 0; left--) {
					if (random.nextInt(3) > 0) {
						FreqChunkPosition block = new FreqChunkPosition(random.nextInt(200) - 100, random.nextInt(200) - 100);
						RedstoneEther.blocks.add(block);
					} else {
						WirelessTransmittingDevice device = new WirelessTransmittingDevice();
						device.position = new Vector3(random.nextDouble() * 60 - 30, 0, random.nextDouble() * 60 - 30);
						RedstoneEther.devices.add(device);
					}
				}
				// In the original's order, blocks and then devices: a sum of doubles depends on it.
				RedstoneEther.blocks.forEach(block -> emitters.add(new Emitter(block.x + 0.5, block.z + 0.5)));
				RedstoneEther.devices.forEach(device -> emitters.add(new Emitter(device.position.x, device.position.z)));
				player.x = random.nextDouble() * 100 - 50;
				player.z = random.nextDouble() * 100 - 50;
			}
			player.yaw += random.nextInt(8) == 0 ? random.nextFloat() * 400 - 200 : random.nextFloat() * 10 - 5;
			original.tickTriang(player);
			OptionalDouble direction = NeedleRule.direction(player.x, player.z, emitters);
			ours = RedstoneEther.on ? ours.turnedTo(NeedleRule.target(direction.orElseThrow(), player.yaw)) : ours.slowed();
			if (ours.angle() != original.getTriangAngle()) {
				if (wrong++ < 3) {
					System.out.println("  DIFF tick " + tick + ": original " + original.getTriangAngle() + ", ours " + ours.angle());
				}
			}
		}
		return wrong;
	}
}

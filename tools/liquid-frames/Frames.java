package frames;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import net.minecraft.client.render.texture.DynamicTexture;

/**
 * Runs the original's liquid effects, cut out of .reference/ by tools/liquid-frames.py, and writes every
 * frame they paint: 16 x 16 pixels of 4 bytes (red, green, blue, alpha), one frame per tick, no header.
 * Usage: java frames.Frames <seed> <ticks> <output folder> <effect class>...
 */
public final class Frames {
	private static Random chance;

	private Frames() {
	}

	/** Stands where the effects called {@code Math.random()}, so that two runs paint the same frames. */
	public static double random() {
		return chance.nextDouble();
	}

	public static void main(String[] args) throws IOException, ReflectiveOperationException {
		long seed = Long.parseLong(args[0]);
		int ticks = Integer.parseInt(args[1]);
		for (int i = 3; i < args.length; i++) {
			chance = new Random(seed);
			DynamicTexture effect = (DynamicTexture) Class.forName(args[i]).getDeclaredConstructor().newInstance();
			try (OutputStream out = Files.newOutputStream(Path.of(args[2], args[i] + ".raw"))) {
				for (int tick = 0; tick < ticks; tick++) {
					effect.tick();
					out.write(effect.pixels);
				}
			}
		}
	}
}

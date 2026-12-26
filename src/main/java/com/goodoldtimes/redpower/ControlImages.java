package com.goodoldtimes.redpower;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;

/** The two programs of the computer, read from the data packs of the server; an absent one is an empty array. */
public final class ControlImages {
	public static final Identifier BOOT = GoodOldTimes.id("redpower/boot.bin");
	public static final Identifier SYSTEM_DISK = GoodOldTimes.id("redpower/system_disk.img");

	private ControlImages() {
	}

	/** What a cold boot loads. */
	public static byte[] boot(MinecraftServer server) {
		return read(server, BOOT);
	}

	/** The content of the system disk. */
	public static byte[] systemDisk(MinecraftServer server) {
		return read(server, SYSTEM_DISK);
	}

	private static byte[] read(MinecraftServer server, Identifier id) {
		Optional<Resource> resource = server.getResourceManager().getResource(id);
		if (resource.isEmpty()) {
			return new byte[0];
		}
		try (InputStream in = resource.get().open()) {
			return in.readAllBytes();
		} catch (IOException e) {
			GoodOldTimes.LOGGER.warn("Could not read {}, the computer goes on without it", id, e);
			return new byte[0];
		}
	}
}

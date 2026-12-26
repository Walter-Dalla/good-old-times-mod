package com.goodoldtimes.redpower;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HexFormat;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.control.DiskRule;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * A blank disk as the drive reads and writes it: its sectors are a file of the world, named by its serial number, and its
 * name is a component of the stack. A file is open only while one sector is read or written, and none is ever deleted.
 */
final class DiskFiles implements DiskRule.DiskMedium {
	private static final String FOLDER = "redpower";

	private final ServerLevel level;
	private final ItemStack disk;

	private DiskFiles(ServerLevel level, ItemStack disk) {
		this.level = level;
		this.disk = disk;
	}

	/** Null for what is no disk, nothing among it. */
	static DiskRule.@Nullable DiskMedium of(ServerLevel level, ItemStack disk) {
		if (disk.is(RedPowerDisks.FORTH_BOOT_DISK)) {
			return new SystemDisk(level.getServer());
		}
		return disk.is(RedPowerDisks.FLOPPY_DISK) ? new DiskFiles(level, disk) : null;
	}

	@Override
	public String name() {
		return disk.getOrDefault(RedPowerDisks.LABEL, "");
	}

	@Override
	public void name(String name) {
		disk.set(RedPowerDisks.LABEL, name);
	}

	@Override
	public String serial() {
		String serial = disk.get(RedPowerDisks.SERIAL);
		if (serial != null) {
			return serial;
		}
		try {
			Files.createDirectories(folder());
			while (true) {
				String drawn = HexFormat.of().toHexDigits(level.getRandom().nextLong());
				Path file = file(drawn);
				if (file == null) {
					return "";
				}
				try {
					Files.createFile(file);
				} catch (FileAlreadyExistsException e) {
					// Another disk has it.
					continue;
				}
				disk.set(RedPowerDisks.SERIAL, drawn);
				return drawn;
			}
		} catch (IOException e) {
			return failed(e, "");
		}
	}

	@Override
	public boolean writable() {
		return true;
	}

	@Override
	public int read(int sector, byte[] buffer) {
		Path file = file(serial());
		if (file == null) {
			return 0;
		}
		try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
			ByteBuffer into = ByteBuffer.wrap(buffer, 0, DiskRule.SECTOR);
			long start = start(sector);
			while (into.hasRemaining() && channel.read(into, start + into.position()) > 0) {
				// The channel may give a sector in pieces.
			}
			return into.position();
		} catch (NoSuchFileException e) {
			// Somebody took the file away; the next write makes another.
			return 0;
		} catch (IOException e) {
			return failed(e, 0);
		}
	}

	@Override
	public boolean write(int sector, byte[] buffer) {
		Path file = file(serial());
		if (file == null) {
			return false;
		}
		try {
			Files.createDirectories(folder());
			try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
				ByteBuffer from = ByteBuffer.wrap(buffer, 0, DiskRule.SECTOR);
				long start = start(sector);
				while (from.hasRemaining()) {
					channel.write(from, start + from.position());
				}
			}
			return true;
		} catch (IOException e) {
			return failed(e, false);
		}
	}

	private static long start(int sector) {
		return (long) sector * DiskRule.SECTOR;
	}

	private Path folder() {
		return level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().resolve(FOLDER);
	}

	/** Null for a serial number that names no file: a stack may carry any text. */
	private @Nullable Path file(String serial) {
		Path folder = folder();
		return DiskRule.fileName(serial).map(name -> folder.resolve(name).normalize()).filter(file -> file.startsWith(folder)).orElse(null);
	}

	private static <T> T failed(IOException e, T answer) {
		GoodOldTimes.LOGGER.warn("A disk of the computer failed: {}", e.toString());
		return answer;
	}

	/** The disk with the system, the same for all: the image of the data packs, which nothing writes to. */
	private record SystemDisk(MinecraftServer server) implements DiskRule.DiskMedium {
		private static final String NAME = "System Disk";
		private static final String SERIAL = "0000000000000001";

		@Override
		public String name() {
			return NAME;
		}

		@Override
		public void name(String name) {
		}

		@Override
		public String serial() {
			return SERIAL;
		}

		@Override
		public boolean writable() {
			return false;
		}

		@Override
		public int read(int sector, byte[] buffer) {
			byte[] image = ControlImages.systemDisk(server);
			int start = Math.min(sector * DiskRule.SECTOR, image.length);
			int length = Math.min(image.length - start, DiskRule.SECTOR);
			System.arraycopy(image, start, buffer, 0, length);
			return length;
		}

		@Override
		public boolean write(int sector, byte[] buffer) {
			return false;
		}
	}
}

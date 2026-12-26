package com.goodoldtimes.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.redpower.BusLevel;
import com.goodoldtimes.redpower.ControlImages;
import com.goodoldtimes.redpower.DiskDriveBlock;
import com.goodoldtimes.redpower.DiskDriveBlockEntity;
import com.goodoldtimes.redpower.RedPowerDisks;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.control.DiskRule;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** The disk drive of the computer and its disks. */
public final class RedPowerDiskGameTests {
	static {
		RedPowerWireKit.register();
		RedPowerMicroKit.register();
	}

	private static final BlockPos DRIVE = new BlockPos(3, 1, 3);
	private static final int FAILED = 255;
	/** The command is done at the next tick of the drive. */
	private static final int DONE_IN = 2;
	/** The light of a command has gone out by then. */
	private static final int DARK_IN = 8;

	/** The coil and the motor come out of their grids, one at a time. */
	@GameTest
	public void coilAndMotorAreCrafted(GameTestHelper helper) {
		Item wire = RedPowerMaterials.FINE_COPPER_WIRE;
		Item bars = Items.IRON_BARS;
		Item iron = Items.IRON_INGOT;
		Item coil = RedPowerMaterials.COPPER_COIL;
		isCrafted(helper, coil, wire, bars, wire, bars, iron, bars, wire, bars, wire);
		isCrafted(helper, RedPowerMaterials.BLULECTRIC_MOTOR, iron, coil, iron, iron, coil, iron, iron, RedPowerMaterials.BLUE_ALLOY_INGOT, iron);
		helper.succeed();
	}

	/** The label takes the place of the item's name, an empty one too. */
	@GameTest
	public void diskShowsItsLabel(GameTestHelper helper) {
		for (Item disk : List.of(RedPowerDisks.FLOPPY_DISK, RedPowerDisks.FORTH_BOOT_DISK)) {
			ItemStack stack = new ItemStack(disk);
			helper.assertValueEqual(stack.getHoverName(), Component.translatable(disk.getDescriptionId()), "name without a label");
			stack.set(RedPowerDisks.LABEL, "Notes 1");
			helper.assertValueEqual(stack.getHoverName().getString(), "Notes 1", "name with a label");
			stack.set(RedPowerDisks.LABEL, "");
			helper.assertValueEqual(stack.getHoverName().getString(), "", "name with an empty label");
		}
		helper.succeed();
	}

	/** Each disk is alone in its slot, blank ones too. */
	@GameTest
	public void disksDoNotStack(GameTestHelper helper) {
		helper.assertValueEqual(new ItemStack(RedPowerDisks.FLOPPY_DISK).getMaxStackSize(), 1, "blank disks in a stack");
		helper.assertValueEqual(new ItemStack(RedPowerDisks.FORTH_BOOT_DISK).getMaxStackSize(), 1, "system disks in a stack");
		helper.succeed();
	}

	/** A blank disk is planks around an iron ingot; a used one with redstone makes a system disk with nothing of the old one. */
	@GameTest
	public void disksAreCrafted(GameTestHelper helper) {
		Item plank = Items.OAK_PLANKS;
		isCrafted(helper, RedPowerDisks.FLOPPY_DISK, plank, plank, plank, plank, Items.AIR, plank, plank, Items.IRON_INGOT, plank);
		ItemStack used = new ItemStack(RedPowerDisks.FLOPPY_DISK);
		used.set(RedPowerDisks.LABEL, "Notes 1");
		used.set(RedPowerDisks.SERIAL, "0123456789abcdef");
		ItemStack system = crafted(helper, CraftingInput.of(2, 1, List.of(used, new ItemStack(Items.REDSTONE))));
		helper.assertTrue(ItemStack.matches(system, new ItemStack(RedPowerDisks.FORTH_BOOT_DISK)), "a used disk and redstone give " + system);
		helper.succeed();
	}

	/** A click with a disk puts it in, one without takes it out through the front; sneaking changes only the second. */
	@GameTest
	public void driveTakesAndReturnsADisk(GameTestHelper helper) {
		DiskDriveBlockEntity drive = drive(helper);
		ServerPlayer player = RedPowerMicroKit.player(helper, GameType.SURVIVAL);
		ItemStack first = labelled("first");

		helper.assertTrue(click(helper, player, first.copy()).isEmpty(), "the disk stayed in the hand");
		helper.assertTrue(ItemStack.matches(drive.getItem(0), first), "in the drive is " + drive.getItem(0));
		shows(helper, true, false);

		player.setShiftKeyDown(true);
		click(helper, player, ItemStack.EMPTY);
		helper.assertFalse(drive.isEmpty(), "a sneaking player took the disk out");
		player.setShiftKeyDown(false);

		// With another disk in hand the first comes out, and the other stays in the hand.
		ItemStack kept = click(helper, player, labelled("second"));
		helper.assertTrue(ItemStack.matches(kept, labelled("second")), "in the hand is " + kept);
		helper.assertTrue(drive.isEmpty(), "the disk did not come out");
		shows(helper, false, false);
		ItemEntity out = onlyItem(helper);
		helper.assertTrue(ItemStack.matches(out.getItem(), first), "out came " + out.getItem());
		helper.assertTrue(helper.absolutePos(DRIVE.north()).equals(out.blockPosition()), "the disk came out at " + out.blockPosition());
		helper.assertTrue(out.getDeltaMovement().distanceTo(new Vec3(0, 0, -0.3)) < 1.0E-6, "it moves by " + out.getDeltaMovement());
		helper.assertTrue(out.hasPickUpDelay(), "it can be picked up at once");
		out.discard();

		// In creative the disk leaves the hand too, and also for a sneaking player.
		player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
		for (boolean sneaking : new boolean[] {false, true}) {
			player.setShiftKeyDown(sneaking);
			helper.assertTrue(click(helper, player, first.copy()).isEmpty(), "the disk stayed in a creative hand, sneaking " + sneaking);
			helper.assertTrue(ItemStack.matches(drive.getItem(0), first), "in the drive is " + drive.getItem(0));
			drive.clearContent();
		}
		helper.succeed();
	}

	/** At work the drive keeps its disk, and an empty drive lets the click go to the item in hand. */
	@GameTest
	public void driveAtWorkKeepsItsDisk(GameTestHelper helper) {
		DiskDriveBlockEntity drive = drive(helper);
		drive.setItem(0, new ItemStack(RedPowerDisks.FORTH_BOOT_DISK));
		ServerPlayer player = RedPowerMicroKit.player(helper, GameType.SURVIVAL);
		drive.write(DiskRule.COMMAND, DiskRule.READ_NAME);
		helper.startSequence()
				.thenExecuteAfter(DONE_IN, () -> {
					shows(helper, true, true);
					click(helper, player, ItemStack.EMPTY);
					helper.assertFalse(drive.isEmpty(), "the disk came out of a drive at work");
				})
				.thenExecuteAfter(DARK_IN, () -> {
					shows(helper, true, false);
					click(helper, player, ItemStack.EMPTY);
					helper.assertTrue(drive.isEmpty(), "the disk did not come out");
					click(helper, player, new ItemStack(Items.STONE));
					helper.assertBlockPresent(Blocks.STONE, DRIVE.above());
				})
				.thenSucceed();
	}

	/** Pipes put in and take out by the slot; what is no disk is thrown out, and a command finds the drive empty. */
	@GameTest
	public void driveThrowsOutWhatIsNoDisk(GameTestHelper helper) {
		DiskDriveBlockEntity drive = drive(helper);
		drive.setItem(0, new ItemStack(Items.COBBLESTONE, 5));
		drive.write(DiskRule.COMMAND, DiskRule.READ_NAME);
		helper.runAfterDelay(DONE_IN, () -> {
			helper.assertTrue(drive.isEmpty(), "the cobblestone stayed");
			ItemStack out = onlyItem(helper).getItem();
			helper.assertTrue(out.is(Items.COBBLESTONE) && out.getCount() == 5, "out came " + out);
			helper.assertValueEqual(drive.read(DiskRule.COMMAND), FAILED, "command without a disk");
			shows(helper, false, false);
			helper.succeed();
		});
	}

	/** A sector goes to the file and comes back, with a reload before the reading is done; the registers come back too. */
	@GameTest
	public void sectorWrittenIsReadBackAfterAReload(GameTestHelper helper) {
		DiskDriveBlockEntity drive = drive(helper);
		drive.setItem(0, new ItemStack(RedPowerDisks.FLOPPY_DISK));
		deleteFileAtTheEnd(helper, drive);
		drive.address(9);
		byte[] sector = new byte[DiskRule.SECTOR];
		for (int i = 0; i < sector.length; i++) {
			sector[i] = (byte) (i * 7 + 131);
			drive.write(i, sector[i] & 0xFF);
		}
		command(drive, DiskRule.WRITE_SECTOR, 3);
		helper.startSequence()
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(drive.read(DiskRule.COMMAND), DiskRule.DONE, "writing");
					byte[] file = bytes(file(helper, serial(drive)));
					helper.assertValueEqual(file.length, 4 * DiskRule.SECTOR, "length of the file");
					helper.assertTrue(Arrays.equals(Arrays.copyOfRange(file, 3 * DiskRule.SECTOR, file.length), sector), "the file has other bytes");
					drive.write(0, 77);
					drive.write(1, 0);
					command(drive, DiskRule.READ_SECTOR, 3);

					DiskDriveBlockEntity loaded = reload(helper, drive);
					helper.assertTrue(ItemStack.matches(loaded.getItem(0), drive.getItem(0)), "the disk is " + loaded.getItem(0));
					helper.assertValueEqual(loaded.address(), 9, "address");
					for (int register = 0; register <= DiskRule.COMMAND; register++) {
						helper.assertValueEqual(loaded.read(register), drive.read(register), "register " + register);
					}
				})
				.thenExecuteAfter(DONE_IN, () -> {
					DiskDriveBlockEntity loaded = helper.getBlockEntity(DRIVE, DiskDriveBlockEntity.class);
					helper.assertValueEqual(loaded.read(DiskRule.COMMAND), DiskRule.DONE, "reading");
					helper.assertTrue(Arrays.equals(buffer(loaded), sector), "other bytes were read");
					// The light, with some ticks left, goes on after a reload and then out.
					shows(helper, true, true);
					reload(helper, loaded);
				})
				.thenExecuteAfter(1, () -> shows(helper, true, true))
				.thenExecuteAfter(DARK_IN, () -> shows(helper, true, false))
				.thenSucceed();
	}

	/** The first command that needs the file gives the disk its number, a reading as well as a writing. */
	@GameTest
	public void blankDiskGetsItsSerialOnTheFirstWrite(GameTestHelper helper) {
		DiskDriveBlockEntity writer = drive(helper);
		DiskDriveBlockEntity reader = drive(helper, DRIVE.east(2));
		DiskDriveBlockEntity named = drive(helper, DRIVE.west(2));
		for (DiskDriveBlockEntity drive : List.of(writer, reader, named)) {
			drive.setItem(0, new ItemStack(RedPowerDisks.FLOPPY_DISK));
			deleteFileAtTheEnd(helper, drive);
		}
		command(writer, DiskRule.WRITE_SECTOR, 0);
		command(reader, DiskRule.READ_SECTOR, 0);
		text(named, "Notes");
		command(named, DiskRule.WRITE_NAME, 0);
		helper.startSequence()
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(writer.read(DiskRule.COMMAND), DiskRule.DONE, "writing");
					helper.assertValueEqual(bytes(file(helper, serial(writer))).length, DiskRule.SECTOR, "length of the written file");
					helper.assertValueEqual(reader.read(DiskRule.COMMAND), FAILED, "reading a disk with nothing on it");
					helper.assertValueEqual(bytes(file(helper, serial(reader))).length, 0, "length of the file read");
					helper.assertFalse(serial(writer).equals(serial(reader)), "two disks have one serial number");
					helper.assertValueEqual(named.getItem(0).getHoverName().getString(), "Notes", "name of the disk");
					helper.assertFalse(named.getItem(0).has(RedPowerDisks.SERIAL), "naming a disk gave it a serial number");
					command(named, DiskRule.READ_SERIAL, 0);
					// Somebody deletes the file of a disk.
					delete(file(helper, serial(writer)));
					command(writer, DiskRule.READ_SECTOR, 0);
				})
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(text(named), serial(named), "serial number shown");
					helper.assertTrue(Files.exists(file(helper, serial(named))), "asking for the number made no file");
					helper.assertValueEqual(writer.read(DiskRule.COMMAND), FAILED, "reading a disk whose file is gone");
					command(writer, DiskRule.WRITE_SECTOR, 0);
				})
				.thenExecuteAfter(DONE_IN, () -> helper.assertValueEqual(bytes(file(helper, serial(writer))).length, DiskRule.SECTOR, "length of the new file"))
				.thenSucceed();
	}

	/** A forged serial number names no file: reading and writing fail, and nothing appears where it points. */
	@GameTest(maxTicks = 100)
	public void diskWithABadSerialIsNotRead(GameTestHelper helper) {
		DiskDriveBlockEntity drive = drive(helper);
		var sequence = helper.startSequence();
		for (String serial : List.of("../../x", "0123456789abcde", "0123456789ABCDEF", "/../../../forged", "")) {
			for (int command : new int[] {DiskRule.READ_SECTOR, DiskRule.WRITE_SECTOR}) {
				sequence.thenExecute(() -> {
					ItemStack disk = new ItemStack(RedPowerDisks.FLOPPY_DISK);
					disk.set(RedPowerDisks.SERIAL, serial);
					drive.setItem(0, disk);
					command(drive, command, 0);
				}).thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(drive.read(DiskRule.COMMAND), FAILED, "command " + command + " with the serial " + serial);
					helper.assertValueEqual(serial(drive), serial, "serial number after the command");
					Path folder = folder(helper);
					for (Path path : List.of(file(helper, serial), folder.resolve(serial), folder.resolve(serial + ".img"))) {
						Path place = path.normalize();
						helper.assertTrue(place.equals(folder) || !Files.exists(place), "there is a file at " + place);
					}
				});
			}
		}
		sequence.thenSucceed();
	}

	/** The system disk gives the image of the data pack and its own name and number, and refuses both writings. */
	@GameTest(maxTicks = 100)
	public void systemDiskIsReadOnly(GameTestHelper helper) {
		DiskDriveBlockEntity drive = drive(helper);
		drive.setItem(0, new ItemStack(RedPowerDisks.FORTH_BOOT_DISK));
		byte[] image = ControlImages.systemDisk(helper.getLevel().getServer());
		helper.assertTrue(image.length > 2 * DiskRule.SECTOR, "the image has " + image.length + " bytes");
		command(drive, DiskRule.READ_SECTOR, 1);
		helper.startSequence()
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(drive.read(DiskRule.COMMAND), DiskRule.DONE, "reading");
					helper.assertTrue(Arrays.equals(buffer(drive), Arrays.copyOfRange(image, DiskRule.SECTOR, 2 * DiskRule.SECTOR)), "other bytes were read");
					command(drive, DiskRule.READ_SECTOR, DiskRule.LAST_SECTOR);
				})
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(drive.read(DiskRule.COMMAND), FAILED, "reading beyond the image");
					command(drive, DiskRule.WRITE_SECTOR, 1);
				})
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(drive.read(DiskRule.COMMAND), FAILED, "writing");
					text(drive, "Mine");
					command(drive, DiskRule.WRITE_NAME, 0);
				})
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(drive.read(DiskRule.COMMAND), FAILED, "naming");
					command(drive, DiskRule.READ_NAME, 0);
				})
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(text(drive), "System Disk", "name");
					command(drive, DiskRule.READ_SERIAL, 0);
				})
				.thenExecuteAfter(DONE_IN, () -> {
					helper.assertValueEqual(text(drive), "0000000000000001", "serial number");
					helper.assertTrue(ItemStack.matches(drive.getItem(0), new ItemStack(RedPowerDisks.FORTH_BOOT_DISK)), "the disk is now " + drive.getItem(0));
				})
				.thenSucceed();
	}

	/** The disk falls with the drive, as it was. */
	@GameTest
	public void breakingTheDriveDropsTheDisk(GameTestHelper helper) {
		DiskDriveBlockEntity drive = drive(helper);
		ItemStack disk = labelled("kept");
		disk.set(RedPowerDisks.SERIAL, "0123456789abcdef");
		drive.setItem(0, disk.copy());
		helper.getLevel().destroyBlock(helper.absolutePos(DRIVE), true);
		List<ItemStack> dropped = RedPowerMicroKit.dropped(helper);
		helper.assertValueEqual(dropped.size(), 2, "stacks on the ground");
		helper.assertTrue(dropped.stream().anyMatch(stack -> ItemStack.matches(stack, disk)), "the disk is not in " + dropped);
		helper.assertTrue(dropped.stream().anyMatch(stack -> stack.is(RedPowerDisks.DISK_DRIVE_ITEM)), "the drive is not in " + dropped);
		helper.succeed();
	}

	/** Through a ribbon cable the drive answers at address 2, and at another once it was given one. */
	@GameTest
	public void driveAnswersThroughARibbonCable(GameTestHelper helper) {
		BlockPos cable = DRIVE.west();
		RedPowerWireKit.onStone(helper, cable, WireKind.RIBBON, RedPowerWireKit.NO_COLOUR);
		DiskDriveBlockEntity drive = drive(helper);
		BlockPos asking = helper.absolutePos(cable.west());
		helper.assertTrue(BusLevel.find(helper.getLevel(), asking, 2) == drive, "nobody answers at address 2");
		drive.address(5);
		helper.assertTrue(BusLevel.find(helper.getLevel(), asking, 2) == null, "somebody still answers at address 2");
		helper.assertTrue(BusLevel.find(helper.getLevel(), asking, 5) == drive, "nobody answers at address 5");
		helper.succeed();
	}

	/** Fixed seeds, so the counts are always the same: of 2000 chests 1066 have a disk, give or take 22, and 320 two or more, give or take 16. */
	@GameTest
	public void dungeonChestCanHoldTheSystemDisk(GameTestHelper helper) {
		LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(DRIVE)))
				.create(LootContextParamSets.CHEST);
		int one = 0;
		int more = 0;
		for (long seed = 1; seed <= 2000; seed++) {
			int disks = table.getRandomItems(params, seed).stream().filter(stack -> stack.is(RedPowerDisks.FORTH_BOOT_DISK)).mapToInt(ItemStack::getCount).sum();
			one += disks >= 1 ? 1 : 0;
			more += disks >= 2 ? 1 : 0;
		}
		helper.assertTrue(one >= 990 && one <= 1140, "chests with a system disk, of 2000: " + one);
		helper.assertTrue(more >= 260 && more <= 380, "chests with two system disks or more, of 2000: " + more);
		helper.succeed();
	}

	/** The front looks at who places the drive. */
	@GameTest
	public void driveFacesThePlayer(GameTestHelper helper) {
		ServerPlayer player = RedPowerMicroKit.player(helper, GameType.SURVIVAL);
		for (Direction looks : List.of(Direction.NORTH, Direction.WEST)) {
			helper.setBlock(DRIVE.below(), Blocks.STONE);
			player.setYRot(looks.toYRot());
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RedPowerDisks.DISK_DRIVE_ITEM));
			RedPowerMicroKit.click(helper, player, DRIVE.below(), Direction.UP, new Vec3(0.5, 1, 0.5));
			helper.assertBlockPresent(RedPowerDisks.DISK_DRIVE, DRIVE);
			helper.assertValueEqual(helper.getBlockState(DRIVE).getValue(DiskDriveBlock.FACING), looks.getOpposite(), "the front");
			helper.setBlock(DRIVE, Blocks.AIR);
		}
		helper.succeed();
	}

	private static DiskDriveBlockEntity drive(GameTestHelper helper) {
		return drive(helper, DRIVE);
	}

	/** A drive with its front to the north. */
	private static DiskDriveBlockEntity drive(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, RedPowerDisks.DISK_DRIVE.defaultBlockState().setValue(DiskDriveBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(pos, DiskDriveBlockEntity.class);
	}

	private static ItemStack labelled(String label) {
		ItemStack disk = new ItemStack(RedPowerDisks.FLOPPY_DISK);
		disk.set(RedPowerDisks.LABEL, label);
		return disk;
	}

	/** Clicks on the top of the drive with a stack; returns what is in the hand then. */
	private static ItemStack click(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
		RedPowerMicroKit.click(helper, player, stack, DRIVE, Direction.UP, new Vec3(0.5, 1.0, 0.5));
		return player.getItemInHand(InteractionHand.MAIN_HAND);
	}

	private static ItemEntity onlyItem(GameTestHelper helper) {
		List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1));
		helper.assertValueEqual(items.size(), 1, "items on the ground");
		return items.getFirst();
	}

	private static void shows(GameTestHelper helper, boolean disk, boolean active) {
		helper.assertBlockProperty(DRIVE, DiskDriveBlock.DISK, disk);
		helper.assertBlockProperty(DRIVE, DiskDriveBlock.ACTIVE, active);
	}

	private static void command(DiskDriveBlockEntity drive, int command, int sector) {
		drive.write(DiskRule.SECTOR_LOW, sector & 0xFF);
		drive.write(DiskRule.SECTOR_HIGH, sector >> 8);
		drive.write(DiskRule.COMMAND, command);
	}

	/** Puts a text in the buffer, with the rest at 0. */
	private static void text(DiskDriveBlockEntity drive, String text) {
		byte[] letters = Arrays.copyOf(text.getBytes(StandardCharsets.US_ASCII), DiskRule.SECTOR);
		for (int i = 0; i < letters.length; i++) {
			drive.write(i, letters[i]);
		}
	}

	private static String text(DiskDriveBlockEntity drive) {
		return new String(buffer(drive), StandardCharsets.US_ASCII).replace("\0", "");
	}

	private static byte[] buffer(DiskDriveBlockEntity drive) {
		byte[] buffer = new byte[DiskRule.SECTOR];
		for (int i = 0; i < buffer.length; i++) {
			buffer[i] = (byte) drive.read(i);
		}
		return buffer;
	}

	/** Puts in the place of the drive what its save gives. */
	private static DiskDriveBlockEntity reload(GameTestHelper helper, DiskDriveBlockEntity drive) {
		CompoundTag tag = drive.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(drive.getBlockPos(), drive.getBlockState(), tag, helper.getLevel().registryAccess());
		helper.getLevel().setBlockEntity(loaded);
		return (DiskDriveBlockEntity) loaded;
	}

	private static String serial(DiskDriveBlockEntity drive) {
		return drive.getItem(0).getOrDefault(RedPowerDisks.SERIAL, "none");
	}

	private static Path folder(GameTestHelper helper) {
		return helper.getLevel().getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().resolve("redpower");
	}

	private static Path file(GameTestHelper helper, String serial) {
		return folder(helper).resolve("disk_" + serial + ".img");
	}

	private static void deleteFileAtTheEnd(GameTestHelper helper, DiskDriveBlockEntity drive) {
		ItemStack disk = drive.getItem(0);
		helper.runBeforeTestEnd(() -> delete(file(helper, disk.getOrDefault(RedPowerDisks.SERIAL, "none"))));
	}

	private static void delete(Path file) {
		try {
			Files.deleteIfExists(file);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static byte[] bytes(Path file) {
		try {
			return Files.exists(file) ? Files.readAllBytes(file) : new byte[0];
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void isCrafted(GameTestHelper helper, Item expected, Item... grid) {
		ItemStack result = crafted(helper, CraftingInput.of(3, 3, List.of(grid).stream().map(ItemStack::new).toList()));
		helper.assertTrue(result.is(expected) && result.getCount() == 1, "the grid of " + expected + " gives " + result);
	}

	private static ItemStack crafted(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}
}

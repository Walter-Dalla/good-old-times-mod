package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.click;
import static com.goodoldtimes.gametest.RedPowerMicroKit.heard;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;
import static com.goodoldtimes.gametest.RedPowerMicroKit.stack;

import java.util.List;
import java.util.Map;

import com.goodoldtimes.buildcraft.BlueprintBlockRules;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the placing of microblocks, by the game's own handling of a right click. */
public class RedPowerMicroPlaceGameTests {
	private static final BlockPos STONE = new BlockPos(3, 3, 3);
	private static final BlockPos ABOVE = STONE.above();
	private static final BlockPos COPY = new BlockPos(5, 3, 3);
	private static final Vec3 TOP_MIDDLE = new Vec3(0.5, 1.0, 0.5);
	private static final Vec3 TOP_EAST_EDGE = new Vec3(0.9, 1.0, 0.5);
	private static final Vec3 TOP_SOUTH_EAST_CORNER = new Vec3(0.9, 1.0, 0.9);
	/** Places: the faces, two edges of the east side and the corner of the bottom, the south and the east. */
	private static final int BOTTOM = 0;
	private static final int TOP = 1;
	private static final int EAST = 5;
	private static final int BOTTOM_EAST = 17;
	private static final int TOP_EAST = 25;
	private static final int BOTTOM_SOUTH_EAST = 9;

	static {
		RedPowerMicroKit.register();
	}

	private static Vec3 middleOf(Direction face) {
		return new Vec3(0.5 + face.getStepX() * 0.5, 0.5 + face.getStepY() * 0.5, 0.5 + face.getStepZ() * 0.5);
	}

	@GameTest
	public void aCoverGoesOnEachFaceOfABlock(GameTestHelper helper) {
		helper.setBlock(STONE, Blocks.STONE);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (Direction face : Direction.values()) {
			ItemStack left = click(helper, player, stack("cover_1", "dirt", 2), STONE, face, middleOf(face));
			helper.assertValueEqual(left.getCount(), 1, "items left after the click on " + face);
			helper.assertValueEqual(host(helper, STONE.relative(face)).parts(),
					Map.of(face.getOpposite().get3DDataValue(), part("cover_1", "dirt")), "parts beside the face " + face);
		}
		helper.succeed();
	}

	@GameTest
	public void thePointOfTheFaceChoosesTheRegion(GameTestHelper helper) {
		helper.setBlock(STONE, Blocks.STONE);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		click(helper, player, stack("strip_1", "stone", 1), STONE, Direction.UP, TOP_EAST_EDGE);
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(BOTTOM_EAST, part("strip_1", "stone")), "the strip near an edge");
		helper.setBlock(ABOVE, Blocks.AIR);
		click(helper, player, stack("corner_1", "stone", 1), STONE, Direction.UP, TOP_SOUTH_EAST_CORNER);
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(BOTTOM_SOUTH_EAST, part("corner_1", "stone")), "the corner near a corner");
		helper.setBlock(ABOVE, Blocks.AIR);
		click(helper, player, stack("cover_1", "stone", 1), STONE, Direction.UP, TOP_EAST_EDGE);
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(EAST, part("cover_1", "stone")), "the cover near an edge");
		helper.succeed();
	}

	/** Clicked on its upper side, a cover on the bottom sends the strip to its own edge, which is taken, and then to the top one. */
	@GameTest
	public void aPartThatDoesNotFitGoesToTheNextPlace(GameTestHelper helper) {
		put(helper, ABOVE, BOTTOM, part("cover_1", "dirt"));
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		ItemStack left = click(helper, player, stack("strip_1", "stone", 1), ABOVE, Direction.UP, new Vec3(0.9, 0.125, 0.5));
		helper.assertTrue(left.isEmpty(), "the strip was not used up");
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(BOTTOM, part("cover_1", "dirt"), TOP_EAST, part("strip_1", "stone")),
				"parts of the clicked block");
		helper.succeed();
	}

	@GameTest
	public void aSecondCoverOnAFaceIsRefused(GameTestHelper helper) {
		put(helper, ABOVE, BOTTOM, part("cover_1", "dirt")).add(TOP, part("cover_1", "dirt"));
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		ItemStack left = click(helper, player, stack("cover_1", "stone", 3), ABOVE, Direction.UP, new Vec3(0.5, 0.125, 0.5));
		helper.assertValueEqual(left.getCount(), 3, "items left");
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(BOTTOM, part("cover_1", "dirt"), TOP, part("cover_1", "dirt")), "parts");
		helper.assertBlockPresent(Blocks.AIR, ABOVE.above());
		helper.succeed();
	}

	@GameTest
	public void inCreativeNothingIsUsedUp(GameTestHelper helper) {
		helper.setBlock(STONE, Blocks.STONE);
		ItemStack left = click(helper, player(helper, GameType.CREATIVE), stack("cover_1", "dirt", 1), STONE, Direction.UP, TOP_MIDDLE);
		helper.assertValueEqual(left.getCount(), 1, "items left");
		helper.assertTrue(isHost(helper, ABOVE), "nothing was placed");
		helper.succeed();
	}

	@GameTest
	public void grassGivesItsPlace(GameTestHelper helper) {
		helper.setBlock(STONE, Blocks.GRASS_BLOCK);
		helper.setBlock(ABOVE, Blocks.SHORT_GRASS);
		click(helper, player(helper, GameType.SURVIVAL), stack("cover_1", "dirt", 1), STONE, Direction.UP, TOP_MIDDLE);
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(BOTTOM, part("cover_1", "dirt")), "parts in the place of the grass");
		helper.succeed();
	}

	@GameTest
	public void aCreatureInThePlaceOfThePartStopsANewBlock(GameTestHelper helper) {
		helper.setBlock(STONE, Blocks.STONE);
		helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, new Vec3(3.5, 4.0, 3.5));
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		ItemStack left = click(helper, player, stack("cover_1", "dirt", 1), STONE, Direction.UP, TOP_MIDDLE);
		helper.assertValueEqual(left.getCount(), 1, "items left with a chicken in the place");
		helper.assertFalse(isHost(helper, ABOVE), "the cover went into the chicken");
		left = click(helper, player, stack("corner_1", "dirt", 1), STONE, Direction.UP, TOP_SOUTH_EAST_CORNER);
		helper.assertTrue(left.isEmpty(), "the corner does not touch the chicken and was refused");
		helper.succeed();
	}

	@GameTest
	public void aSneakingPlayerPlacesOnAChest(GameTestHelper helper) {
		helper.setBlock(STONE, Blocks.CHEST);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		click(helper, player, stack("cover_1", "dirt", 1), STONE, Direction.NORTH, middleOf(Direction.NORTH));
		helper.assertTrue(player.containerMenu instanceof ChestMenu, "the chest did not open for a standing player");
		helper.assertFalse(isHost(helper, STONE.north()), "a standing player placed on a chest");
		player.closeContainer();
		player.setShiftKeyDown(true);
		click(helper, player, stack("cover_1", "dirt", 1), STONE, Direction.NORTH, middleOf(Direction.NORTH));
		helper.assertFalse(player.containerMenu instanceof ChestMenu, "the chest opened for a sneaking player");
		helper.assertTrue(isHost(helper, STONE.north()), "a sneaking player did not place on a chest");
		helper.succeed();
	}

	@GameTest
	public void anEmptyMicroblockLeavesOnANeighbourChange(GameTestHelper helper) {
		helper.setBlock(ABOVE, RedPowerMicro.BLOCK);
		helper.assertTrue(isHost(helper, ABOVE), "the empty block left at once");
		helper.setBlock(STONE, Blocks.STONE);
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Blocks.AIR, ABOVE);
			helper.assertTrue(RedPowerMicroKit.dropped(helper).isEmpty(), "it dropped " + RedPowerMicroKit.dropped(helper));
			helper.succeed();
		});
	}

	/** The sound of stone for every material, higher or lower as the material's block is: metal 1.5, stone 1. */
	@GameTest
	public void aPartIsPlacedWithTheSoundOfStoneAtThePitchOfItsMaterial(GameTestHelper helper) {
		helper.setBlock(STONE, Blocks.STONE);
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer player = RedPowerMicroKit.recordedPlayer(helper, GameType.SURVIVAL, sent);
		player.snapTo(helper.absoluteVec(new Vec3(0.5, 1.0, 0.5)));
		// What is sent within a tick may leave only at its end.
		helper.runAfterDelay(2, () -> {
			click(helper, player, stack("cover_1", "stone", 1), STONE, Direction.UP, middleOf(Direction.UP));
			click(helper, player, stack("cover_1", "gold", 1), STONE, Direction.EAST, middleOf(Direction.EAST));
		});
		helper.runAfterDelay(4, () -> {
			assertPlacingSound(helper, sent, "stone", Direction.UP, 0.8F);
			assertPlacingSound(helper, sent, "gold", Direction.EAST, 1.2F);
			helper.succeed();
		});
	}

	/** The packet gives its place as a float, and a test may run millions of blocks out, where a float has no eighths. */
	private static boolean isNear(double sound, double middle) {
		return Math.abs(sound - middle) < 0.2 + Math.ulp((float) middle);
	}

	private static void assertPlacingSound(GameTestHelper helper, EmbeddedChannel sent, String material, Direction face, float pitch) {
		helper.assertTrue(isHost(helper, STONE.relative(face)), "no cover of " + material);
		Vec3 middle = Vec3.atCenterOf(helper.absolutePos(STONE.relative(face)));
		List<ClientboundSoundPacket> sounds = sent.outboundMessages().stream().filter(ClientboundSoundPacket.class::isInstance)
				.map(ClientboundSoundPacket.class::cast).filter(sound -> isNear(sound.getX(), middle.x) && isNear(sound.getY(), middle.y)
						&& isNear(sound.getZ(), middle.z)).toList();
		helper.assertValueEqual(sounds.size(), 1, "sounds of a cover of " + material);
		ClientboundSoundPacket sound = sounds.getFirst();
		helper.assertValueEqual(sound.getSound().value().location(), Identifier.withDefaultNamespace("block.stone.place"), "sound of " + material);
		helper.assertValueEqual(sound.getVolume(), 1.0F, "volume of " + material);
		helper.assertValueEqual(sound.getPitch(), pitch, "pitch of " + material);
	}

	/** Two parts at {@code STONE}, to be copied beside a block that answers every notice. */
	private static Map<Integer, MicroPart> original(GameTestHelper helper) {
		put(helper, STONE, BOTTOM, part("cover_1", "dirt")).add(TOP, part("cover_2", "stone"));
		helper.setBlock(COPY.below(), RedPowerMicroKit.ANSWERER);
		return Map.of(BOTTOM, part("cover_1", "dirt"), TOP, part("cover_2", "stone"));
	}

	private static void assertCopied(GameTestHelper helper, Map<Integer, MicroPart> parts) {
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(isHost(helper, COPY), "the copy is gone");
			helper.assertValueEqual(host(helper, COPY).parts(), parts, "parts of the copy");
			helper.succeed();
		});
	}

	@GameTest
	public void aBuilderSetsAMicroblockWithItsParts(GameTestHelper helper) {
		Map<Integer, MicroPart> parts = original(helper);
		ServerLevel level = helper.getLevel();
		BlueprintBlockRules.build(BlueprintBlockRules.capture(level, helper.absolutePos(STONE)), level, helper.absolutePos(COPY));
		assertCopied(helper, parts);
	}

	@GameTest
	public void aStructureSetsAMicroblockWithItsParts(GameTestHelper helper) {
		Map<Integer, MicroPart> parts = original(helper);
		ServerLevel level = helper.getLevel();
		StructureTemplate template = StructureTemplate.createFromWorld(level, helper.absolutePos(STONE), new Vec3i(1, 1, 1), "", false, List.of());
		BlockPos copy = helper.absolutePos(COPY);
		template.placeInWorld(level, copy, copy, new StructurePlaceSettings(), level.getRandom(), Block.UPDATE_ALL);
		assertCopied(helper, parts);
	}

	@GameTest
	public void theCloneCommandCopiesTheParts(GameTestHelper helper) {
		Map<Integer, MicroPart> parts = original(helper);
		String from = text(helper.absolutePos(STONE));
		run(helper, "clone " + from + " " + from + " " + text(helper.absolutePos(COPY)));
		assertCopied(helper, parts);
	}

	@GameTest
	public void theSetblockCommandTakesTheParts(GameTestHelper helper) {
		helper.setBlock(COPY.below(), RedPowerMicroKit.ANSWERER);
		run(helper, "setblock " + text(helper.absolutePos(COPY))
				+ " good-old-times:microblock{parts:[{place:0,shape:\"cover_1\",material:\"dirt\"}]}");
		assertCopied(helper, Map.of(BOTTOM, part("cover_1", "dirt")));
	}

	private static void run(GameTestHelper helper, String command) {
		MinecraftServer server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(helper.getLevel()), command);
	}

	private static String text(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}

	@GameTest
	public void aCoverAddedNotifiesADiagonalNeighbour(GameTestHelper helper) {
		BlockPos diagonal = ABOVE.offset(1, 1, 0);
		BlockPos far = ABOVE.offset(2, 1, 1);
		helper.setBlock(STONE, Blocks.STONE);
		helper.setBlock(diagonal, RedPowerMicroKit.LISTENER);
		helper.setBlock(far, RedPowerMicroKit.LISTENER);
		heard(helper, diagonal);
		heard(helper, far);
		click(helper, player(helper, GameType.SURVIVAL), stack("cover_1", "dirt", 1), STONE, Direction.UP, TOP_MIDDLE);
		helper.assertTrue(heard(helper, diagonal), "no notice of the cover added");
		host(helper, ABOVE).add(TOP, part("cover_1", "dirt"));
		helper.assertTrue(heard(helper, diagonal), "no notice of the cover added to the block");
		host(helper, ABOVE).remove(TOP);
		helper.assertTrue(heard(helper, diagonal), "no notice of the cover taken out");
		host(helper, ABOVE).remove(BOTTOM);
		helper.assertBlockPresent(Blocks.AIR, ABOVE);
		helper.assertFalse(heard(helper, far), "a notice 4 steps away");
		helper.succeed();
	}
}

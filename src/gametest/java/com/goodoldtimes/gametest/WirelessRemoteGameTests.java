package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.wirelessredstone.EtherState;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.RemoteItem;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule.Colour;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the remote, with the stand-in receiver of {@link WirelessTestKit}, and of the names saved with the ether. */
public class WirelessRemoteGameTests {
	private static final BlockPos NODE = new BlockPos(2, 1, 2);

	private static final int HELD = 4300;
	private static final int SLOT = 4301;
	private static final int OTHER_SLOT = 4302;
	private static final int JAMMED = 4303;
	private static final int JAMMED_LATER = 4304;
	private static final int MENU = 4305;
	private static final int DEAD = 4306;
	private static final int LEFT = 4307;
	private static final int GIVEN = 4308;
	private static final int ON_BLOCK = 4309;
	private static final int SNEAKING = 4310;
	private static final int SAVED = 4311;
	/** And the next one. */
	private static final int NAMED = 4312;
	private static final int WORKING = 4314;
	private static final int STALE = 4315;
	/** And the next one. */
	private static final int TUNED = 4316;

	/** Stands in for the wireless blocks of a later run: a block entity that takes the frequency of a remote. */
	private static final Block HOLDER = Registry.register(BuiltInRegistries.BLOCK, blockKey(),
			new HolderBlock(BlockBehaviour.Properties.of().noLootTable().setId(blockKey())));
	private static final BlockEntityType<HolderEntity> HOLDER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			blockKey().identifier(), FabricBlockEntityTypeBuilder.create(HolderEntity::new, HOLDER).build());

	private static ResourceKey<Block> blockKey() {
		return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("good-old-times-gametest", "wireless_frequency_holder"));
	}

	private static final class HolderBlock extends Block implements EntityBlock {
		HolderBlock(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new HolderEntity(pos, state);
		}
	}

	private static final class HolderEntity extends BlockEntity implements RemoteItem.FrequencyHolder {
		private int given = Ether.NO_FREQUENCY;

		HolderEntity(BlockPos pos, BlockState state) {
			super(HOLDER_ENTITY, pos, state);
		}

		@Override
		public void setFrequency(int frequency) {
			given = frequency;
		}
	}

	/** The receiver is on, and the stack lit, exactly from the use to the release; the uses a held button repeats change nothing. */
	@GameTest
	public void theUseTransmitsUntilItIsReleased(GameTestHelper helper) {
		WirelessTestKit.receiver(helper, NODE, HELD);
		ServerPlayer player = playerWith(helper, HELD);
		use(player);
		WirelessTestKit.emits(helper, NODE, true);
		helper.startSequence().thenExecuteAfter(5, () -> {
			WirelessTestKit.emits(helper, NODE, true);
			check(helper, RemoteItem.isOn(player) && RemoteItem.isLit(player.getMainHandItem()), "the remote went off by itself");
			use(player);
			WirelessTestKit.emits(helper, NODE, true);
			RemoteItem.release(player);
			WirelessTestKit.emits(helper, NODE, false);
			check(helper, !RemoteItem.isOn(player) && !RemoteItem.isLit(player.getMainHandItem()), "still lit after the release");
			remove(helper, player);
		}).thenSucceed();
	}

	/** It is no item in use, so the player hits and mines with it on, and going on or off starts neither the mining nor the hand again. */
	@GameTest
	public void thePlayerHitsAndMinesWithItOn(GameTestHelper helper) {
		helper.setBlock(NODE, Blocks.DIRT);
		Pig pig = helper.spawn(EntityTypes.PIG, NODE.above());
		ServerPlayer player = playerWith(helper, WORKING);
		BlockPos pos = helper.absolutePos(NODE);
		player.snapTo(Vec3.atCenterOf(pos).add(1.5, 0.0, 0.0));
		ItemStack before = player.getMainHandItem().copy();
		use(player);
		ItemStack remote = player.getMainHandItem();
		check(helper, !player.isUsingItem(), "it is an item in use");
		check(helper, remote.getItem().allowContinuingBlockBreaking(player, before, remote)
				&& !remote.getItem().allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, before, remote), "the light restarts the hand");
		float health = pig.getHealth();
		player.attack(pig);
		check(helper, pig.getHealth() < health, "the hit did nothing");
		player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP,
				helper.getLevel().getMaxY(), 0);
		helper.assertBlockPresent(Blocks.AIR, NODE);
		check(helper, RemoteItem.isOn(player), "it went off");
		WirelessTestKit.frequencyIs(helper, WORKING, true);
		remove(helper, player);
		helper.succeed();
	}

	/** A stack saved lit, in the hand or not, goes out by itself and transmits nothing; the one that is on stays lit. */
	@GameTest
	public void aLitStackNobodyHasOnGoesOut(GameTestHelper helper) {
		ServerPlayer player = playerWith(helper, STALE);
		ItemStack inHand = player.getMainHandItem();
		ItemStack stored = remote(STALE);
		inHand.set(RemoteItem.LIT, Unit.INSTANCE);
		stored.set(RemoteItem.LIT, Unit.INSTANCE);
		player.getInventory().setItem(9, stored);
		check(helper, !RemoteItem.isOn(player), "a lit stack is on");
		player.getInventory().tick();
		check(helper, !RemoteItem.isLit(inHand) && !RemoteItem.isLit(stored), "still lit");
		WirelessTestKit.frequencyIs(helper, STALE, false);
		use(player);
		stored.set(RemoteItem.LIT, Unit.INSTANCE);
		player.getInventory().tick();
		check(helper, RemoteItem.isLit(inHand) && !RemoteItem.isLit(stored), "the wrong one went out");
		remove(helper, player);
		helper.succeed();
	}

	/** Tuned while on, it goes on with the old frequency until the next use. */
	@GameTest
	public void aNewFrequencyWaitsForTheNextUse(GameTestHelper helper) {
		ServerPlayer player = playerWith(helper, TUNED);
		use(player);
		WirelessFrequency.set(player.getMainHandItem(), TUNED + 1);
		helper.startSequence().thenExecuteAfter(2, () -> {
			WirelessTestKit.frequencyIs(helper, TUNED, true);
			use(player);
			WirelessTestKit.frequencyIs(helper, TUNED, false);
			WirelessTestKit.frequencyIs(helper, TUNED + 1, true);
			remove(helper, player);
		}).thenSucceed();
	}

	/** Another slot turns it off, though it holds a remote as well, and the second one waits for its own use. */
	@GameTest
	public void anotherSlotTurnsItOff(GameTestHelper helper) {
		ServerPlayer player = playerWith(helper, SLOT);
		player.getInventory().setItem(1, remote(OTHER_SLOT));
		use(player);
		WirelessTestKit.frequencyIs(helper, SLOT, true);
		player.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(1));
		helper.startSequence().thenExecuteAfter(2, () -> {
			WirelessTestKit.frequencyIs(helper, SLOT, false);
			WirelessTestKit.frequencyIs(helper, OTHER_SLOT, false);
			remove(helper, player);
		}).thenSucceed();
	}

	@GameTest
	public void aJammedPlayerCannotTurnItOn(GameTestHelper helper) {
		ServerPlayer player = playerWith(helper, JAMMED);
		JamServer.jamEntity(player, 100);
		use(player);
		WirelessTestKit.frequencyIs(helper, JAMMED, false);
		check(helper, !RemoteItem.isOn(player), "the remote of a jammed player is on");
		remove(helper, player);
		helper.succeed();
	}

	/** What else turns it off without a release: a jam, a menu, a death, a player who leaves. */
	@GameTest
	public void aJamAMenuADeathAndALeaveTurnItOff(GameTestHelper helper) {
		ServerPlayer jammed = playerWith(helper, JAMMED_LATER);
		ServerPlayer browsing = playerWith(helper, MENU);
		ServerPlayer dying = playerWith(helper, DEAD);
		ServerPlayer leaving = playerWith(helper, LEFT);
		for (ServerPlayer player : new ServerPlayer[] {jammed, browsing, dying, leaving}) {
			use(player);
		}
		for (int frequency : new int[] {JAMMED_LATER, MENU, DEAD, LEFT}) {
			WirelessTestKit.frequencyIs(helper, frequency, true);
		}
		JamServer.jamEntity(jammed, 100);
		browsing.openMenu(new SimpleMenuProvider((id, inventory, owner) -> ChestMenu.threeRows(id, inventory), ItemStack.EMPTY.getHoverName()));
		dying.setHealth(0.0F);
		remove(helper, leaving);
		helper.startSequence().thenExecuteAfter(2, () -> {
			for (int frequency : new int[] {JAMMED_LATER, MENU, DEAD, LEFT}) {
				WirelessTestKit.frequencyIs(helper, frequency, false);
			}
			check(helper, !RemoteItem.isLit(jammed.getMainHandItem()) && !RemoteItem.isLit(browsing.getMainHandItem()), "lit with the remote off");
			for (ServerPlayer player : new ServerPlayer[] {jammed, browsing, dying}) {
				remove(helper, player);
			}
		}).thenSucceed();
	}

	/** A remote with no frequency lets the click go on. */
	@GameTest
	public void aRemoteWithNoFrequencyStaysOff(GameTestHelper helper) {
		ServerPlayer player = playerWith(helper, Ether.NO_FREQUENCY);
		check(helper, use(player) == InteractionResult.PASS && !RemoteItem.isOn(player), "it is on");
		remove(helper, player);
		helper.succeed();
	}

	/** The click only tunes a block that takes a frequency; with frequency 0 it tunes nothing. */
	@GameTest
	public void aClickGivesTheFrequencyToAHolder(GameTestHelper helper) {
		helper.setBlock(NODE, HOLDER);
		HolderEntity holder = helper.getBlockEntity(NODE, HolderEntity.class);
		ServerPlayer player = playerWith(helper, Ether.NO_FREQUENCY);
		holder.given = 7;
		check(helper, click(helper, player) == InteractionResult.PASS && holder.given == 7, "a remote with no frequency gave " + holder.given);
		player.setItemInHand(InteractionHand.MAIN_HAND, remote(GIVEN));
		check(helper, click(helper, player).consumesAction(), "the click went on");
		check(helper, holder.given == GIVEN, "given " + holder.given);
		WirelessTestKit.frequencyIs(helper, GIVEN, false);
		remove(helper, player);
		helper.succeed();
	}

	/** On any other block the remote turns on and the block is used as well; sneaking, the click is not the remote's. */
	@GameTest
	public void aClickOnAnotherBlockGoesOn(GameTestHelper helper) {
		helper.setBlock(NODE, Blocks.STONE);
		ServerPlayer player = playerWith(helper, SNEAKING);
		player.setShiftKeyDown(true);
		check(helper, click(helper, player) == InteractionResult.PASS, "a sneaking click was taken");
		use(player);
		WirelessTestKit.frequencyIs(helper, SNEAKING, false);
		player.setShiftKeyDown(false);
		player.setItemInHand(InteractionHand.MAIN_HAND, remote(ON_BLOCK));
		check(helper, click(helper, player) == InteractionResult.PASS, "the block was not used");
		WirelessTestKit.frequencyIs(helper, ON_BLOCK, true);
		RemoteItem.release(player);
		WirelessTestKit.frequencyIs(helper, ON_BLOCK, false);
		remove(helper, player);
		helper.succeed();
	}

	/** The plain name at 0, then with the number, and with the word of the colour where the frequency has one. */
	@GameTest
	public void theNameShowsTheFrequencyAndItsColour(GameTestHelper helper) {
		Component plain = remote(Ether.NO_FREQUENCY).getHoverName();
		check(helper, plain.equals(Component.translatable("item.good-old-times.wireless_remote")), "named " + plain);
		try {
			WirelessDevices.nameColoursWith(frequency -> frequency == NAMED + 1 ? Colour.LIGHT_BLUE.ordinal() : Ether.NO_COLOUR);
			Component tuned = remote(NAMED).getHoverName();
			check(helper, tuned.equals(Component.translatable("item.good-old-times.wireless_device.tuned", plain, "" + NAMED)), "named " + tuned);
			Component coloured = remote(NAMED + 1).getHoverName();
			check(helper, coloured.equals(Component.translatable("item.good-old-times.wireless_device.coloured",
					Component.translatable("color.minecraft.light_blue"), plain, "" + (NAMED + 1))), "named " + coloured);
		} finally {
			WirelessDevices.nameColoursWith(frequency -> Ether.NO_COLOUR);
		}
		helper.succeed();
	}

	/** Set through the names of the server, both are in the ether that is saved, and come back from its saved form. */
	@GameTest
	public void aNameAndAColourSurviveTheSave(GameTestHelper helper) {
		EtherState state = WirelessTestKit.state(helper);
		WirelessFrequency.Names names = WirelessFrequency.names(helper.getLevel().getServer());
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		state.setDirty(false);
		check(helper, names.setName(SAVED, "wdevices harbour"), "the name was refused");
		check(helper, state.isDirty(), "the name does not mark the save");
		state.setDirty(false);
		names.setColour(SAVED, Colour.LIME.ordinal());
		check(helper, state.isDirty(), "the colour does not mark the save");
		checkSaved(helper, state.ether(), "wdevices harbour", Colour.LIME.ordinal());
		checkSaved(helper, reloaded(state, ops).ether(), "wdevices harbour", Colour.LIME.ordinal());
		names.removeName(SAVED);
		names.setColour(SAVED, Ether.NO_COLOUR);
		checkSaved(helper, reloaded(state, ops).ether(), "", Ether.NO_COLOUR);
		helper.succeed();
	}

	private static EtherState reloaded(EtherState state, RegistryOps<Tag> ops) {
		return EtherState.CODEC.parse(ops, EtherState.CODEC.encodeStart(ops, state).getOrThrow()).getOrThrow();
	}

	private static void checkSaved(GameTestHelper helper, Ether ether, String name, int colour) {
		check(helper, ether.name(SAVED).equals(name) && ether.colour(SAVED) == colour,
				"'" + ether.name(SAVED) + "' in colour " + ether.colour(SAVED));
	}

	private static ItemStack remote(int frequency) {
		ItemStack remote = new ItemStack(WirelessDevices.REMOTE);
		WirelessFrequency.set(remote, frequency);
		return remote;
	}

	/** A player with a remote in the main hand, in the first slot. */
	@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
	private static ServerPlayer playerWith(GameTestHelper helper, int frequency) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, remote(frequency));
		return player;
	}

	private static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	/** The use of the item in the main hand, as the server does it when the packet comes. */
	private static InteractionResult use(ServerPlayer player) {
		return player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
	}

	/** What the listeners of a click on {@link #NODE} answer, before the block is used. */
	private static InteractionResult click(GameTestHelper helper, ServerPlayer player) {
		BlockPos pos = helper.absolutePos(NODE);
		return UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}
}

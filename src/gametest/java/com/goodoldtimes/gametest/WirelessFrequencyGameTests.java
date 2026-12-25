package com.goodoldtimes.gametest;

import java.util.List;
import java.util.function.BiConsumer;

import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule.Colour;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the requests of the frequency screen, each given to its receiver. The names and
 * the colours are one for the whole server: each test keeps to frequencies of its own.
 */
public class WirelessFrequencyGameTests {
	/** Stands in for the remote, the triangulator and the tracker, which a later lane makes. */
	private static final Item DEVICE = device();

	private static final BlockPos PART = new BlockPos(2, 1, 2);
	/** Stands in for the wireless blocks, which a later lane makes. */
	private static final Block TUNABLE = Registry.register(BuiltInRegistries.BLOCK, tunableKey(),
			new TunableBlock(BlockBehaviour.Properties.of().noLootTable().setId(tunableKey())));
	private static final BlockEntityType<TunableEntity> TUNABLE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			tunableKey().identifier(), FabricBlockEntityTypeBuilder.create(TunableEntity::new, TUNABLE).build());

	private static final int FIRST_NAMED = 4101;
	private static final int SECOND_NAMED = 4102;
	private static final int COLOURED = 4201;
	private static final int REFUSED = 4301;
	private static final int BROADCAST = 4401;
	private static final int DEAD = 4501;

	private static Item device() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("good-old-times-gametest", "wireless_device"));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new Item(new Item.Properties().setId(key).component(WirelessFrequency.FREQUENCY, Ether.NO_FREQUENCY)));
	}

	private static ResourceKey<Block> tunableKey() {
		return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("good-old-times-gametest", "wireless_tunable"));
	}

	private static final class TunableBlock extends Block implements EntityBlock {
		TunableBlock(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new TunableEntity(pos, state);
		}
	}

	private static final class TunableEntity extends BlockEntity implements FrequencyPayloads.Tunable {
		private int frequency = Ether.NO_FREQUENCY;
		/** How many times it was tuned, to tell a refusal from a request for the same frequency. */
		private int tuned;

		TunableEntity(BlockPos pos, BlockState state) {
			super(TUNABLE_ENTITY, pos, state);
		}

		@Override
		public int frequency() {
			return frequency;
		}

		@Override
		public void tune(int frequency) {
			this.frequency = frequency;
			tuned++;
		}
	}

	/** The device in either hand takes the frequency asked, 0 included. */
	@GameTest
	public void theRequestSetsTheFrequencyOfTheHeldDevice(GameTestHelper helper) {
		withPlayer(helper, (player, context) -> {
			for (InteractionHand hand : InteractionHand.values()) {
				player.setItemInHand(hand, new ItemStack(DEVICE));
				checkFrequency(helper, player, hand, Ether.NO_FREQUENCY);
				for (int frequency : new int[] {Ether.MAX_FREQUENCY, 1, Ether.NO_FREQUENCY}) {
					FrequencyPayloads.setFrequency(new FrequencyPayloads.SetFrequency(hand, frequency), context);
					checkFrequency(helper, player, hand, frequency);
				}
			}
		});
	}

	/** A block in reach takes the frequency asked, 0 included; out of range, or from a dead player, nothing changes. */
	@GameTest
	public void aBlockIsTunedByPosition(GameTestHelper helper) {
		TunableEntity block = placeTunable(helper);
		BlockPos pos = helper.absolutePos(PART);
		withPlayer(helper, (player, context) -> {
			player.snapTo(Vec3.atCenterOf(pos).add(2.0, 0.0, 0.0));
			for (int frequency : new int[] {Ether.MAX_FREQUENCY, Ether.NO_FREQUENCY, 77}) {
				FrequencyPayloads.setAt(new FrequencyPayloads.SetAt(pos, frequency), context);
				check(helper, block.frequency == frequency, "the block is on " + block.frequency + ", not " + frequency);
			}
			check(helper, FrequencyPayloads.openAt(player, pos), "the screen of the block was refused");
			int tuned = block.tuned;
			for (int refused : new int[] {-1, Ether.MAX_FREQUENCY + 1}) {
				FrequencyPayloads.setAt(new FrequencyPayloads.SetAt(pos, refused), context);
			}
			player.setHealth(0.0F);
			FrequencyPayloads.setAt(new FrequencyPayloads.SetAt(pos, 78), context);
			check(helper, block.tuned == tuned && block.frequency == 77, "a refused request put the block on " + block.frequency);
			ByteBuf buffer = Unpooled.buffer();
			FrequencyPayloads.SetAt set = new FrequencyPayloads.SetAt(pos, Ether.MAX_FREQUENCY);
			FrequencyPayloads.SetAt.CODEC.encode(buffer, set);
			check(helper, FrequencyPayloads.SetAt.CODEC.decode(buffer).equals(set), "the request changed on the way");
			FrequencyPayloads.OpenAt open = new FrequencyPayloads.OpenAt(pos, 77);
			FrequencyPayloads.OpenAt.CODEC.encode(buffer, open);
			check(helper, FrequencyPayloads.OpenAt.CODEC.decode(buffer).equals(open), "the opening changed on the way");
		});
	}

	/** Out of reach the block keeps its frequency; back in reach the same request counts. */
	@GameTest
	public void aFarPlayerCannotTuneABlock(GameTestHelper helper) {
		TunableEntity block = placeTunable(helper);
		BlockPos pos = helper.absolutePos(PART);
		withPlayer(helper, (player, context) -> {
			double reach = player.blockInteractionRange() + Container.DEFAULT_DISTANCE_BUFFER;
			player.snapTo(Vec3.atCenterOf(pos).add(0.0, reach + 1.0, 0.0));
			FrequencyPayloads.setAt(new FrequencyPayloads.SetAt(pos, 79), context);
			check(helper, block.tuned == 0, "tuned from afar to " + block.frequency);
			player.snapTo(Vec3.atCenterOf(pos).add(0.0, 2.0, 0.0));
			FrequencyPayloads.setAt(new FrequencyPayloads.SetAt(pos, 79), context);
			check(helper, block.frequency == 79, "in reach the block is on " + block.frequency);
		});
	}

	/** A chest, a block with no block entity and a chunk that is not loaded: no screen, no change, no chunk loaded. */
	@GameTest
	public void aBlockThatIsNotTunableIsLeftAlone(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(PART);
		withPlayer(helper, (player, context) -> {
			player.snapTo(Vec3.atCenterOf(pos).add(2.0, 0.0, 0.0));
			for (Block other : List.of(Blocks.CHEST, Blocks.STONE)) {
				helper.setBlock(PART, other);
				BlockState before = helper.getLevel().getBlockState(pos);
				BlockEntity entity = helper.getLevel().getBlockEntity(pos);
				check(helper, !FrequencyPayloads.openAt(player, pos), "a screen for " + other);
				FrequencyPayloads.setAt(new FrequencyPayloads.SetAt(pos, 80), context);
				check(helper, helper.getLevel().getBlockState(pos) == before && helper.getLevel().getBlockEntity(pos) == entity, other + " changed");
			}
			BlockPos far = pos.offset(0, 0, 100_000);
			check(helper, !helper.getLevel().hasChunkAt(far), "the far chunk is loaded");
			player.snapTo(Vec3.atCenterOf(far));
			check(helper, !FrequencyPayloads.openAt(player, far), "a screen in a chunk that is not loaded");
			FrequencyPayloads.setAt(new FrequencyPayloads.SetAt(far, 80), context);
			boolean loaded = helper.getLevel().hasChunkAt(far);
			player.snapTo(Vec3.atCenterOf(pos));
			check(helper, !loaded, "the request loaded the chunk");
		});
	}

	/** Saved with the world and read again, a device still has its frequency. */
	@GameTest
	public void aSavedDeviceKeepsItsFrequency(GameTestHelper helper) {
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		ItemStack device = new ItemStack(DEVICE);
		WirelessFrequency.set(device, 1234);
		ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, device).getOrThrow()).getOrThrow();
		check(helper, WirelessFrequency.of(loaded) == 1234, "loaded on " + WirelessFrequency.of(loaded));
		check(helper, ItemStack.matches(device, loaded), "loaded as " + loaded.getComponentsPatch());
		helper.succeed();
	}

	/** A stick in hand stays a plain stick. */
	@GameTest
	public void anItemWithoutTheComponentIsRefused(GameTestHelper helper) {
		withPlayer(helper, (player, context) -> {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
			FrequencyPayloads.setFrequency(new FrequencyPayloads.SetFrequency(InteractionHand.MAIN_HAND, 7), context);
			ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
			check(helper, ItemStack.matches(held, new ItemStack(Items.STICK)), "the stick became " + held.getComponentsPatch());
		});
	}

	/** Under 0 and over 5000 change nothing. */
	@GameTest
	public void aFrequencyOutOfRangeIsRefused(GameTestHelper helper) {
		withPlayer(helper, (player, context) -> {
			ItemStack device = new ItemStack(DEVICE);
			WirelessFrequency.set(device, 12);
			player.setItemInHand(InteractionHand.MAIN_HAND, device);
			for (int frequency : new int[] {-1, Ether.MAX_FREQUENCY + 1}) {
				FrequencyPayloads.setFrequency(new FrequencyPayloads.SetFrequency(InteractionHand.MAIN_HAND, frequency), context);
				checkFrequency(helper, player, InteractionHand.MAIN_HAND, 12);
			}
		});
	}

	/** A dead player changes nothing, and a spectator may not ask. */
	@GameTest
	public void aDeadOrSpectatingPlayerIsRefused(GameTestHelper helper) {
		// The mock server player is pinned to creative: the spectator goes through the guard itself.
		check(helper, !FrequencyPayloads.canAsk(helper.makeMockPlayer(GameType.SPECTATOR)), "a spectator may ask");
		check(helper, FrequencyPayloads.canAsk(helper.makeMockPlayer(GameType.SURVIVAL)), "a survival player may not ask");
		withPlayer(helper, (player, context) -> {
			WirelessFrequency.Names names = WirelessFrequency.names(context.server());
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DEVICE));
			player.getInventory().setItem(9, lumar(DyeColor.RED, 1));
			names.setName(DEAD, "witems grave");
			player.setHealth(0.0F);
			FrequencyPayloads.setFrequency(new FrequencyPayloads.SetFrequency(InteractionHand.MAIN_HAND, 13), context);
			checkFrequency(helper, player, InteractionHand.MAIN_HAND, Ether.NO_FREQUENCY);
			FrequencyPayloads.setName(new FrequencyPayloads.SetName(DEAD, "witems ghost"), context);
			FrequencyPayloads.removeName(new FrequencyPayloads.RemoveName(DEAD), context);
			FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(DEAD, 9), context);
			check(helper, names.name(DEAD).equals("witems grave"), "a dead player changed the name to '" + names.name(DEAD) + "'");
			check(helper, names.colour(DEAD) == Ether.NO_COLOUR && player.getInventory().getItem(9).getCount() == 1, "a dead player paid a colour");
			names.removeName(DEAD);
		});
	}

	/** A name belongs to one frequency until it is removed; an empty one and one over 20 letters are refused. */
	@GameTest
	public void aNameInUseIsRefusedUntilItIsRemoved(GameTestHelper helper) {
		withPlayer(helper, (player, context) -> {
			WirelessFrequency.Names names = WirelessFrequency.names(context.server());
			FrequencyPayloads.setName(new FrequencyPayloads.SetName(FIRST_NAMED, "witems lighthouse"), context);
			check(helper, names.name(FIRST_NAMED).equals("witems lighthouse"), "named " + names.name(FIRST_NAMED));
			FrequencyPayloads.setName(new FrequencyPayloads.SetName(SECOND_NAMED, "witems lighthouse"), context);
			check(helper, names.name(SECOND_NAMED).isEmpty(), "the name in use was given to a second frequency");
			for (String refused : List.of("", "a".repeat(Ether.NAME_LENGTH + 1))) {
				FrequencyPayloads.setName(new FrequencyPayloads.SetName(FIRST_NAMED, refused), context);
				check(helper, names.name(FIRST_NAMED).equals("witems lighthouse"), "'" + refused + "' was taken");
			}
			for (int none : new int[] {Ether.NO_FREQUENCY, Ether.MAX_FREQUENCY + 1}) {
				FrequencyPayloads.setName(new FrequencyPayloads.SetName(none, "witems nowhere"), context);
				check(helper, names.name(none).isEmpty(), none + " took a name");
			}
			FrequencyPayloads.removeName(new FrequencyPayloads.RemoveName(FIRST_NAMED), context);
			check(helper, names.name(FIRST_NAMED).isEmpty(), "the name stayed");
			FrequencyPayloads.setName(new FrequencyPayloads.SetName(SECOND_NAMED, "witems lighthouse"), context);
			check(helper, names.name(SECOND_NAMED).equals("witems lighthouse"), "the free name was refused");
			FrequencyPayloads.removeName(new FrequencyPayloads.RemoveName(SECOND_NAMED), context);
		});
	}

	/** One lumar of the colour is spent, though the mock player is in creative; the white one takes the colour away and is spent as well. */
	@GameTest
	public void aColourCostsOneLumarAndWhiteTakesItAway(GameTestHelper helper) {
		withPlayer(helper, (player, context) -> {
			player.getInventory().setItem(9, lumar(DyeColor.LIGHT_BLUE, 3));
			player.getInventory().setItem(35, lumar(DyeColor.WHITE, 1));
			checkColour(helper, context, 9, Colour.LIGHT_BLUE.ordinal());
			check(helper, player.getInventory().getItem(9).getCount() == 2, "left " + player.getInventory().getItem(9));
			checkColour(helper, context, 35, Ether.NO_COLOUR);
			check(helper, player.getInventory().getItem(35).isEmpty(), "left " + player.getInventory().getItem(35));
		});
	}

	/** What pays nothing is not spent: the colour it already has, black, white with no colour, another item, no such slot, no frequency. */
	@GameTest
	public void whatDoesNotPayIsNotSpent(GameTestHelper helper) {
		withPlayer(helper, (player, context) -> {
			WirelessFrequency.Names names = WirelessFrequency.names(context.server());
			List<ItemStack> refused = List.of(lumar(DyeColor.BLACK, 1), lumar(DyeColor.WHITE, 1), new ItemStack(Items.STICK));
			for (int slot = 0; slot < refused.size(); slot++) {
				player.getInventory().setItem(slot, refused.get(slot));
				FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(REFUSED, slot), context);
				check(helper, names.colour(REFUSED) == Ether.NO_COLOUR && player.getInventory().getItem(slot).getCount() == 1, "slot " + slot);
			}
			player.getInventory().setItem(3, lumar(DyeColor.RED, 2));
			for (int slot : new int[] {-1, 36, 40, 1000}) {
				FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(REFUSED, slot), context);
			}
			FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(Ether.NO_FREQUENCY, 3), context);
			check(helper, player.getInventory().getItem(3).getCount() == 2, "frequency 0 was paid");
			FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(REFUSED, 3), context);
			FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(REFUSED, 3), context);
			check(helper, names.colour(REFUSED) == Colour.RED.ordinal(), "colour " + names.colour(REFUSED));
			check(helper, player.getInventory().getItem(3).getCount() == 1, "the same colour was paid twice");
			names.setColour(REFUSED, Ether.NO_COLOUR);
		});
	}

	/** Each change is broadcast with every frequency that has a name or a colour, and the table survives the network. */
	@GameTest
	public void aChangeIsBroadcastWithNamesAndColours(GameTestHelper helper) {
		withPlayer(helper, (player, context) -> {
			player.getInventory().setItem(0, lumar(DyeColor.ORANGE, 1));
			FrequencyPayloads.setName(new FrequencyPayloads.SetName(BROADCAST, "witems beacon"), context);
			FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(BROADCAST + 1, 0), context);
			FrequencyPayloads.Table sent = FrequencyPayloads.lastBroadcast();
			check(helper, sent != null && sent.equals(FrequencyPayloads.table(context.server())), "broadcast " + sent);
			check(helper, sent.entries().contains(new FrequencyPayloads.Entry(BROADCAST, "witems beacon", Ether.NO_COLOUR)), "no name in " + sent);
			check(helper, sent.entries().contains(new FrequencyPayloads.Entry(BROADCAST + 1, "", Colour.ORANGE.ordinal())), "no colour in " + sent);
			ByteBuf buffer = Unpooled.buffer();
			FrequencyPayloads.Table.CODEC.encode(buffer, sent);
			check(helper, FrequencyPayloads.Table.CODEC.decode(buffer).equals(sent), "the table changed on the way");
			FrequencyPayloads.removeName(new FrequencyPayloads.RemoveName(BROADCAST), context);
			WirelessFrequency.names(context.server()).setColour(BROADCAST + 1, Ether.NO_COLOUR);
			check(helper, FrequencyPayloads.table(context.server()).entries().stream().noneMatch(entry -> entry.frequency() == BROADCAST
					|| entry.frequency() == BROADCAST + 1), "a frequency with neither is still in the table");
		});
	}

	private static TunableEntity placeTunable(GameTestHelper helper) {
		helper.setBlock(PART, TUNABLE);
		return (TunableEntity) helper.getLevel().getBlockEntity(helper.absolutePos(PART));
	}

	private static ItemStack lumar(DyeColor colour, int count) {
		return new ItemStack(RedPowerMaterials.lumar().get(colour), count);
	}

	/** The lumar in {@code slot} is offered for {@link #COLOURED}, which ends with {@code colour}. */
	private static void checkColour(GameTestHelper helper, ServerPlayNetworking.Context context, int slot, int colour) {
		FrequencyPayloads.setColour(new FrequencyPayloads.SetColour(COLOURED, slot), context);
		int now = WirelessFrequency.names(context.server()).colour(COLOURED);
		check(helper, now == colour, "colour " + now + ", not " + colour);
	}

	private static void checkFrequency(GameTestHelper helper, ServerPlayer player, InteractionHand hand, int frequency) {
		int now = WirelessFrequency.of(player.getItemInHand(hand));
		check(helper, now == frequency, hand + " on " + now + ", not " + frequency);
	}

	/** Runs {@code test} with a creative player and what a receiver gets from its connection, then removes the player. */
	@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
	private static void withPlayer(GameTestHelper helper, BiConsumer<ServerPlayer, ServerPlayNetworking.Context> test) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			test.accept(player, new ServerPlayNetworking.Context() {
				@Override
				public MinecraftServer server() {
					return server;
				}

				@Override
				public ServerPlayer player() {
					return player;
				}

				@Override
				public PacketSender responseSender() {
					// the receivers answer nothing
					return null;
				}
			});
		} finally {
			server.getPlayerList().remove(player);
		}
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}

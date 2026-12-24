package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A core that exists only here, to prove the contract of {@link HostCore} before the first real one: its block, its
 * block entity and itself are all in the gametest mod, as those of a later run will be in their own files. Beside
 * {@link RedPowerMicroKit}, which has the players and the covers. Public for the client's tests.
 */
public final class RedPowerHostKit {
	/** The kind of core under test. */
	public static final MicroHostBlock FAKE = register("fake_core", FakeBlock::new);
	private static final BlockEntityType<FakeHost> FAKE_HOST = type("fake_core", FakeHost::new, FAKE);
	/** The planted fault: its core takes {@code setRemoved}, which an unload also calls, for a removal. */
	static final MicroHostBlock WRONG = register("wrong_core", WrongBlock::new);
	private static final BlockEntityType<WrongHost> WRONG_HOST = type("wrong_core", WrongHost::new, WRONG);

	/** Remembers what the host it watches held at the first notice after {@link #watch}. */
	static final Block WITNESS = register("host_witness", Witness::new);

	private static final Map<BlockPos, BlockPos> WATCHED = new HashMap<>();
	private static final Map<BlockPos, Map<Integer, MicroPart>> SEEN = new HashMap<>();
	private static final Map<String, List<String>> NOTICES = new HashMap<>();

	private RedPowerHostKit() {
	}

	/** Loads this class, which registers the blocks; called from a static block of each class that uses it. */
	public static void register() {
	}

	private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key,
				factory.apply(BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape().noLootTable().setId(key)));
	}

	private static <T extends BlockEntity> BlockEntityType<T> type(String name, FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(name), FabricBlockEntityTypeBuilder.create(factory, block).build());
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath("good-old-times-gametest", name);
	}

	static class FakeBlock extends MicroHostBlock {
		FakeBlock(Properties properties) {
			super(properties.lightLevel(state -> state.getValue(LIGHT)));
			registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(LIGHT);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new FakeHost(pos, state);
		}

		@Override
		public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
			return coreTicker(level);
		}
	}

	private static final class WrongBlock extends FakeBlock {
		WrongBlock(Properties properties) {
			super(properties);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new WrongHost(pos, state);
		}
	}

	private static final class WrongHost extends FakeHost {
		WrongHost(BlockPos pos, BlockState state) {
			super(WRONG_HOST, pos, state);
		}

		@Override
		public void setRemoved() {
			super.setRemoved();
			if (core() != null) {
				core().removed();
			}
		}
	}

	/** Two behaviours that a neighbour asks for one by one. */
	interface FakeWire {
		int strength(Direction side, int edge);
	}

	interface FakeTube {
		boolean opensTo(Direction side);
	}

	/** Line 13, by compiling: a core that is a wire of two networks, one above and one below, and a tube. */
	static final class TwoNetworksCore extends FakeCore implements FakeWire, FakeTube {
		TwoNetworksCore(String name) {
			super(name);
		}

		@Override
		public int strength(Direction side, int edge) {
			return edge == Direction.UP.get3DDataValue() ? 15 : 1;
		}

		@Override
		public boolean opensTo(Direction side) {
			return side.getAxis().isVertical();
		}
	}

	static class FakeHost extends MicroHostBlockEntity {
		FakeHost(BlockPos pos, BlockState state) {
			this(FAKE_HOST, pos, state);
		}

		FakeHost(BlockEntityType<?> type, BlockPos pos, BlockState state) {
			super(type, pos, state);
		}

		@Override
		protected HostCore newCore() {
			return new FakeCore("");
		}
	}

	/** Wires on faces, a jacketed wire in the middle or a part lying on one face, as the test asks. */
	public static class FakeCore implements HostCore {
		private static final Micro.Shape THIN = new Micro.Shape(Micro.Family.COVER, 1);
		private static final int NONE = -1;
		static final int COUNT_TICKS = 2;

		private String name;
		private int wires;
		private boolean jacket;
		private int face = NONE;
		/** The face whose cover holds it. */
		private int support = NONE;
		/** The side whose neighbouring block holds it. */
		private int neighbourSupport = NONE;
		private @Nullable MicroHostBlockEntity host;
		private int coverChanges;
		private int neighbourChanges;
		private int rotation;
		private int sneakingRotation;
		private int uses;
		private int usedPart = NONE;
		private int count;
		/** The time of the level at which it counts next; 0 for never. */
		private long nextCount;
		private boolean dark;

		/** @param name by which {@link RedPowerHostKit#notices} knows it, also after a reload or a move */
		public FakeCore(String name) {
			this.name = name;
		}

		public FakeCore wires(int faces) {
			wires = faces;
			return this;
		}

		public FakeCore jacketed() {
			jacket = true;
			return this;
		}

		/** A gate or a wireless part: it lies on a face, and enters no block that has a cover. */
		FakeCore onFace(int face) {
			this.face = face;
			return this;
		}

		FakeCore heldBy(int face) {
			support = face;
			return this;
		}

		FakeCore heldByTheBlockAt(int side) {
			neighbourSupport = side;
			return this;
		}

		/** Counts every {@link #COUNT_TICKS} ticks from a time of the level on. */
		FakeCore countingFrom(long time) {
			nextCount = time;
			return this;
		}

		/** Its light goes out, as a gate's never does. */
		void darken() {
			dark = true;
			host.coreChanged();
		}

		int count() {
			return count;
		}

		long nextCount() {
			return nextCount;
		}

		int uses() {
			return uses;
		}

		int usedPart() {
			return usedPart;
		}

		MicroHostBlockEntity host() {
			return host;
		}

		int coverChanges() {
			return coverChanges;
		}

		int neighbourChanges() {
			return neighbourChanges;
		}

		@Override
		public void attach(MicroHostBlockEntity host) {
			this.host = host;
		}

		@Override
		public int occupied() {
			return wires | (jacket ? 1 << CENTRE : 0) | (face == NONE ? 0 : 1 << face);
		}

		@Override
		public boolean acceptsCover(int place, Micro.Shape shape) {
			return face == NONE || place == (face ^ 1) && shape.equals(THIN);
		}

		@Override
		public boolean entersCoveredBlock() {
			return face == NONE;
		}

		@Override
		public int wires() {
			return wires;
		}

		@Override
		public boolean jacket() {
			return jacket;
		}

		@Override
		public boolean stays() {
			return (support == NONE || host.supports(Direction.from3DDataValue(support))) && (neighbourSupport == NONE
					|| !host.getLevel().getBlockState(host.getBlockPos().relative(Direction.from3DDataValue(neighbourSupport))).isAir());
		}

		@Override
		public Map<Integer, Box> aimBoxes() {
			Map<Integer, Box> boxes = new TreeMap<>();
			for (int at = 0; at < 6; at++) {
				if (((occupied() >> at) & 1) != 0) {
					boxes.put(at, MicroGeometry.bounds(at, THIN));
				}
			}
			if (jacket) {
				boxes.put(CENTRE, new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F));
			}
			return boxes;
		}

		@Override
		public List<Box> collisionBoxes() {
			List<Box> boxes = new ArrayList<>();
			aimBoxes().forEach((part, box) -> {
				if (part == CENTRE || part == face) {
					boxes.add(box);
				}
			});
			return boxes;
		}

		@Override
		public int light() {
			return face == NONE || dark ? 0 : 9;
		}

		@Override
		public Object renderData() {
			return List.of(wires, jacket, face, rotation);
		}

		@Override
		public void coverChanged() {
			coverChanges++;
		}

		@Override
		public void neighbourChanged() {
			neighbourChanges++;
		}

		private void notice(String kind) {
			NOTICES.computeIfAbsent(name, unused -> new ArrayList<>()).add(kind);
		}

		@Override
		public void placed() {
			notice("placed");
		}

		@Override
		public void loaded() {
			notice("loaded");
		}

		@Override
		public void unloaded() {
			notice("unloaded");
		}

		@Override
		public void removed() {
			notice("removed");
		}

		@Override
		public void lifted() {
			notice("lifted");
		}

		@Override
		public void landed() {
			notice("landed");
		}

		@Override
		public void save(ValueOutput output) {
			output.putString("name", name);
			output.putInt("wires", wires);
			output.putBoolean("jacket", jacket);
			output.putInt("face", face);
			output.putInt("support", support);
			output.putInt("neighbourSupport", neighbourSupport);
			output.putInt("rotation", rotation);
			output.putInt("sneakingRotation", sneakingRotation);
			output.putInt("count", count);
			output.putLong("nextCount", nextCount);
			output.putBoolean("dark", dark);
		}

		@Override
		public void load(ValueInput input) {
			name = input.getStringOr("name", "");
			wires = input.getIntOr("wires", 0);
			jacket = input.getBooleanOr("jacket", false);
			face = input.getIntOr("face", NONE);
			support = input.getIntOr("support", NONE);
			neighbourSupport = input.getIntOr("neighbourSupport", NONE);
			rotation = input.getIntOr("rotation", 0);
			sneakingRotation = input.getIntOr("sneakingRotation", 0);
			count = input.getIntOr("count", 0);
			nextCount = input.getLongOr("nextCount", 0);
			dark = input.getBooleanOr("dark", false);
		}

		@Override
		public void tick() {
			if (nextCount > 0 && host.getLevel().getGameTime() >= nextCount) {
				count++;
				nextCount += COUNT_TICKS;
				host.setChanged();
			}
		}

		/** To the east: 12 to who has no edge, 7 along the floor and 0 along another face; 5 of it goes through a block. */
		@Override
		public int weakPower(Direction side, int edge) {
			return side != Direction.EAST ? 0 : edge == ANY_EDGE ? 12 : edge == 0 ? 7 : 0;
		}

		@Override
		public int strongPower(Direction side, int edge) {
			return side == Direction.EAST ? 5 : 0;
		}

		@Override
		public boolean connectsRedstone(Direction side) {
			return side == Direction.EAST;
		}

		@Override
		public int connectClass(Direction side) {
			return side == Direction.EAST ? REDSTONE : side == Direction.WEST ? RIBBON : CABLE;
		}

		/** Only what lies on a face turns, and has two rotations to give. */
		@Override
		public int maxRotation(int part, boolean sneaking) {
			return part == CENTRE ? 0 : 3;
		}

		@Override
		public int rotation(int part, boolean sneaking) {
			return sneaking ? sneakingRotation : rotation;
		}

		@Override
		public void rotate(int part, boolean sneaking, int rotation) {
			if (sneaking) {
				sneakingRotation = rotation;
			} else {
				this.rotation = rotation;
			}
		}

		/** The middle has no use. */
		@Override
		public boolean use(Player player, int part) {
			usedPart = part;
			uses++;
			return part != CENTRE;
		}

		@Override
		public float destroyTime(int part) {
			return part == CENTRE ? 2 : 1;
		}

		@Override
		public List<ItemStack> drops(int part) {
			return List.of(new ItemStack(part == CENTRE ? Items.BLAZE_ROD : Items.STICK));
		}

		@Override
		public List<ItemStack> drops() {
			return aimBoxes().keySet().stream().flatMap(part -> drops(part).stream()).toList();
		}

		@Override
		public boolean breakPart(int part) {
			if (part == CENTRE) {
				jacket = false;
			} else {
				wires &= ~(1 << part);
			}
			return wires == 0 && !jacket;
		}
	}

	private static final class Witness extends Block {
		private Witness(Properties properties) {
			super(properties);
		}

		@Override
		protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, @Nullable Orientation orientation,
				boolean movedByPiston) {
			super.neighborChanged(state, level, pos, neighbour, orientation, movedByPiston);
			BlockPos watched = WATCHED.remove(pos);
			if (watched != null) {
				SEEN.put(pos.immutable(), level.getBlockEntity(watched) instanceof MicroHostBlockEntity host ? new TreeMap<>(host.parts()) : Map.of());
			}
		}
	}

	/** Waits for the next notice of the {@link #WITNESS} at a place. */
	static void watch(GameTestHelper helper, BlockPos witness, BlockPos host) {
		SEEN.remove(helper.absolutePos(witness));
		WATCHED.put(helper.absolutePos(witness), helper.absolutePos(host));
	}

	/** The covers the host held at that notice; null when none came. */
	static @Nullable Map<Integer, MicroPart> seen(GameTestHelper helper, BlockPos witness) {
		return SEEN.get(helper.absolutePos(witness));
	}

	/** Every notice of the cores of that name since the game started, in order. */
	static List<String> notices(String name) {
		return List.copyOf(NOTICES.getOrDefault(name, List.of()));
	}

	/** Places a fake core as the item of a real one does; false when it is refused. */
	static boolean place(GameTestHelper helper, BlockPos pos, FakeCore core) {
		return place(helper, pos, FAKE, core);
	}

	static boolean place(GameTestHelper helper, BlockPos pos, MicroHostBlock block, FakeCore core) {
		return MicroHostSwap.place(helper.getLevel(), helper.absolutePos(pos), block, core);
	}

	/** Takes the block entity away as when its chunk unloads, and loads another from what was saved. */
	static void unloadAndLoad(GameTestHelper helper, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(pos);
		BlockEntity old = level.getBlockEntity(at);
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.invoker().onUnload(old, level);
		CompoundTag saved = old.saveWithFullMetadata(level.registryAccess());
		old.setRemoved();
		level.setBlockEntity(BlockEntity.loadStatic(at, level.getBlockState(at), saved, level.registryAccess()));
		helper.assertTrue(level.getBlockEntity(at) != old, "the block entity did not come back as another");
	}

	/** The fake core of a place. */
	static FakeCore core(GameTestHelper helper, BlockPos pos) {
		return (FakeCore) helper.getBlockEntity(pos, MicroHostBlockEntity.class).core();
	}

	static boolean isFake(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).is(FAKE);
	}
}

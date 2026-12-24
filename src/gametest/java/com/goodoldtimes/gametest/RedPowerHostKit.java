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

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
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
			super(properties);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new FakeHost(pos, state);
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

		private String name;
		private int wires;
		private boolean jacket;
		private int face = NONE;
		/** The face whose cover holds it. */
		private int support = NONE;
		private @Nullable MicroHostBlockEntity host;
		private int coverChanges;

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

		MicroHostBlockEntity host() {
			return host;
		}

		int coverChanges() {
			return coverChanges;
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
			return support == NONE || host.supports(Direction.from3DDataValue(support));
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
			return face == NONE ? 0 : 9;
		}

		@Override
		public Object renderData() {
			return List.of(wires, jacket, face);
		}

		@Override
		public void coverChanged() {
			coverChanges++;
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
		}

		@Override
		public void load(ValueInput input) {
			name = input.getStringOr("name", "");
			wires = input.getIntOr("wires", 0);
			jacket = input.getBooleanOr("jacket", false);
			face = input.getIntOr("face", NONE);
			support = input.getIntOr("support", NONE);
		}

		@Override
		public int weakPower(Direction side, int edge) {
			return 0;
		}

		@Override
		public int strongPower(Direction side, int edge) {
			return 0;
		}

		@Override
		public boolean connectsRedstone(Direction side) {
			return false;
		}

		@Override
		public int connectClass(Direction side) {
			return REDSTONE;
		}

		@Override
		public int maxRotation(int part, boolean sneaking) {
			return 0;
		}

		@Override
		public int rotation(int part, boolean sneaking) {
			return 0;
		}

		@Override
		public void rotate(int part, boolean sneaking, int rotation) {
		}

		@Override
		public boolean use(Player player, int part) {
			return false;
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
		return MicroHostSwap.place(helper.getLevel(), helper.absolutePos(pos), FAKE, core);
	}

	static boolean isFake(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).is(FAKE);
	}
}

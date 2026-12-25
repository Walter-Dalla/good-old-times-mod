package com.goodoldtimes.gametest;

import com.goodoldtimes.redpower.FacePartCore;
import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A kind of part on a face that exists only here, to prove {@link FacePartCore} before the first real one. */
final class RedPowerFaceKit {
	private static final Identifier ID = Identifier.fromNamespaceAndPath("good-old-times-gametest", "face_part");
	private static final ResourceKey<Block> KEY = ResourceKey.create(Registries.BLOCK, ID);
	static final MicroHostBlock BLOCK = Registry.register(BuiltInRegistries.BLOCK, KEY, new FaceBlock(
			BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape().noLootTable().setId(KEY)));
	private static final BlockEntityType<FaceHost> HOST = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ID,
			FabricBlockEntityTypeBuilder.create(FaceHost::new, BLOCK).build());

	private RedPowerFaceKit() {
	}

	/** Loads this class, which registers the block; called from a static block of each class that uses it. */
	static void register() {
	}

	private static final class FaceBlock extends MicroHostBlock {
		FaceBlock(Properties properties) {
			super(properties.lightLevel(state -> state.getValue(LIGHT)));
			registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(LIGHT);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new FaceHost(pos, state);
		}
	}

	private static final class FaceHost extends MicroHostBlockEntity {
		FaceHost(BlockPos pos, BlockState state) {
			super(HOST, pos, state);
		}

		@Override
		protected HostCore newCore() {
			return new Part(0, 0);
		}
	}

	/** The network of a level where only parts on faces exist, and no wire. */
	private record PartWorld(Level level) implements SignalWorld {
		@Override
		public SignalNode node(Cell cell) {
			BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
			return level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof MicroHostBlockEntity host
					&& host.core() instanceof SignalNode node ? node : null;
		}

		@Override
		public int outside(Cell cell, int place) {
			return 0;
		}

		@Override
		public boolean cornerOpen(Cell cell, int face, int towards) {
			return true;
		}

		@Override
		public void changed(Cell cell) {
		}

		@Override
		public void settleDust(Cell cell) {
		}
	}

	/** Lights the sides the test says and reads all four at every notice. */
	static final class Part extends FacePartCore {
		private int lit;
		/** The sides that nothing joins. */
		private int closed;
		private int read;
		private int told;

		Part(int face, int rotation) {
			super(face, rotation);
		}

		/** Lights these sides, and tells. */
		void light(int locals) {
			lit = locals;
			host().coreChanged();
			outputsChanged();
		}

		Part close(int locals) {
			closed = locals;
			return this;
		}

		/** Closes these sides and opens the others, as a new configuration does, and tells. */
		void closeNow(int locals) {
			closed = locals;
			sidesChanged();
		}

		/** The sides that had signal at the last notice. */
		int read() {
			return read;
		}

		/** The sides that have signal on a channel now. */
		int readNow(int locals, int channel) {
			return input(locals, channel);
		}

		int told() {
			return told;
		}

		@Override
		public void inputChanged() {
			told++;
			read = input(FaceFrame.ALL, 0);
		}

		@Override
		protected SignalWorld world() {
			return new PartWorld(host().getLevel());
		}

		@Override
		protected int outputs() {
			return lit;
		}

		@Override
		protected int sideClass(int local) {
			return (closed & local) != 0 ? -1 : 0;
		}

		@Override
		protected void saveKind(ValueOutput output) {
			output.putInt("lit", lit);
		}

		@Override
		protected void loadKind(ValueInput input) {
			lit = input.getIntOr("lit", 0);
		}

		@Override
		protected ItemStack item() {
			return new ItemStack(Items.STICK);
		}

		@Override
		protected Object view() {
			return lit;
		}
	}

	/** A red alloy wire alone in its world, lying on a block of the level that a neighbour may power strongly. */
	static final class WireOnABlock implements SignalWorld, SignalNode.Wire {
		private static final Cell CELL = new Cell(0, 0, 0);
		private final Level level;
		private final BlockPos source;
		private final Direction toSource;
		private int strength;
		private boolean askedInTheFlood;

		/** @param toSource from the block the wire lies on to what may power it */
		WireOnABlock(GameTestHelper helper, BlockPos block, Direction toSource) {
			this.level = helper.getLevel();
			this.source = helper.absolutePos(block.relative(toSource));
			this.toSource = toSource;
		}

		/** The strength the engine gives it. */
		int measure() {
			SignalEngine.changed(this, CELL);
			return strength;
		}

		boolean askedInTheFlood() {
			return askedInTheFlood;
		}

		@Override
		public SignalNode node(Cell cell) {
			return cell.equals(CELL) ? this : null;
		}

		@Override
		public int outside(Cell cell, int place) {
			if (place != WireMask.CENTRES) {
				return 0;
			}
			askedInTheFlood |= SignalEngine.searching();
			return level.getDirectSignal(source, toSource) > 0 ? SignalEngine.FULL : 0;
		}

		@Override
		public boolean cornerOpen(Cell cell, int face, int towards) {
			return true;
		}

		@Override
		public void changed(Cell cell) {
		}

		@Override
		public void settleDust(Cell cell) {
		}

		@Override
		public WireKind kind() {
			return WireKind.RED_ALLOY;
		}

		@Override
		public int[] nets() {
			return new int[] {offered()};
		}

		@Override
		public int strength(int net, int channel) {
			return channel == 0 ? strength : -1;
		}

		@Override
		public void strength(int net, int channel, int value) {
			strength = value;
		}

		@Override
		public int offered() {
			return WireMask.edgesOn(0) | 1 << WireMask.CENTRES;
		}

		@Override
		public int connectClass(int face) {
			return WireClass.of(WireKind.RED_ALLOY, -1);
		}

		@Override
		public int cornerMode() {
			return 1;
		}

		@Override
		public int powering(int channel) {
			return 0;
		}

		@Override
		public void inputChanged() {
		}
	}

	/** Puts a part in a place with no question about what holds it. */
	static Part put(GameTestHelper helper, BlockPos pos, Part part) {
		helper.assertTrue(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(pos), BLOCK, part), "the part of the scene was refused");
		return part;
	}

	static boolean isPart(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).is(BLOCK);
	}

	/** The part of a place. */
	static Part partAt(GameTestHelper helper, BlockPos pos) {
		return (Part) helper.getBlockEntity(pos, MicroHostBlockEntity.class).core();
	}
}

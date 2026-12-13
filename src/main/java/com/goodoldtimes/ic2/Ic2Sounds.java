package com.goodoldtimes.ic2;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.machine.MachineKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The sound events of IndustrialCraft 2 (electric items, machines, generators and devices), ids
 * {@code good-old-times:ic2.<name>}.
 * Each one names its files in {@code assets/good-old-times/sounds.json}; the files are under
 * {@code sounds/ic2/} ({@code docs/modpack/README.md} § Regra de uso do material original).
 */
public final class Ic2Sounds {
	/** A wrench turned or removed a block. */
	public static final SoundEvent WRENCH = register("wrench");
	/** A shot of the mining laser in the mining, horizontal or super-heat mode. */
	public static final SoundEvent MINING_LASER = register("mining_laser");
	public static final SoundEvent MINING_LASER_LOW_FOCUS = register("mining_laser_low_focus");
	public static final SoundEvent MINING_LASER_LONG_RANGE = register("mining_laser_long_range");
	/** One shot of the scatter mode, for all its beams. */
	public static final SoundEvent MINING_LASER_SCATTER = register("mining_laser_scatter");
	public static final SoundEvent MINING_LASER_EXPLOSIVE = register("mining_laser_explosive");
	/** A scan paid by either scanner. */
	public static final SoundEvent OD_SCANNER = register("od_scanner");
	/** The insulation cutter took a layer off a cable. */
	public static final SoundEvent INSULATION_CUTTERS = register("insulation_cutters");
	/** A treetap got resin out of a rubber wood. */
	public static final SoundEvent TREETAP = register("treetap");
	/** The chainsaw cut a block: one of its two use sounds at random. */
	public static final SoundEvent CHAINSAW_USE = register("chainsaw_use");
	/** Looped while the chainsaw is the held item. */
	public static final SoundEvent CHAINSAW_IDLE = register("chainsaw_idle");
	/** Once, when the chainsaw stops being the held item. */
	public static final SoundEvent CHAINSAW_STOP = register("chainsaw_stop");
	/** Looped while a jetpack fires. */
	public static final SoundEvent JETPACK_LOOP = register("jetpack_loop");
	/** A drill broke a pickaxe block with a paid operation. */
	public static final SoundEvent DRILL_HARD = register("drill_hard");
	/** A drill broke any other block with a paid operation. */
	public static final SoundEvent DRILL_SOFT = register("drill_soft");
	/** Looped while the local player breaks a block with a drill that can pay. */
	public static final SoundEvent DRILL_USE_LOOP = register("drill_use_loop");
	/** The nano saber was turned on. */
	public static final SoundEvent NANOSABRE_POWERUP = register("nanosabre_powerup");
	/** A hit or a block broken with the saber on: one of its three swing sounds at random. */
	public static final SoundEvent NANOSABRE_SWING = register("nanosabre_swing");
	/** Looped while the held item is a saber that is on. */
	public static final SoundEvent NANOSABRE_IDLE = register("nanosabre_idle");
	/** A right-click of the RE battery moved charge into the hotbar. */
	public static final SoundEvent BATTERY_USE = register("battery_use");
	/** The quantum boots paid a boosted jump. */
	public static final SoundEvent QUANTUM_BOOTS = register("quantum_boots");
	/** Looped while a charged quantum helmet is under water. */
	public static final SoundEvent QUANTUM_HELMET_LOOP = register("quantum_helmet_loop");

	/** Operation sounds of the processing machines. */
	public static final SoundEvent MACERATOR_OP = register("macerator_op");
	public static final SoundEvent EXTRACTOR_OP = register("extractor_op");
	public static final SoundEvent COMPRESSOR_OP = register("compressor_op");
	public static final SoundEvent RECYCLER_OP = register("recycler_op");
	/** An operation was cut before it ended. */
	public static final SoundEvent INTERRUPT_ONE = register("interrupt_one");
	public static final SoundEvent MINER_OP = register("miner_op");
	public static final SoundEvent PUMP_OP = register("pump_op");
	/** A trade done by the Trade-O-Mat. */
	public static final SoundEvent O_MAT = register("o_mat");
	public static final SoundEvent ELECTRO_FURNACE_LOOP = register("electro_furnace_loop");
	public static final SoundEvent TELE_CHARGED_LOOP = register("tele_charged_loop");
	public static final SoundEvent TELE_USE = register("tele_use");

	/** Loops of the generators while they produce. */
	public static final SoundEvent GENERATOR_LOOP = register("generator_loop");
	public static final SoundEvent GEOTHERMAL_LOOP = register("geothermal_loop");
	public static final SoundEvent WATERMILL_LOOP = register("watermill_loop");
	public static final SoundEvent WIND_GEN_LOOP = register("wind_gen_loop");
	public static final SoundEvent MASS_FAB_LOOP = register("mass_fab_loop");
	public static final SoundEvent MASS_FAB_SCRAP_SOLO = register("mass_fab_scrap_solo");
	public static final SoundEvent NUCLEAR_REACTOR_LOOP = register("nuclear_reactor_loop");
	/** The three Geiger counter loops of the reactor, by its output. */
	public static final SoundEvent GEIGER_LOW_EU = register("geiger_low_eu");
	public static final SoundEvent GEIGER_MED_EU = register("geiger_med_eu");
	public static final SoundEvent GEIGER_HIGH_EU = register("geiger_high_eu");

	public static final SoundEvent TERRAFORMER_LOOP = register("terraformer_loop");
	/** The painter coloured a block. */
	public static final SoundEvent PAINTER = register("painter");
	/** The dynamite remote detonated its charges. */
	public static final SoundEvent DYNAMITE_REMOTE = register("dynamite_remote");

	private static final Loops<Block, BlockLoop> BLOCK_LOOPS = new Loops<>();

	private Ic2Sounds() {
	}

	/**
	 * What a block plays while it works: {@code loops} answers, for the current block state, every
	 * sound that loops at the block centre (an empty list is silence); {@code start} plays once when
	 * the list stops being empty, {@code stop} once when it becomes empty again. The client reads it
	 * for the loaded blocks near the player.
	 */
	public record BlockLoop(@Nullable SoundEvent start, Function<BlockState, List<SoundEvent>> loops, @Nullable SoundEvent stop) {
	}

	/**
	 * One value per key, the first registered: a second registration of the same key is a mistake
	 * and is refused. Holds no game state, so it is usable without the game loaded.
	 */
	public static final class Loops<K, V> {
		private final Map<K, V> entries = new LinkedHashMap<>();

		/** Records {@code value} for {@code key}; {@link IllegalArgumentException} if the key already has one. */
		public void put(K key, V value) {
			V previous = entries.putIfAbsent(key, value);
			if (previous != null) {
				throw new IllegalArgumentException(key + " already has a loop");
			}
		}

		public @Nullable V get(K key) {
			return entries.get(key);
		}

		public int size() {
			return entries.size();
		}
	}

	/** {@code loop} plays while the block's {@code active} property is true. */
	public static void blockLoop(Block block, SoundEvent loop) {
		blockLoop(block, null, loop, null);
	}

	/** {@code loop} plays while the block's {@code active} property is true, with a sound when it turns on and off. */
	public static void blockLoop(Block block, @Nullable SoundEvent start, SoundEvent loop, @Nullable SoundEvent stop) {
		List<SoundEvent> playing = List.of(loop);
		BLOCK_LOOPS.put(block, new BlockLoop(start, state -> isActive(state) ? playing : List.of(), stop));
	}

	/** Every loop {@code loops} answers for the current state plays; no start or stop sound. */
	public static void blockLoop(Block block, Function<BlockState, List<SoundEvent>> loops) {
		BLOCK_LOOPS.put(block, new BlockLoop(null, loops, null));
	}

	/** The loop registered for {@code block}, or null when it plays none. */
	public static @Nullable BlockLoop blockLoopOf(Block block) {
		return BLOCK_LOOPS.get(block);
	}

	/** Whether the state has a boolean property named {@code active} and it is true. */
	public static boolean isActive(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property instanceof BooleanProperty flag && property.getName().equals("active")) {
				return state.getValue(flag);
			}
		}
		return false;
	}

	/**
	 * The sound of one operation of a machine: {@code operation} plays once from the start of each
	 * operation and is cut when it ends; an operation cut before its end also plays
	 * {@code interrupt} (none when null).
	 */
	public record BlockOperation(SoundEvent operation, @Nullable SoundEvent interrupt) {
	}

	/** The block event that carries an operation event to the clients. */
	public static final int OPERATION_EVENT = 70;
	/** Operation events: one began, one was cut before its end, one ended. */
	public static final int OPERATION_START = 0;
	public static final int OPERATION_INTERRUPT = 1;
	public static final int OPERATION_END = 2;

	/** The client's side of the operation events, set by the client at start. */
	public interface OperationListener {
		void onOperation(Level level, BlockPos pos, BlockOperation sound, int event);
	}

	private static final Loops<Block, BlockOperation> BLOCK_OPERATIONS = new Loops<>();
	private static @Nullable OperationListener operationListener;

	/** {@code block} plays {@code operation} once per operation, and {@code interrupt} when one is cut. */
	public static void blockOperation(Block block, SoundEvent operation, @Nullable SoundEvent interrupt) {
		BLOCK_OPERATIONS.put(block, new BlockOperation(operation, interrupt));
	}

	/** The operation sound registered for {@code block}, or null when it has none. */
	public static @Nullable BlockOperation blockOperationOf(Block block) {
		return BLOCK_OPERATIONS.get(block);
	}

	/** Called once by the client. */
	public static void listenToOperations(OperationListener listener) {
		operationListener = listener;
	}

	/**
	 * Server: the machine at {@code pos} began, cut or ended an operation. Plays the interrupt
	 * sound of a cut for everyone near and sends the event to the clients near; nothing for a block
	 * without an operation sound.
	 */
	public static void operation(Level level, BlockPos pos, int event) {
		if (level.isClientSide()) {
			return;
		}
		Block block = level.getBlockState(pos).getBlock();
		BlockOperation sound = BLOCK_OPERATIONS.get(block);
		if (sound == null) {
			return;
		}
		if (event == OPERATION_INTERRUPT && sound.interrupt() != null) {
			level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound.interrupt(), SoundSource.BLOCKS, 1.0F, 1.0F);
		}
		level.blockEvent(pos, block, OPERATION_EVENT, event);
	}

	/**
	 * Both sides, from the block entity's {@code triggerEvent}: whether {@code id} is an operation
	 * event (true sends it on to the clients); on a client it reaches the listener.
	 */
	public static boolean operationEvent(Level level, BlockPos pos, int id, int event) {
		if (id != OPERATION_EVENT) {
			return false;
		}
		BlockOperation sound = BLOCK_OPERATIONS.get(level.getBlockState(pos).getBlock());
		if (level.isClientSide() && sound != null && operationListener != null) {
			operationListener.onOperation(level, pos, sound, event);
		}
		return true;
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, GoodOldTimes.id("ic2." + name),
				SoundEvent.createVariableRangeEvent(GoodOldTimes.id("ic2." + name)));
	}

	/**
	 * Called once from {@link Ic2#register()}, after the areas: loads the class, which registers the
	 * events, and records the loops of the machines and generators
	 * ({@code docs/modpack/industrialcraft-2-maquinas.md} and {@code industrialcraft-2-geradores.md}, § Sons).
	 */
	public static void register() {
		// Processing machines: the operation file once per operation; the iron furnace, the
		// induction furnace and the electrolyzer are silent, as in 1.95b.
		blockOperation(Ic2Machines.electricBlock(MachineKind.MACERATOR), Ic2Sounds.MACERATOR_OP, Ic2Sounds.INTERRUPT_ONE);
		blockOperation(Ic2Machines.electricBlock(MachineKind.EXTRACTOR), Ic2Sounds.EXTRACTOR_OP, Ic2Sounds.INTERRUPT_ONE);
		blockOperation(Ic2Machines.electricBlock(MachineKind.COMPRESSOR), Ic2Sounds.COMPRESSOR_OP, Ic2Sounds.INTERRUPT_ONE);
		blockOperation(Ic2Machines.electricBlock(MachineKind.RECYCLER), Ic2Sounds.RECYCLER_OP, Ic2Sounds.INTERRUPT_ONE);
		blockOperation(Ic2Machines.electricBlock(MachineKind.ELECTRIC_FURNACE), Ic2Sounds.ELECTRO_FURNACE_LOOP, null);
		// Generators: one loop while lit; the solar panel is silent.
		blockLoop(Ic2Generators.block(GeneratorKind.GENERATOR), Ic2Sounds.GENERATOR_LOOP);
		blockLoop(Ic2Generators.block(GeneratorKind.GEOTHERMAL), Ic2Sounds.GEOTHERMAL_LOOP);
		blockLoop(Ic2Generators.block(GeneratorKind.WATER_MILL), Ic2Sounds.WATERMILL_LOOP);
		blockLoop(Ic2Generators.block(GeneratorKind.WIND_MILL), Ic2Sounds.WIND_GEN_LOOP);
		// Mass fabricator: its loop while working, and the scrap loop over it while amplified.
		blockLoop(Ic2Machines.MASS_FABRICATOR, state -> !isActive(state) ? List.of()
				: state.getValue(MachineBlock.Fabricator.SCRAP) ? List.of(Ic2Sounds.MASS_FAB_LOOP, Ic2Sounds.MASS_FAB_SCRAP_SOLO)
				: List.of(Ic2Sounds.MASS_FAB_LOOP));
	}

	/** Plays {@code sound} once at {@code at}, from the server so every player near hears it; nothing on a client. */
	public static void play(Level level, Entity at, SoundEvent sound) {
		if (!level.isClientSide()) {
			level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
		}
	}

	/** Plays {@code sound} once at the centre of the block at {@code pos}, from the server; nothing on a client. */
	public static void play(Level level, BlockPos pos, SoundEvent sound) {
		if (!level.isClientSide()) {
			level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.PLAYERS, 1.0F, 1.0F);
		}
	}
}

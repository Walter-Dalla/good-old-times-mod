package com.goodoldtimes.redpower;

import java.util.Set;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;

/** The eleven item machines of RedPower 2: what differs between them that is not work. */
public enum MachineKind {
	DEPLOYER("deployer", Trait.MACHINE, Trait.WORK_FACE_APART),
	BLOCK_BREAKER("block_breaker", Trait.MACHINE, Trait.TUBE_PORT, Trait.WORK_FACE_APART),
	TRANSPOSER("transposer", Trait.MACHINE, Trait.TUBE_PORT, Trait.TOUCHED),
	FILTER("redpower_filter", Trait.MACHINE, Trait.TUBE_PORT, Trait.TOUCHED),
	ITEM_DETECTOR("item_detector", Trait.MACHINE, Trait.TUBE_PORT, Trait.EMITS),
	REGULATOR("regulator", Trait.MACHINE, Trait.TUBE_PORT, Trait.EMITS),
	EJECTOR("ejector", Trait.MACHINE, Trait.TUBE_PORT),
	RELAY("redpower_relay", Trait.MACHINE, Trait.TUBE_PORT),
	/** Not a machine: a chest that is placed and turned as one. */
	BUFFER_CHEST("buffer_chest"),
	IGNITER("igniter", Trait.MACHINE),
	ASSEMBLER("assembler", Trait.MACHINE, Trait.WORK_FACE_APART);

	public enum Trait {
		/** It is a machine: it has a clock and flags, and redstone dust and wires turn to it. */
		MACHINE,
		/** Tubes join it: {@link TubePort#LOOKUP} finds it. */
		TUBE_PORT,
		/** Its work face neither joins a RedPower wire nor reads redstone. */
		WORK_FACE_APART,
		/** The flag {@link MachineBlockEntity.Flag#POWERED} is what it gives, not what it reads. */
		EMITS,
		/** Its work face yields a little, so that what lies against it touches it. */
		TOUCHED
	}

	static final StreamCodec<ByteBuf, MachineKind> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(index -> values()[index], MachineKind::ordinal);

	private final String id;
	private final Set<Trait> traits;

	MachineKind(String id, Trait... traits) {
		this.id = id;
		this.traits = Set.of(traits);
	}

	/** The path of its block. */
	public String id() {
		return id;
	}

	public boolean has(Trait trait) {
		return traits.contains(trait);
	}

	public Block block() {
		return BuiltInRegistries.BLOCK.getValue(GoodOldTimes.id(id));
	}

	/** A new work for one block entity. */
	MachineWork work() {
		return switch (this) {
			case TRANSPOSER -> new BasicWorks.Transposer();
			case BLOCK_BREAKER -> new BasicWorks.Breaker();
			case BUFFER_CHEST -> new StoreWorks.Buffer();
			case EJECTOR -> new StoreWorks.Ejector();
			case RELAY -> new StoreWorks.Relay();
			case FILTER, ITEM_DETECTOR, REGULATOR -> SorterWorks.of(this);
			case DEPLOYER, IGNITER, ASSEMBLER -> DeployerWorks.of(this);
		};
	}
}

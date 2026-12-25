package com.goodoldtimes.wirelessredstone;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.FacePartCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.JamRule;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A wireless transmitter, receiver or jammer lying on a face of its block. Its back alone reads or gives signal; the
 * other three sides of a transmitter and of a receiver join nothing but a ribbon cable, and those of a jammer nothing.
 * Which of the three it is, the block says, and it is not saved again.
 *
 * <p>Spec: {@code codechicken/wirelessredstone/redpower/} of WR-CBE RedPower 1.2.2: {@code TileRPWireless.java},
 * {@code TileRPTransmitter.java}, {@code TileRPReceiver.java} and {@code TileRPJammer.java}.
 */
public final class WirelessPartCore extends FacePartCore {
	private static final String FREQUENCY = "frequency";
	private static final String POWERED = "powered";
	private static final String JAMMED = "jammed";
	private static final String BLINK = "blink";
	private static final String SPIN_OFFSET = "spin_offset";

	private final int type;
	private int frequency = Ether.NO_FREQUENCY;
	/** The signal last read by a transmitter or a jammer, which a jam puts out; whether a receiver is lit. */
	private boolean on;
	private boolean jammed;
	/** The bits of the blink of a jam, 0 for none. */
	private int blink;
	/** Ticks until the next step of the blink, 0 with none to come. */
	private int blinkIn;
	private int spinOffset;
	/**
	 * Of a receiver placed or loaded that was not told the state of its frequency yet: what it lights may not match its
	 * saved light.
	 */
	private boolean unsettled = true;
	/** While a jammed part is tuned: the jam that goes on is no new one. */
	private boolean tuning;
	/** While it is written for a client, which also gets what no disk keeps. */
	private boolean sending;

	/**
	 * What is drawn of a wireless part.
	 *
	 * @param type       {@link PartRule#TRANSMITTER}, {@link PartRule#RECEIVER} or {@link PartRule#JAMMER}
	 * @param on         whether a transmitter or a jammer has signal on its back, or a receiver is lit; a jammer works while it is not
	 * @param blink      the bits of {@link PartRule#blinkStart}, 0 for none
	 * @param spinOffset of a transmitter {@link PartRule#spinOffset}, of a receiver {@link PartRule#receiverSpinOffset}
	 */
	public record View(int type, int face, int rotation, boolean on, boolean jammed, int frequency, int blink, int spinOffset) {
	}

	/** @param type {@link PartRule#TRANSMITTER}, {@link PartRule#RECEIVER} or {@link PartRule#JAMMER} */
	public WirelessPartCore(int type, int face, int rotation) {
		super(face, rotation);
		this.type = type;
		this.spinOffset = firstSpinOffset();
	}

	/** As after a load: a transmitter turns from time 0 when it is on, and stands when it is not ({@code TileRPTransmitter.java:131-139}). */
	private int firstSpinOffset() {
		return type == PartRule.TRANSMITTER && !on ? -1 : 0;
	}

	/** The block entity of a part of the ether, which hands to the part what the ether, the screen and the remote ask. */
	abstract static class TunedHost extends MicroHostBlockEntity
			implements WirelessNode.Tuned, FrequencyPayloads.Tunable, RemoteItem.FrequencyHolder {
		TunedHost(BlockEntityType<?> type, BlockPos pos, BlockState state) {
			super(type, pos, state);
		}

		/** Null in a block that a command made with nothing in it. */
		final @Nullable WirelessPartCore part() {
			return (WirelessPartCore) core();
		}

		@Override
		public int frequency() {
			WirelessPartCore part = part();
			return part == null ? Ether.NO_FREQUENCY : part.frequency;
		}

		@Override
		public Vec3 focus(BlockPos pos) {
			WirelessPartCore part = part();
			return part == null ? Vec3.atCenterOf(pos) : part.focus();
		}

		@Override
		public void jammed(boolean jammed) {
			WirelessPartCore part = part();
			if (part != null) {
				part.jam(jammed);
			}
		}

		@Override
		public void tune(int frequency) {
			WirelessPartCore part = part();
			if (part != null) {
				part.tune(frequency);
			}
		}

		@Override
		public void setFrequency(int frequency) {
			tune(frequency);
		}

		@Override
		public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
			WirelessPartCore part = part();
			if (part == null) {
				return super.getUpdateTag(registries);
			}
			part.sending = true;
			try {
				return super.getUpdateTag(registries);
			} finally {
				part.sending = false;
			}
		}
	}

	private ServerLevel level() {
		return (ServerLevel) host().getLevel();
	}

	private BlockPos pos() {
		return host().getBlockPos();
	}

	// ---- the ether ----

	@Override
	public void placed() {
		on = type != PartRule.RECEIVER && hasSignal();
		spinOffset = firstSpinOffset();
		enter();
		host().coreChanged();
	}

	/**
	 * Only the saved state counts here. At the end of the tick the ether asks {@link #transmits} and tells a receiver. A
	 * jammer reads nothing until something beside it changes, as in the original ({@code TileRPJammer.java:34-36}).
	 */
	@Override
	public void loaded() {
		super.loaded();
		if (type == PartRule.JAMMER) {
			enter();
		} else {
			WirelessNode.loaded(level(), pos(), frequency, type == PartRule.RECEIVER);
		}
	}

	@Override
	public void removed() {
		leave();
	}

	@Override
	public void lifted() {
		leave();
	}

	@Override
	public void landed() {
		enter();
	}

	@Override
	protected void besideArrived() {
		if (type != PartRule.JAMMER) {
			super.besideArrived();
		}
	}

	/** A jammer works while it has no signal ({@code TileRPJammer.java:36-60}); called for one with nothing new, it starts the waits around it again. */
	private void enter() {
		switch (type) {
			case PartRule.TRANSMITTER -> WirelessNode.setTransmitter(level(), pos(), frequency, transmits());
			case PartRule.RECEIVER -> WirelessNode.addReceiver(level(), pos(), frequency);
			default -> JamServer.setJammer(level(), pos(), focus(), !on);
		}
	}

	private void leave() {
		switch (type) {
			case PartRule.TRANSMITTER -> WirelessNode.removeTransmitter(level(), pos(), frequency);
			case PartRule.RECEIVER -> WirelessNode.removeReceiver(level(), pos(), frequency);
			default -> JamServer.removeJammer(level(), pos());
		}
	}

	/**
	 * Whether there is signal on the back. The last one read holds while a block that may give it is in a chunk that is not
	 * loaded: a part whose lever is beyond the border of the loaded area would go off, and hear nothing more.
	 */
	private boolean hasSignal() {
		return input(FaceFrame.BACK, 0) != 0 || on && !isSourceLoaded();
	}

	/**
	 * Whether the chunk of the block behind is loaded and, when that block is solid and so hands on the power of its
	 * neighbours, those of the blocks around it.
	 */
	private boolean isSourceLoaded() {
		Level level = host().getLevel();
		BlockPos behind = pos().relative(Direction.from3DDataValue(worldFace(FaceFrame.BACK)));
		if (!level.hasChunkAt(behind)) {
			return false;
		}
		if (!level.getBlockState(behind).isRedstoneConductor(level, behind)) {
			return true;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (!level.hasChunkAt(behind.relative(side))) {
				return false;
			}
		}
		return true;
	}

	/** Keeps a new input. A transmitter turns its pearl with it. */
	private void read(boolean signal) {
		on = signal;
		if (type == PartRule.TRANSMITTER) {
			spinOffset = PartRule.spinOffset(spinOffset, level().getGameTime(), signal);
		}
	}

	/**
	 * What a transmitter sends when it enters the ether: the signal it has now, which it keeps. The original sends the one
	 * it saved, and so comes back dark from a jam that a load cut short ({@code TileRPTransmitter.java:53-57}, 143-145).
	 */
	boolean transmits() {
		if (jammed) {
			return false;
		}
		boolean signal = hasSignal();
		if (signal != on) {
			read(signal);
			changed();
		}
		return on;
	}

	/** A jammed transmitter may go off, and not on ({@code TileRPTransmitter.java:33-40}). A notice that changes nothing tells nobody. */
	@Override
	public void inputChanged() {
		if (type == PartRule.RECEIVER) {
			return;
		}
		boolean signal = hasSignal();
		if (signal == on || signal && jammed) {
			return;
		}
		read(signal);
		enter();
		changed();
	}

	/** Told by the ether. A jammed receiver is out of it, but may still have been waiting for its chunk. */
	void frequencyChanged(boolean lit) {
		if (!jammed && (unsettled || lit != on)) {
			light(lit);
		}
	}

	private void light(boolean lit) {
		unsettled = false;
		on = lit;
		host().coreChanged();
		outputsChanged();
	}

	/**
	 * A jam puts the part out, and stops the pearl of a receiver; that of a transmitter goes on turning, as in the original
	 * ({@code TileRPTransmitter.java:53-57}, {@code TileRPReceiver.java:34-47}). After the end the ether asks a
	 * transmitter for its signal and tells a receiver the state of its frequency. Both ends make the pearl blink
	 * ({@code TileRPWireless.java:79-92}).
	 */
	private void jam(boolean jams) {
		if (tuning) {
			return;
		}
		if (jams || jammed) {
			blink = PartRule.blinkStart(level().getRandom()::nextInt);
			// A step that is still to come of an earlier blink is not put off ({@code TileExtended.java:55-61}).
			blinkIn = blinkIn == 0 ? PartRule.BLINK_TICKS : blinkIn;
		}
		jammed = jams;
		if (type == PartRule.RECEIVER) {
			spinOffset = PartRule.receiverSpinOffset(spinOffset, level().getGameTime(), !jams);
		}
		if (jams && type == PartRule.RECEIVER) {
			light(false);
			return;
		}
		if (jams) {
			on = false;
		}
		changed();
	}

	@Override
	public void tick() {
		if (blinkIn > 0 && --blinkIn == 0) {
			blink = PartRule.blinkStep(blink);
			blinkIn = blink == 0 ? 0 : PartRule.BLINK_TICKS;
			changed();
		}
	}

	/** The turn of a jammer that goes on working moves the point its bolts leave from; one that stops or starts by it has told already. */
	@Override
	public void rotate(int part, boolean sneaking, int rotation) {
		int before = rotation();
		boolean had = on;
		super.rotate(part, sneaking, rotation);
		if (type == PartRule.JAMMER && rotation() != before && !had && !on) {
			enter();
		}
	}

	/**
	 * A jammed part stays jammed on the new frequency, for a new term, and blinks no more for it. A jammed receiver takes the
	 * state of that frequency all the same, and keeps it when the frequency changes: a quirk of the original, which hears it
	 * on the way out of the ether ({@code TileRPTransmitter.java:113-125}, {@code TileRPReceiver.java:110-124}).
	 */
	private void tune(int tuned) {
		boolean wasJammed = jammed;
		leave();
		frequency = tuned;
		enter();
		if (wasJammed) {
			tuning = true;
			JamServer.jamNode(level(), pos(), JamRule.term(level().getRandom()::nextInt));
			tuning = false;
		}
		if (type == PartRule.RECEIVER && (wasJammed || tuned == Ether.NO_FREQUENCY)) {
			boolean lit = tuned != Ether.NO_FREQUENCY && WirelessNode.isOn(level().getServer(), tuned);
			if (lit != on) {
				light(lit);
			}
		}
		changed();
	}

	/** Saves and sends the part, and tells the blocks around as the original does at each change ({@code TileExtended.java:71-75}). */
	private void changed() {
		host().coreChanged();
		host().notifyAround();
	}

	/** The point of the level a bolt leaves a jammer from, or ends at in another part. */
	private Vec3 focus() {
		double[] offset = PartRule.focusOffset(type);
		return Vec3.atCenterOf(host().getBlockPos())
				.add(towards(worldFace(FaceFrame.FRONT)).scale(offset[0]))
				.add(towards(face() ^ 1).scale(offset[1]))
				.add(towards(worldFace(FaceFrame.RIGHT)).scale(offset[2]));
	}

	private static Vec3 towards(int face) {
		return Direction.from3DDataValue(face).getUnitVec3();
	}

	@Override
	protected SignalWorld world() {
		return WireWorld.of(host().getLevel());
	}

	@Override
	protected int outputs() {
		return type == PartRule.RECEIVER && on ? FaceFrame.BACK : 0;
	}

	@Override
	protected int sideClass(int local) {
		if (local == FaceFrame.BACK) {
			return WireClass.REDSTONE;
		}
		return type == PartRule.JAMMER ? -1 : WireClass.RIBBON;
	}

	/**
	 * A click that does not sneak opens the screen of a transmitter or a receiver, but not one on its cover
	 * ({@code TileRPWireless.java:120-137}).
	 */
	@Override
	public boolean use(Player player, int part) {
		if (type == PartRule.JAMMER || part != face() || player.isSecondaryUseActive()) {
			return false;
		}
		if (player instanceof ServerPlayer server) {
			FrequencyPayloads.openAt(server, pos());
		}
		return true;
	}

	/** The jam is forgotten with a load, as in the original ({@code TileRPWireless.java:43-46}): only a client is told of it. */
	@Override
	protected void saveKind(ValueOutput output) {
		output.putInt(FREQUENCY, frequency);
		output.putBoolean(POWERED, on);
		if (sending) {
			output.putBoolean(JAMMED, jammed);
			output.putInt(BLINK, blink);
			output.putInt(SPIN_OFFSET, spinOffset);
		}
	}

	@Override
	protected void loadKind(ValueInput input) {
		int saved = input.getIntOr(FREQUENCY, Ether.NO_FREQUENCY);
		frequency = Ether.isFrequency(saved) ? saved : Ether.NO_FREQUENCY;
		on = input.getBooleanOr(POWERED, false);
		jammed = input.getBooleanOr(JAMMED, false);
		blink = input.getIntOr(BLINK, 0);
		blinkIn = 0;
		spinOffset = input.getIntOr(SPIN_OFFSET, firstSpinOffset());
		unsettled = true;
	}

	/** The item with the id of its block; empty while there is none. */
	@Override
	protected ItemStack item() {
		return BuiltInRegistries.ITEM.getOptional(BuiltInRegistries.BLOCK.getKey(host().getBlockState().getBlock()))
				.map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	@Override
	protected Object view() {
		return new View(type, face(), rotation(), on, jammed, frequency, blink, spinOffset);
	}
}

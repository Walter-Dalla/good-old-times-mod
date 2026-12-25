package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.redpower.FacePartCore;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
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

	private final int type;
	private int frequency = Ether.NO_FREQUENCY;
	/** The signal last read by a transmitter or a jammer, which a jam puts out; whether a receiver is lit. */
	private boolean on;
	private boolean jammed;
	/** The bits of the blink of a jam, 0 for none. */
	private int blink;
	private int spinOffset;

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

	/** The frequency it is tuned to, 0 for none; always 0 on a jammer. */
	int frequency() {
		return frequency;
	}

	/** The point of the level a bolt leaves a jammer from, or ends at in another part. */
	Vec3 focus() {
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

	@Override
	public void inputChanged() {
	}

	/** The jam is forgotten with a load, as in the original ({@code TileRPWireless.java:43-46}). */
	@Override
	protected void saveKind(ValueOutput output) {
		output.putInt(FREQUENCY, frequency);
		output.putBoolean(POWERED, on);
	}

	@Override
	protected void loadKind(ValueInput input) {
		int saved = input.getIntOr(FREQUENCY, Ether.NO_FREQUENCY);
		frequency = Ether.isFrequency(saved) ? saved : Ether.NO_FREQUENCY;
		on = input.getBooleanOr(POWERED, false);
		jammed = false;
		blink = 0;
		spinOffset = firstSpinOffset();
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

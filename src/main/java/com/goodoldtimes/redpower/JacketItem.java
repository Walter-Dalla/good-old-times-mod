package com.goodoldtimes.redpower;

import java.util.List;

import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;
import com.goodoldtimes.redpower.wiring.WireKind;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A wire in a jacket, which runs through the middle of a block and needs nothing to hold it. {@link RedPowerMicro#PART}
 * says the material, as the thin cover the jacket is made of; it does not make this item a microblock.
 * Spec: {@code RedPowerWiring-2.0pr5b2/eloraam/wiring/MicroPlacementJacket.java}.
 */
public final class JacketItem extends Item {
	/** The cover a jacket is made of. */
	static final Micro.Shape THIN_COVER = new Micro.Shape(Micro.Family.COVER, 1);

	private static final int NO_COLOUR = -1;

	private final WireKind kind;

	public JacketItem(Properties properties, WireKind kind) {
		super(properties);
		this.kind = kind;
	}

	public WireKind kind() {
		return kind;
	}

	/** Items of this one in a material ({@link MicroMaterials.Material#id}). */
	public ItemStack stack(String material, int count) {
		ItemStack stack = new ItemStack(this, count);
		stack.set(RedPowerMicro.PART, new MicroPart(THIN_COVER, material));
		return stack;
	}

	/** The materials a jacket may be of: all but glass. */
	static List<MicroMaterials.Material> materials() {
		return MicroMaterials.all().stream().filter(material -> !material.transparent()).toList();
	}

	/** Whether a jacket may be of the material of a part; not of one that this version does not know. */
	static boolean takes(@Nullable MicroPart part) {
		MicroMaterials.Material material = part == null ? null : part.knownMaterial();
		return material != null && !material.transparent();
	}

	/** The clicked block when it has room in its middle, else the one in front of it. */
	@Override
	public InteractionResult useOn(UseOnContext click) {
		MicroPart part = click.getItemInHand().get(RedPowerMicro.PART);
		if (!takes(part)) {
			return InteractionResult.FAIL;
		}
		Level level = click.getLevel();
		BlockPos clicked = click.getClickedPos();
		if (level.getBlockEntity(clicked) instanceof MicroHostBlockEntity && enters(level, clicked, part.material())) {
			return WireItem.placed(click, clicked);
		}
		BlockPos next = clicked.relative(click.getClickedFace());
		return enters(level, next, part.material()) ? WireItem.placed(click, next) : InteractionResult.FAIL;
	}

	/** Around the middle of the wires that are there, or as a new wire; the client only answers whether it would go there. */
	private boolean enters(Level level, BlockPos pos, String material) {
		if (level.getBlockEntity(pos) instanceof MicroHostBlockEntity host && host.core() instanceof WireCore wire) {
			if (!wire.canAddJacket(kind, material)) {
				return false;
			}
			if (!level.isClientSide()) {
				wire.addJacket(material);
			}
			return true;
		}
		return WireItem.enters(level, pos, new WireCore(kind, NO_COLOUR, 0, material));
	}

	/** The name with the one of the material's block; an unknown material shows its id. */
	@Override
	public Component getName(ItemStack stack) {
		MicroPart part = stack.get(RedPowerMicro.PART);
		if (part == null) {
			return super.getName(stack);
		}
		Block block = part.block();
		return Component.translatable(getDescriptionId() + ".of", block == null ? Component.literal(part.material()) : block.getName());
	}
}

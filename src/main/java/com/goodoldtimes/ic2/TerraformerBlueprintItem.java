package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.device.TerraformProgram;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A terraforming blueprint: blank, or holding one {@link TerraformProgram}. A programmed one used
 * on a terraformer goes into it, throwing out the one that was there; it acts before the block's
 * own use, as the wrench does. The player who puts the cultivation blueprint in, in the End, gets
 * {@link #END_CULTIVATION_ADVANCEMENT}.
 */
public class TerraformerBlueprintItem extends Item implements Wrenchable.UsedFirst {
	/** The advancement of the player who puts the cultivation blueprint into a terraformer in the End. */
	public static final String END_CULTIVATION_ADVANCEMENT = "terraform_end_cultivation";

	private final @Nullable TerraformProgram program;

	/** @param program the program, or {@code null} for the blank blueprint */
	public TerraformerBlueprintItem(@Nullable TerraformProgram program, Item.Properties properties) {
		super(properties);
		this.program = program;
	}

	/** The program; {@code null} for the blank blueprint. */
	public @Nullable TerraformProgram program() {
		return program;
	}

	@Override
	public InteractionResult useFirst(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, Direction face) {
		if (program == null || !(level.getBlockEntity(pos) instanceof TerraformerBlockEntity terraformer)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			terraformer.insertBlueprint(stack.split(1));
			if (awardsEndCultivation(program, level.dimension()) && player instanceof ServerPlayer serverPlayer) {
				Ic2Advancements.award(serverPlayer, END_CULTIVATION_ADVANCEMENT);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Whether putting a blueprint of {@code program} into a terraformer in {@code dimension} gives {@link #END_CULTIVATION_ADVANCEMENT}: the cultivation one, in the End. */
	public static boolean awardsEndCultivation(TerraformProgram program, ResourceKey<Level> dimension) {
		return program == TerraformProgram.CULTIVATION && dimension == Level.END;
	}

	/** The same as {@link #useFirst}, for a player who sneaks (the block's use is skipped then). */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		return useFirst(context.getItemInHand(), context.getLevel(), context.getClickedPos(), player, context.getHand(),
				context.getClickedFace());
	}
}

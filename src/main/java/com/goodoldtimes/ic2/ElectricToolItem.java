package com.goodoldtimes.ic2;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An electric tool of IndustrialCraft 2 ({@code docs/modpack/industrialcraft-2-ferramentas.md}
 * § Ferramentas elétricas). It has no durability: its bar shows the charge, it is neither
 * enchantable nor repairable. While the charge pays one operation it digs at its speed on the
 * blocks of its {@link Mining}; with less, at speed 1 on every block. Each block broken spends one
 * operation. Whether a block drops is the tool type's and level's call and never the charge's, as
 * in 1.2.5.
 */
public class ElectricToolItem extends Item implements ElectricItem {
	private final ElectricSpec spec;
	private final int operationCost;
	private final float speed;
	private final Mining mining;

	public ElectricToolItem(Item.Properties properties, ElectricSpec spec, int operationCost, float speed, Mining mining) {
		super(properties);
		this.spec = spec;
		this.operationCost = operationCost;
		this.speed = speed;
		this.mining = mining;
	}

	/**
	 * The blocks a tool is fast on and those it harvests.
	 *
	 * @param toolType          the game's {@code mineable} tag of the tool's type: fast on it, and it harvests it; {@code null} for none
	 * @param incorrectForDrops the game's {@code incorrect_for_<level>_tool} tag: never harvested; {@code null} with no type
	 * @param fastTags          more tags the tool is fast on, without harvesting them
	 * @param fastBlocks        more blocks the tool is fast on, without harvesting them
	 */
	public record Mining(@Nullable TagKey<Block> toolType, @Nullable TagKey<Block> incorrectForDrops, List<TagKey<Block>> fastTags,
			Set<Block> fastBlocks) {
		/** Fast on nothing, harvests nothing a tool is needed for. */
		public static final Mining NONE = new Mining(null, null, List.of(), Set.of());

		boolean isFast(BlockState state) {
			if (toolType != null && state.is(toolType) || fastBlocks.contains(state.getBlock())) {
				return true;
			}
			for (TagKey<Block> tag : fastTags) {
				if (state.is(tag)) {
					return true;
				}
			}
			return false;
		}

		boolean harvests(BlockState state) {
			return toolType != null && state.is(toolType) && (incorrectForDrops == null || !state.is(incorrectForDrops));
		}
	}

	@Override
	public ElectricSpec spec() {
		return spec;
	}

	/** EU one operation costs. */
	public int operationCost() {
		return operationCost;
	}

	/** Whether the charge pays one operation. */
	public boolean canOperate(ItemStack stack) {
		return Ic2Electric.canUse(stack, operationCost);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return canOperate(stack) && mining.isFast(state) ? speed : 1.0F;
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return mining.harvests(state);
	}

	/**
	 * Any block broken costs one operation, paid when the charge can. A drill that paid plays its
	 * hard sound on a pickaxe block and its soft sound on any other.
	 */
	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
		if (!level.isClientSide()) {
			boolean paid = Ic2Electric.use(stack, operationCost, miner instanceof Player player ? player : null);
			if (paid && isDrill(stack)) {
				Ic2Sounds.play(level, pos, state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? Ic2Sounds.DRILL_HARD : Ic2Sounds.DRILL_SOFT);
			}
		}
		return true;
	}

	/** Whether {@code stack} is one of the two drills. */
	public static boolean isDrill(ItemStack stack) {
		return stack.is(Ic2Tools.MINING_DRILL) || stack.is(Ic2Tools.DIAMOND_DRILL);
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return Ic2Electric.barVisible(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Ic2Electric.barWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Ic2Electric.barColor(stack);
	}
}

package com.goodoldtimes.ee2.device;

import java.util.OptionalLong;

import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.NovaBlock;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.area.Shape.Look;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Mercurial Eye ({@code docs/modpack/equivalent-exchange-2-dispositivos.md}, Olho mercurial): builds walls and pillars
 * of the block in its second slot, or changes blocks into it, paid by the Klein star in its first one. The slots belong
 * to the player ({@link MercurialState}).
 */
public class MercurialEyeItem extends ChargedDevice {
	public static final int MAX_CHARGE = 4;
	/** One block in this many smokes. */
	private static final int SMOKE_CHANCE = 8;
	private static final float SOUND_PITCH = 0.8F;

	public MercurialEyeItem(Item.Properties properties) {
		super(properties, MAX_CHARGE);
	}

	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		player.sendSystemMessage(Component.translatable(PowerState.of(player.getUUID()).next(Mode.BUILD)));
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new MercurialMenu(containerId, inventory,
				MercurialState.of(level.getServer()).eye(player.getUUID())), Component.translatable("container.good-old-times.mercurial_eye")));
	}

	/** The sound comes at every use, whatever is built. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.CONSUME;
		}
		DeviceSupport.play(level, player, Ee2Sounds.WALL, SOUND_PITCH);
		MercurialState.Eye eye = MercurialState.of(level.getServer()).eye(player.getUUID());
		ItemStack target = eye.getItem(MercurialState.TARGET);
		if (!(eye.getItem(MercurialState.STAR).getItem() instanceof KleinStarItem) || Ee2Emc.of(target) == 0
				|| !(target.getItem() instanceof BlockItem item) || !BlockValue.isTheBlock(item.getBlock())) {
			return InteractionResult.CONSUME;
		}
		BlockPos clicked = context.getClickedPos();
		BlockState state = level.getBlockState(clicked);
		if (holdsContent(state) || holdsContent(item.getBlock().defaultBlockState())) {
			return InteractionResult.CONSUME;
		}
		new Use(level, player, context.getItemInHand(), context.getClickedFace(), eye, item.getBlock(), Ee2Emc.of(target))
				.run(AreaBinding.cell(clicked), state.is(Blocks.SNOW));
		return InteractionResult.SUCCESS_SERVER;
	}

	/** The block entity of a nova holds nothing that could be lost; the original let the eye build and change it. */
	private static boolean holdsContent(BlockState state) {
		return state.hasBlockEntity() && !(state.getBlock() instanceof NovaBlock);
	}

	/** One use that found a star and a block. */
	private static final class Use {
		private final ServerLevel level;
		private final ServerPlayer player;
		private final ItemStack stack;
		private final Direction side;
		private final MercurialState.Eye eye;
		private final ItemStack star;
		private final Block target;
		private final int value;
		private final int mode;
		private boolean sounded;

		private Use(ServerLevel level, ServerPlayer player, ItemStack stack, Direction side, MercurialState.Eye eye, Block target, int value) {
			this.level = level;
			this.player = player;
			this.stack = stack;
			this.side = side;
			this.eye = eye;
			this.star = eye.getItem(MercurialState.STAR);
			this.target = target;
			this.value = value;
			this.mode = PowerState.of(player.getUUID()).get(Mode.BUILD);
		}

		private void run(Cell clicked, boolean snow) {
			Face face = Face.values()[side.get3DDataValue()];
			Cell origin = MercurialRule.origin(clicked, face, snow, mode);
			int charge = ChargeRule.level(stack);
			if (mode == MercurialRule.PILLAR) {
				Shape.pillar(origin, face, charge).walk((cell, first) -> pillar(AreaBinding.pos(cell), AreaBinding.pos(first)));
			} else {
				Shape.wall(origin, face, Look.of(player.getXRot(), player.getYRot()), charge).walk((cell, first) -> {
					wall(AreaBinding.pos(cell));
					return true;
				});
			}
			eye.setChanged();
		}

		private void wall(BlockPos pos) {
			BlockState there = level.getBlockState(pos);
			if (mode == MercurialRule.TRANSMUTE) {
				if (!open(there)) {
					transmute(pos, there);
				}
			} else if (open(there)) {
				place(pos, there);
			}
		}

		/** @return whether the column goes on. Without EMC it does. */
		private boolean pillar(BlockPos pos, BlockPos first) {
			BlockState there = level.getBlockState(pos);
			if (!open(there)) {
				return MercurialRule.goesThrough(pos.distManhattan(first));
			}
			place(pos, there);
			return true;
		}

		private void place(BlockPos pos, BlockState there) {
			if (!mayBuild(pos)) {
				return;
			}
			if (there.is(Blocks.SHORT_GRASS) || there.is(Blocks.FERN)) {
				dropGrass(pos);
			}
			OptionalLong left = MercurialRule.place(KleinStarItem.points(star), value);
			if (left.isPresent()) {
				KleinStarItem.setPoints(star, left.getAsLong());
				set(pos);
			}
		}

		private void transmute(BlockPos pos, BlockState there) {
			OptionalLong left = MercurialRule.transmute(KleinStarItem.points(star), ((KleinStarItem) star.getItem()).capacity(),
					BlockValue.asSource(there), value);
			if (left.isPresent() && mayBuild(pos)) {
				KleinStarItem.setPoints(star, left.getAsLong());
				if (!sounded) {
					DeviceSupport.play(level, player, Ee2Sounds.WALL, SOUND_PITCH);
					sounded = true;
				}
				set(pos);
			}
		}

		private boolean mayBuild(BlockPos pos) {
			return !level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos) && AreaBinding.mayChange(level, player, pos, side, stack);
		}

		/** What the grass gives to a tool of Fortune I, one block above, also when the block is not paid afterwards. */
		private void dropGrass(BlockPos pos) {
			ItemStack tool = new ItemStack(Items.STICK);
			tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 1);
			for (ItemStack drop : Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, pos, null, player, tool)) {
				Block.popResource(level, pos.above(), drop);
			}
		}

		/** Sets the block wherever it is, joined to the ones beside it; one that cannot stay there falls as an item. */
		private void set(BlockPos pos) {
			BlockState state = target.defaultBlockState();
			boolean stays = state.canSurvive(level, pos);
			BlockState joined = stays ? Block.updateFromNeighbourShapes(state, level, pos) : state;
			level.setBlock(pos, joined.isAir() ? state : joined, Block.UPDATE_ALL);
			if (!stays) {
				level.destroyBlock(pos, true);
			}
			if (level.getRandom().nextInt(SMOKE_CHANCE) == 0) {
				level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX(), pos.getY() + 1, pos.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			}
		}

		/** What the eye builds over: air, water, lava, grass, ferns and layers of snow. */
		private static boolean open(BlockState state) {
			return state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.BUBBLE_COLUMN) || state.is(Blocks.LAVA) || state.is(Blocks.SHORT_GRASS)
					|| state.is(Blocks.FERN) || state.is(Blocks.SNOW);
		}
	}
}

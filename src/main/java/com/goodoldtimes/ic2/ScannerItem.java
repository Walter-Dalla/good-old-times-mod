package com.goodoldtimes.ic2;

import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.ScannerRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ore density scanner and the ore value scanner ({@code docs/modpack/industrialcraft-2-ferramentas.md}
 * § Scanners). A right-click with the whole cost in the charge spends it and writes the
 * {@link ScannerRule} result of the column under the player, down to the level's lowest block.
 */
public class ScannerItem extends Item implements ElectricItem {
	/** The ore tags of {@link ScannerRule.Ore}, in its order. */
	private static final List<TagKey<Block>> ORE_TAGS = Arrays.stream(ScannerRule.Ore.values())
			.map(ore -> TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", ore.tagPath()))).toList();

	private final ScannerRule.Scanner scanner;
	private final ElectricSpec spec;

	public ScannerItem(Item.Properties properties, ScannerRule.Scanner scanner) {
		super(properties);
		this.scanner = scanner;
		this.spec = new ElectricSpec(ScannerRule.CAPACITY, ScannerRule.LIMIT, scanner.tier(), false);
	}

	@Override
	public ElectricSpec spec() {
		return spec;
	}

	public ScannerRule.Scanner scanner() {
		return scanner;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level.isClientSide()) {
			return Ic2Electric.canUse(stack, scanner.cost()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!Ic2Electric.use(stack, scanner.cost(), player)) {
			return InteractionResult.PASS;
		}
		Ic2Sounds.play(level, player, Ic2Sounds.OD_SCANNER);
		int result = scan(level, player.blockPosition(), scanner);
		String key = scanner == ScannerRule.Scanner.VALUE ? "scan_value" : "scan_density";
		player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + "." + key, result));
		return InteractionResult.SUCCESS;
	}

	/** The result of {@code scanner} for a player standing in the block {@code at}. */
	public static int scan(Level level, BlockPos at, ScannerRule.Scanner scanner) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		return ScannerRule.scan(scanner, at.getX(), at.getY(), at.getZ(), level.getMinY(),
				(x, y, z) -> oreValue(level.getBlockState(pos.set(x, y, z))));
	}

	/**
	 * The miner's layer scan: the scanner pays its {@link ScannerRule.Scanner#cost()} from its charge,
	 * all or nothing, and the answer is its {@link ScannerRule.Scanner#range()}; 0 when the charge
	 * cannot pay or the stack is no scanner.
	 */
	public static int startLayerScan(ItemStack scanner) {
		if (!(scanner.getItem() instanceof ScannerItem item)) {
			return 0;
		}
		return Ic2Electric.use(scanner, item.scanner.cost(), null) ? item.scanner.range() : 0;
	}

	/** The value of the first ore tag the block is in; 0 for none. */
	public static int oreValue(BlockState state) {
		ScannerRule.Ore[] ores = ScannerRule.Ore.values();
		for (int i = 0; i < ores.length; i++) {
			if (state.is(ORE_TAGS.get(i))) {
				return ores[i].value();
			}
		}
		return 0;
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

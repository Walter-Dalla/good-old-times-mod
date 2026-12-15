package com.goodoldtimes.logisticspipes;

import java.util.LinkedHashMap;
import java.util.Map;

import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.logisticspipes.logic.SupplierRule;

import net.minecraft.world.item.ItemStack;

/**
 * Requests for each builder beside the pipe what its blueprint still needs and it does not hold,
 * never a part of it. It goes on while a gate has the pipe switched off, as the original did. Spec:
 * {@code docs/modpack/logistics-pipes-telas.md}.
 */
public class BuilderSupplierLogic extends LogisticsSupplying.Requester {
	public BuilderSupplierLogic(PipeHost host) {
		super(host);
	}

	@Override
	void round() {
		for (Inventories.Neighbour neighbour : Inventories.around(host.level(), host.pos())) {
			if (!(host.level().getBlockEntity(host.pos().relative(neighbour.face())) instanceof BuilderBlockEntity builder)) {
				continue;
			}
			Map<ItemKey, Integer> wanted = new LinkedHashMap<>();
			for (ItemStack stack : builder.neededItems()) {
				ItemKey item = ItemKey.of(stack);
				if (item != null) {
					wanted.merge(item, stack.getCount(), Integer::sum);
				}
			}
			wanted.forEach((item, count) ->
					request(item, SupplierRule.needed(count, Inventories.count(neighbour.storage(), item), onTheWay(item)), false));
		}
	}
}

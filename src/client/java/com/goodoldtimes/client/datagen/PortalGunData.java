package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.ComponentContents;
import net.minecraft.resources.Identifier;

/** Data of Portal Gun: the gun's model. */
final class PortalGunData {
	private PortalGunData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}

	/**
	 * The gun is flat, {@code item/portal_gun_<channel>_<colour>}: picked by its channel, then by the
	 * colour it fired last.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			List<SelectItemModel.SwitchCase<PortalChannel>> channels = new ArrayList<>();
			ItemModel.Unbaked fallback = null;
			for (PortalChannel channel : PortalChannel.values()) {
				List<SelectItemModel.SwitchCase<PortalColour>> colours = new ArrayList<>();
				ItemModel.Unbaked blue = null;
				for (PortalColour colour : PortalColour.values()) {
					Identifier model = generators.createFlatItemModel(PortalGun.PORTAL_GUN,
							"_" + channel.serialName() + "_" + colour.serialName(), ModelTemplates.FLAT_ITEM);
					ItemModel.Unbaked plain = ItemModelUtils.plainModel(model);
					colours.add(ItemModelUtils.when(colour, plain));
					if (colour == PortalColour.BLUE) {
						blue = plain;
					}
				}
				ItemModel.Unbaked byColour = ItemModelUtils.select(new ComponentContents<>(PortalGun.LAST), blue, colours);
				channels.add(ItemModelUtils.when(channel, byColour));
				if (channel == PortalChannel.DEF) {
					fallback = byColour;
				}
			}
			generators.itemModelOutput.accept(PortalGun.PORTAL_GUN,
					ItemModelUtils.select(new ComponentContents<>(PortalGun.CHANNEL), fallback, channels));
		}

		@Override
		public String getName() {
			return "Portal Gun models";
		}
	}
}

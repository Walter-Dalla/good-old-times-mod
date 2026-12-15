package com.goodoldtimes.gametest;

import com.goodoldtimes.musicbox.MusicBox;
import com.goodoldtimes.musicbox.MusicBoxBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of MusicBox ({@code docs/modpack/musicbox.md}). */
public class MusicBoxGameTests {
	/** The song and the powered flag come back after a save and a load into a fresh entity. */
	@GameTest
	public void musicBoxKeepsItsSongAndPoweredFlag(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 2, 1);
		helper.setBlock(pos, MusicBox.BLOCK);
		MusicBoxBlockEntity saved = helper.getBlockEntity(pos, MusicBoxBlockEntity.class);
		check(helper, saved.song().isEmpty() && !saved.powered(), "new box: song '" + saved.song() + "', powered " + saved.powered());
		saved.setSong("minecraft:cat");
		CompoundTag tag = saved.saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, tag.contains("Song") && tag.contains("Powered"), "saved keys " + tag);

		MusicBoxBlockEntity loaded = new MusicBoxBlockEntity(saved.getBlockPos(), saved.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, loaded.song().equals("minecraft:cat"), "song " + loaded.song());
		check(helper, loaded.powered() == saved.powered(), "powered " + loaded.powered());
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}

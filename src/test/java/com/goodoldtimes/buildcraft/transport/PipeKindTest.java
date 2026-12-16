package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

/** The 17 pipe kinds of BuildCraft, and the one outside its list, against the table of the behaviour doc. */
class PipeKindTest {
	@Test
	void theIdsAreTheTableInOrder() {
		assertEquals(List.of(
				"wooden_transport_pipe",
				"cobblestone_transport_pipe",
				"stone_transport_pipe",
				"iron_transport_pipe",
				"golden_transport_pipe",
				"diamond_transport_pipe",
				"obsidian_transport_pipe",
				"stripes_transport_pipe",
				"wooden_waterproof_pipe",
				"cobblestone_waterproof_pipe",
				"stone_waterproof_pipe",
				"iron_waterproof_pipe",
				"golden_waterproof_pipe",
				"wooden_conductive_pipe",
				"stone_conductive_pipe",
				"golden_conductive_pipe",
				"cobblestone_structure_pipe"),
				PipeKind.buildcraft().stream().map(PipeKind::id).toList());
	}

	@Test
	void buildcraftListsTheSeventeenPipes() {
		List<PipeKind> pipes = PipeKind.buildcraft();
		assertEquals(17, pipes.size());
		assertEquals(List.of(PipeKind.values()).subList(0, 17), pipes);
		assertThrows(UnsupportedOperationException.class, () -> pipes.remove(0));
	}

	@Test
	void logisticsKindIsAnItemPipeOutsideTheBuildcraftList() {
		PipeKind logistics = PipeKind.LOGISTICS_PIPE;
		assertEquals("logistics_pipe", logistics.id());
		assertEquals(PipeTransport.ITEMS, logistics.transport());
		assertEquals(PipeMaterial.LOGISTICS, logistics.material());
		assertNull(logistics.newBuffer());
		assertEquals(PipeKind.values().length - 1, logistics.ordinal());
		assertFalse(PipeKind.buildcraft().contains(logistics));
	}

	@ParameterizedTest
	@CsvSource({
		"WOODEN_TRANSPORT_PIPE, ITEMS, WOOD",
		"COBBLESTONE_TRANSPORT_PIPE, ITEMS, COBBLESTONE",
		"STONE_TRANSPORT_PIPE, ITEMS, STONE",
		"IRON_TRANSPORT_PIPE, ITEMS, IRON",
		"GOLDEN_TRANSPORT_PIPE, ITEMS, GOLD",
		"DIAMOND_TRANSPORT_PIPE, ITEMS, DIAMOND",
		"OBSIDIAN_TRANSPORT_PIPE, ITEMS, OBSIDIAN",
		"STRIPES_TRANSPORT_PIPE, ITEMS, STRIPES",
		"WOODEN_WATERPROOF_PIPE, FLUIDS, WOOD",
		"COBBLESTONE_WATERPROOF_PIPE, FLUIDS, COBBLESTONE",
		"STONE_WATERPROOF_PIPE, FLUIDS, STONE",
		"IRON_WATERPROOF_PIPE, FLUIDS, IRON",
		"GOLDEN_WATERPROOF_PIPE, FLUIDS, GOLD",
		"WOODEN_CONDUCTIVE_PIPE, POWER, WOOD",
		"STONE_CONDUCTIVE_PIPE, POWER, STONE",
		"GOLDEN_CONDUCTIVE_PIPE, POWER, GOLD",
		"COBBLESTONE_STRUCTURE_PIPE, STRUCTURE, COBBLESTONE"})
	void transportAndMaterial(PipeKind kind, PipeTransport transport, PipeMaterial material) {
		assertEquals(transport, kind.transport());
		assertEquals(material, kind.material());
	}

	@ParameterizedTest
	@CsvSource({
		"WOODEN_TRANSPORT_PIPE, 1, 64, 1, 64, 64, 1",
		"OBSIDIAN_TRANSPORT_PIPE, 1, 64, 1, 256, 1, 1",
		"STRIPES_TRANSPORT_PIPE, 1, 1, 1, 1, 1, 1",
		"WOODEN_WATERPROOF_PIPE, 1, 1, 1, 1, 1, 1",
		"WOODEN_CONDUCTIVE_PIPE, 1, 1000, 1, 1000, 1, 100"})
	void theStoreNumbers(PipeKind kind, int min, int max, int activation, int capacity, int loss, int period) {
		MjBuffer buffer = kind.newBuffer();
		assertEquals(min, buffer.minReceived());
		assertEquals(max, buffer.maxReceived());
		assertEquals(activation, buffer.minActivation());
		assertEquals(capacity, buffer.capacity());
		assertEquals(loss, buffer.loss());
		assertEquals(period, buffer.lossPeriod());
		assertEquals(max, buffer.powerRequest());
		assertEquals(0, buffer.stored());
	}

	@ParameterizedTest
	@EnumSource(value = PipeKind.class, mode = EnumSource.Mode.EXCLUDE, names = {
		"WOODEN_TRANSPORT_PIPE", "OBSIDIAN_TRANSPORT_PIPE", "STRIPES_TRANSPORT_PIPE",
		"WOODEN_WATERPROOF_PIPE", "WOODEN_CONDUCTIVE_PIPE"})
	void theOtherKindsHaveNoStore(PipeKind kind) {
		assertNull(kind.newBuffer());
	}

	@Test
	void newBufferGivesAFreshStoreEachCall() {
		MjBuffer first = PipeKind.WOODEN_TRANSPORT_PIPE.newBuffer();
		MjBuffer second = PipeKind.WOODEN_TRANSPORT_PIPE.newBuffer();
		assertNotNull(first);
		assertNotSame(first, second);
		first.setStored(10);
		assertEquals(0, second.stored());
	}

	@ParameterizedTest
	@CsvSource({
		"WOODEN_WATERPROOF_PIPE, 20, 6",
		"COBBLESTONE_WATERPROOF_PIPE, 20, 6",
		"STONE_WATERPROOF_PIPE, 20, 6",
		"IRON_WATERPROOF_PIPE, 20, 6",
		"GOLDEN_WATERPROOF_PIPE, 80, 2",
		"GOLDEN_TRANSPORT_PIPE, 0, 0",
		"GOLDEN_CONDUCTIVE_PIPE, 0, 0"})
	void liquidFlowAndDelay(PipeKind kind, int flow, int delay) {
		assertEquals(flow, kind.flow());
		assertEquals(delay, kind.delay());
	}

	@ParameterizedTest
	@CsvSource({
		"WOODEN_CONDUCTIVE_PIPE, 0.01",
		"STONE_CONDUCTIVE_PIPE, 0.01",
		"GOLDEN_CONDUCTIVE_PIPE, 0.001",
		"GOLDEN_WATERPROOF_PIPE, 0",
		"STONE_TRANSPORT_PIPE, 0"})
	void powerLoss(PipeKind kind, double loss) {
		assertEquals(loss, kind.powerLoss());
	}
}

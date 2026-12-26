package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.machine.MachineBuffer.Waiting;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The queue of a machine and its clock; the oracle case {@code redpower-machine} compares both with the original. */
class MachineBufferTest {
	/** A stack is a name and a number of items. */
	private record Stack(String item, int count) {
	}

	private final MachineBuffer<Stack> buffer = newBuffer();
	private final List<String> sent = new ArrayList<>();

	private static MachineBuffer<Stack> newBuffer() {
		return new MachineBuffer<>(stack -> stack.count == 0);
	}

	private static Stack of(String item, int count) {
		return new Stack(item, count);
	}

	/** Takes everything. */
	private Stack take(Stack stack, int colour) {
		sent.add(stack.item + stack.count + ":" + colour);
		return of(stack.item, 0);
	}

	private static Stack refuse(Stack stack, int colour) {
		return stack;
	}

	private static MachineBuffer.Sender<Stack> takingOnly(int count) {
		return (stack, colour) -> of(stack.item, stack.count - count);
	}

	@Test
	void unpluggedTheWholeQueueLeavesInOrder() {
		buffer.add(of("a", 1), 0);
		buffer.add(of("b", 2), 7);
		buffer.drain(this::take);
		assertEquals(List.of("a1:0", "b2:7"), sent);
		assertTrue(buffer.isEmpty());
		assertFalse(buffer.plugged());
	}

	@Test
	void theLastDropOfABlockLeavesFirstAndBeforeWhatWaits() {
		buffer.add(of("old", 1), 0);
		buffer.addDrops(List.of(of("first", 1), of("last", 1)));
		buffer.drain(this::take);
		assertEquals(List.of("last1:0", "first1:0", "old1:0"), sent);
	}

	@Test
	void aRefusalPlugsAndThenOneStackLeavesPerCycle() {
		buffer.add(of("a", 1), 0);
		buffer.add(of("b", 1), 0);
		buffer.add(of("c", 1), 0);
		buffer.drain(MachineBufferTest::refuse);
		assertTrue(buffer.plugged());
		assertEquals(3, buffer.size());

		assertEquals(10, buffer.cycle(MachineBufferTest::refuse));
		assertEquals(10, buffer.cycle(this::take));
		assertEquals(List.of("a1:0"), sent);
		assertEquals(10, buffer.cycle(this::take));
		assertTrue(buffer.plugged());
		assertEquals(5, buffer.cycle(this::take));
		assertFalse(buffer.plugged());
		assertEquals(List.of("a1:0", "b1:0", "c1:0"), sent);
		assertEquals(MachineBuffer.REST, buffer.cycle(this::take));
	}

	@Test
	void whatARefusalLeavesKeepsItsPlaceAndColour() {
		buffer.add(of("a", 10), 3);
		buffer.add(of("b", 1), 0);
		buffer.drain(takingOnly(4));
		assertEquals(List.of(new Waiting<>(of("a", 6), 3), new Waiting<>(of("b", 1), 0)), buffer.waiting());
	}

	@Test
	void aReturnedStackLeavesFirstAndPlugs() {
		buffer.add(of("a", 1), 0);
		buffer.addReturned(of("back", 1), 9);
		assertTrue(buffer.plugged());
		assertEquals(10, buffer.cycle(this::take));
		assertEquals(List.of("back1:9"), sent);
	}

	@Test
	void aStackStillWaitsWhileItIsSent() {
		buffer.add(of("a", 1), 0);
		buffer.drain((stack, colour) -> {
			assertEquals(1, buffer.size());
			return take(stack, colour);
		});
		assertEquals(0, buffer.size());
	}

	@Test
	void aRestoredBufferGoesOnWhereItStopped() {
		buffer.add(of("a", 1), 2);
		buffer.add(of("b", 1), 0);
		buffer.drain(MachineBufferTest::refuse);
		MachineBuffer<Stack> restored = newBuffer();
		restored.restore(buffer.waiting(), buffer.plugged());
		assertEquals(10, restored.cycle(this::take));
		assertEquals(5, restored.cycle(this::take));
		assertEquals(List.of("a1:2", "b1:0"), sent);
	}
}

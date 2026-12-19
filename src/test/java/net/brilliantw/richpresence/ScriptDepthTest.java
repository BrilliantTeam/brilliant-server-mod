package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScriptDepthTest {
	private static Scripts.Block block(String op) {
		Scripts.Block block = new Scripts.Block();
		block.op = op;
		ScriptBlocks.get(op).slots().forEach(slot -> block.args.add(new Scripts.Arg(slot.value())));
		return block;
	}

	@Test
	void keepsDeeplyNestedReporters() {
		Scripts.Block say = block("local");
		Scripts.Block slot = say;
		for (int i = 0; i < 40; i++) {
			Scripts.Block join = block("op_join");
			slot.args.getFirst().block = join;
			slot = join;
		}
		slot.args.getFirst().block = block("s_sender");
		Scripts.Data data = new Scripts.Data();
		Scripts.Group group = new Scripts.Group("深層");
		group.stacks.add(new Scripts.Stack(0, 0, new ArrayList<>(List.of(block("ev_start"), say))));
		data.groups = new ArrayList<>(List.of(group));
		Scripts.Data clean = Scripts.sanitize(data);
		assertEquals(Scripts.count(group.stacks.getFirst().blocks), Scripts.count(clean.groups.getFirst().stacks.getFirst().blocks));
		assertEquals(41, Scripts.depth(group.stacks.getFirst().blocks));
	}

	@Test
	void editorLimitMatchesLoadLimit() {
		Scripts.Block top = block("forever");
		Scripts.Block inner = top;
		for (int i = 0; i < Scripts.MAX_DEPTH; i++) {
			Scripts.Block next = block("forever");
			inner.body.add(next);
			inner = next;
		}
		Scripts.Group group = new Scripts.Group("上限");
		group.stacks.add(new Scripts.Stack(0, 0, new ArrayList<>(List.of(top))));
		Scripts.Data data = new Scripts.Data();
		data.groups = new ArrayList<>(List.of(group));
		assertEquals(false, Scripts.tooDeep(group));
		assertEquals(Scripts.MAX_DEPTH + 1, Scripts.count(Scripts.sanitize(data).groups.getFirst().stacks.getFirst().blocks));
		inner.body.add(block("forever"));
		assertEquals(true, Scripts.tooDeep(group));
		assertEquals(Scripts.MAX_DEPTH + 1, Scripts.count(Scripts.sanitize(data).groups.getFirst().stacks.getFirst().blocks));
	}
}

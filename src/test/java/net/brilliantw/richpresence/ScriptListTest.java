package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScriptListTest {
	private static final List<String> FRUIT = List.of("蘋果", "香蕉", "蘋果", "蘋果博士");

	@Test
	void countsWholeAndPartialMatches() {
		assertEquals(2, ScriptExtras.filter(FRUIT, "蘋果", "完全符合").size());
		assertEquals(3, ScriptExtras.filter(FRUIT, "蘋果", "部分符合").size());
		assertEquals(0, ScriptExtras.filter(FRUIT, " ", "部分符合").size());
		assertEquals(1, ScriptExtras.filter(List.of("Apple Pie"), "apple", "部分符合").size());
		assertEquals(4, ScriptExtras.indexOf(FRUIT, "博士", "部分符合"));
		assertEquals(0, ScriptExtras.indexOf(FRUIT, "博士", "完全符合"));
	}

	@Test
	void combinesAndSummarises() {
		assertEquals(List.of("蘋果", "香蕉", "蘋果博士"), ScriptExtras.distinct(FRUIT));
		assertEquals(List.of("蘋果", "蘋果"), ScriptExtras.combine(FRUIT, List.of("蘋果"), "都有的"));
		assertEquals(List.of("香蕉", "蘋果博士"), ScriptExtras.combine(FRUIT, List.of("蘋果"), "只在前者的"));
		assertEquals("蘋果", ScriptExtras.most(FRUIT));
		assertEquals("", ScriptExtras.most(List.of()));
		List<String> tally = ScriptExtras.tally(FRUIT);
		assertEquals(List.of("蘋果=2", "香蕉=1", "蘋果博士=1"), tally);
		assertEquals("2", ScriptExtras.mapGet(tally, "蘋果"));
		assertEquals(List.of("蘋果", "香蕉"), ScriptExtras.keys(List.of("蘋果=2", "沒有鍵", "香蕉=a=b")));
	}

	@Test
	void oldBlocksDefaultToWholeMatch() {
		Scripts.Block old = new Scripts.Block();
		old.op = "list_index";
		old.args.add(new Scripts.Arg("蘋果"));
		old.args.add(new Scripts.Arg("水果"));
		Scripts.Group group = new Scripts.Group("舊");
		group.stacks.add(new Scripts.Stack(0, 0, new ArrayList<>(List.of(old))));
		Scripts.Data data = new Scripts.Data();
		data.groups = new ArrayList<>(List.of(group));
		Scripts.Block clean = Scripts.sanitize(data).groups.getFirst().stacks.getFirst().blocks.getFirst();
		assertEquals("水果", clean.text(1));
		assertEquals("完全符合", clean.text(2));
	}

	@Test
	void everyVariableBlockHasDocs() {
		ScriptBlocks.of(ScriptBlocks.Category.VARIABLE).forEach(def -> assertNotNull(ScriptDocs.of(def.id()), def.id()));
	}
}

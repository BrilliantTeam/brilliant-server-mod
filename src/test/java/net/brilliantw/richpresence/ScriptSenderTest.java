package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ScriptSenderTest {
	@Test
	void skipsTrailingIconSegment() {
		String plain = "｜聊天｜書碼服ꇡ｜服主本人ꄶ｜你們的服主阿飯*｜ꄆ  ：\n｜ test";
		assertEquals("你們的服主阿飯*", ScriptEngine.nameOf(plain));
		assertEquals("test", ScriptEngine.bodyOf(plain));
	}

	@Test
	void keepsNameWhenItIsLast() {
		assertEquals("SKYOD1003", ScriptEngine.nameOf("｜區域｜炒飯服ꇡ｜玉饍餅乾ꄶ｜SKYOD1003：\n｜ 蘋果"));
		assertEquals("飯娘", ScriptEngine.nameOf("｜系統｜飯娘：你知道嗎？"));
		assertEquals("", ScriptEngine.nameOf("沒有冒號的訊息"));
	}
}

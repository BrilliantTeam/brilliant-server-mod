package net.brilliantw.richpresence;

import com.mojang.blaze3d.platform.InputConstants;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.win32.StdCallLibrary;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.Util;
//? if >=26.3 {
/*import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_TextEditingCandidatesEvent;
*///?} else if >=26.1 {
import java.nio.IntBuffer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import org.lwjgl.glfw.GLFW;
//?}

public final class ImeCandidates {
	private static final int MAX_ROWS = 10;
	private static final int MAX_COLUMNS = 5;
	private static final int ROW_H = 12;
	private static final int PADDING = 2;
	private static final int KEY_W = 10;
	private static final int BUTTON_W = 14;
	private static final int BOX_MARGIN = 5;
	private static final int GAP = 3;
	private static final int STALE_MS = 1000;
	private static final int MOVE_MS = 500;
	private static final int LIST_HEADER = 24;
	private static final Menu EMPTY = new Menu(List.of(), -1, 1);

	record Menu(List<String> texts, int selected, int rows) {
		int column() {
			return Math.max(0, selected) / rows;
		}

		int columns() {
			return (texts.size() + rows - 1) / rows;
		}
	}

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
		boolean contains(double x, double y) {
			return x >= x1 && x < x2 && y >= y1 && y < y2;
		}
	}

	private interface Imm32 extends StdCallLibrary {
		Pointer ImmGetContext(WinDef.HWND window);

		boolean ImmReleaseContext(WinDef.HWND window, Pointer context);

		int ImmGetCandidateListW(Pointer context, int index, Pointer list, int size);
	}

	private static final class Native32 {
		static final Imm32 IMM = Native.load("imm32", Imm32.class);
	}

	private static volatile Menu menu = EMPTY;
	private static volatile boolean expanded;
	private static volatile boolean opened;
	private static boolean rightDown;
	private static boolean leftDown;
	private static int target = -1;
	private static long targetAt;
	private static long drawnAt;
	private static Hit area;
	private static List<Hit> hits = List.of();

	private ImeCandidates() {}

	public static void register() {
		if (Util.getPlatform() != Util.OS.WINDOWS) {
			return;
		}
		//? if >=26.3 {
		/*SDLHints.SDL_SetHintWithPriority(SDLHints.SDL_HINT_IME_IMPLEMENTED_UI, "composition,candidates", SDLHints.SDL_HINT_OVERRIDE);
		*///?} else if >=26.1 {
		GLFW.glfwInitHint(GLFW.GLFW_MANAGE_PREEDIT_CANDIDATE, GLFW.GLFW_TRUE);
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> GLFW.glfwSetPreeditCandidateCallback(client.getWindow().handle(),
				(window, count, selected, pageStart, size) -> {
					List<String> texts = new ArrayList<>();
					for (int i = 0; i < count; i++) {
						texts.add(candidate(window, i));
					}
					update(texts, selected, size);
				}));
		//?}
	}

	//? if >=26.3 {
	/*public static void handle(SDL_Event event) {
		if (event.type() != SDLEvents.SDL_EVENT_TEXT_EDITING_CANDIDATES) {
			return;
		}
		SDL_TextEditingCandidatesEvent candidates = event.edit_candidates();
		int count = candidates.num_candidates();
		if (count <= 0) {
			clear();
			return;
		}
		if (Util.getPlatform() == Util.OS.WINDOWS && readWindowsList()) {
			return;
		}
		PointerBuffer pointers = candidates.candidates();
		List<String> texts = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			texts.add(withoutKey(pointers.getStringUTF8(i)));
		}
		int size = Math.max(count, menu.rows());
		int selected = candidates.selected_candidate();
		update(texts, selected < 0 ? -1 : selected % size, size);
	}

	private static boolean readWindowsList() {
		WinDef.HWND window = User32.INSTANCE.GetForegroundWindow();
		Pointer context = window == null ? null : Native32.IMM.ImmGetContext(window);
		if (context == null) {
			return false;
		}
		try {
			int size = Native32.IMM.ImmGetCandidateListW(context, 0, null, 0);
			if (size <= LIST_HEADER) {
				return false;
			}
			Memory list = new Memory(size);
			if (Native32.IMM.ImmGetCandidateListW(context, 0, list, size) == 0) {
				return false;
			}
			List<String> texts = texts(list);
			if (texts.isEmpty()) {
				return false;
			}
			update(texts, list.getInt(12), list.getInt(20));
			return true;
		} finally {
			Native32.IMM.ImmReleaseContext(window, context);
		}
	}
	*///?} else if >=26.1 {
	private static String candidate(long window, int index) {
		IntBuffer codepoints = GLFW.glfwGetPreeditCandidate(window, index);
		StringBuilder text = new StringBuilder();
		while (codepoints != null && codepoints.hasRemaining()) {
			text.appendCodePoint(codepoints.get());
		}
		return text.toString();
	}
	//?}

	static List<String> texts(Memory list) {
		List<String> texts = new ArrayList<>();
		int count = list.getInt(8);
		for (int i = 0; i < count && LIST_HEADER + (i + 1) * 4L <= list.size(); i++) {
			int offset = list.getInt(LIST_HEADER + i * 4L);
			if (offset < LIST_HEADER || offset >= list.size()) {
				break;
			}
			texts.add(list.getWideString(offset));
		}
		return texts;
	}

	static String withoutKey(String label) {
		return label.substring(label.indexOf(' ') + 1);
	}

	private static void update(List<String> texts, int selected, int size) {
		if (texts.isEmpty()) {
			clear();
			return;
		}
		Menu current = menu;
		boolean open = !current.texts().isEmpty();
		int rows = open ? current.rows() : size <= 0 ? MAX_ROWS : Math.min(size, MAX_ROWS);
		if (!open) {
			opened = true;
		}
		menu = new Menu(List.copyOf(texts), Math.min(selected, texts.size() - 1), rows);
	}

	public static void clear() {
		menu = EMPTY;
		expanded = false;
	}

	static int top(int boxTop, int boxBottom, int height, int screenHeight) {
		if (boxBottom + GAP + height <= screenHeight) {
			return boxBottom + GAP;
		}
		return Math.max(1, boxTop - GAP - height);
	}

	static int firstColumn(int selected, int visible) {
		return selected / visible * visible;
	}

	private static void followArrows(Menu current) {
		if (Util.getPlatform() != Util.OS.WINDOWS) {
			return;
		}
		int rightState = User32.INSTANCE.GetAsyncKeyState(WinUserKeys.RIGHT);
		int leftState = User32.INSTANCE.GetAsyncKeyState(WinUserKeys.LEFT);
		boolean right = (rightState & 1) != 0 || rightState < 0 && !rightDown;
		boolean left = (leftState & 1) != 0 || leftState < 0 && !leftDown;
		rightDown = rightState < 0;
		leftDown = leftState < 0;
		if (opened) {
			opened = false;
			target = -1;
			return;
		}
		if (!Minecraft.getInstance().isWindowActive() || current.columns() < 2) {
			return;
		}
		if (right) {
			if (expanded) {
				turn(1, true);
			} else {
				expanded = true;
			}
		} else if (left && expanded) {
			if (moving().column() == 0) {
				expanded = false;
			} else {
				turn(-1, false);
			}
		}
	}

	private static Menu moving() {
		Menu current = menu;
		if (target >= current.texts().size() || current.selected() == target || Util.getMillis() - targetAt > MOVE_MS) {
			target = -1;
		}
		return target < 0 ? current : new Menu(current.texts(), target, current.rows());
	}

	public static void draw(Gfx gfx, Font font, int preeditLeft, int preeditTop, int preeditBottom, int screenWidth, int screenHeight) {
		Menu current = menu;
		if (current.texts().isEmpty()) {
			hits = List.of();
			return;
		}
		followArrows(current);
		int count = current.texts().size();
		int columns = current.columns();
		int textWidth = 0;
		for (String text : current.texts()) {
			textWidth = Math.max(textWidth, font.width(text));
		}
		String position = current.column() + 1 + "/" + columns;
		int footerWidth = columns > 1 ? BUTTON_W * 3 + font.width(position) + 8 : 0;
		int columnWidth = Math.min(screenWidth - 2 - PADDING * 2, 4 + KEY_W + textWidth + 6);
		int visible = expanded ? Math.clamp((screenWidth - 2 - PADDING * 2) / columnWidth, 1, Math.min(columns, MAX_COLUMNS)) : 1;
		if (visible == 1) {
			columnWidth = Math.max(columnWidth, footerWidth);
		}
		int width = Math.max(columnWidth * visible, footerWidth) + PADDING * 2;
		int listHeight = Math.min(count, current.rows()) * ROW_H;
		int height = PADDING * 2 + listHeight + (columns > 1 ? ROW_H + 1 : 0);
		int x = Math.clamp(preeditLeft - BOX_MARGIN, 1, Math.max(1, screenWidth - width - 1));
		int y = top(preeditTop - BOX_MARGIN, preeditBottom + BOX_MARGIN, height, screenHeight);
		Minecraft client = Minecraft.getInstance();
		double mouseX = client.mouseHandler.getScaledXPos(client.getWindow());
		double mouseY = client.mouseHandler.getScaledYPos(client.getWindow());
		List<Hit> found = new ArrayList<>();
		Theme.panel(gfx, x, y, x + width, y + height);
		int first = firstColumn(current.column(), visible);
		for (int i = first * current.rows(); i < Math.min(count, (first + visible) * current.rows()); i++) {
			int column = i / current.rows();
			int left = x + PADDING + (column - first) * columnWidth;
			int rowTop = y + PADDING + i % current.rows() * ROW_H;
			int index = i;
			Hit hit = new Hit(left, rowTop, left + columnWidth, rowTop + ROW_H, () -> choose(index));
			found.add(hit);
			boolean selected = i == current.selected();
			if (selected || hit.contains(mouseX, mouseY)) {
				gfx.round(left, rowTop, left + columnWidth, rowTop + ROW_H, selected ? Theme.ACCENT_DIM : Theme.CARD_HOVER);
			}
			if (column == current.column()) {
				gfx.label(font, String.valueOf((i % current.rows() + 1) % 10), left + 4, rowTop, ROW_H, selected ? Theme.TEXT : Theme.TEXT_SECONDARY);
			}
			gfx.label(font, Gfx.fit(font, current.texts().get(i), columnWidth - KEY_W - 8), left + 4 + KEY_W, rowTop, ROW_H, Theme.TEXT);
		}
		if (columns > 1) {
			int footerTop = y + PADDING + listHeight + 1;
			int right = x + width - PADDING;
			gfx.fill(x, footerTop - 1, x + width, footerTop, Theme.CHIP);
			button(gfx, font, found, "▴", x + PADDING, footerTop, mouseX, mouseY, () -> turn(-1, false));
			button(gfx, font, found, "▾", x + PADDING + BUTTON_W, footerTop, mouseX, mouseY, () -> turn(1, false));
			button(gfx, font, found, expanded ? "◂" : "▸", right - BUTTON_W, footerTop, mouseX, mouseY, () -> expanded = !expanded);
			int middle = x + PADDING + BUTTON_W * 2;
			gfx.centered(font, position, middle, footerTop, right - BUTTON_W - middle, ROW_H, Theme.TEXT_SECONDARY);
		}
		area = new Hit(x, y, x + width, y + height, () -> {});
		hits = found;
		drawnAt = Util.getMillis();
	}

	private static void button(Gfx gfx, Font font, List<Hit> found, String label, int x, int y, double mouseX, double mouseY, Runnable action) {
		Hit hit = new Hit(x, y, x + BUTTON_W, y + ROW_H, action);
		found.add(hit);
		if (hit.contains(mouseX, mouseY)) {
			gfx.round(x, y, x + BUTTON_W, y + ROW_H, Theme.CHIP_HOVER);
		}
		gfx.centered(font, label, x, y, BUTTON_W, ROW_H, Theme.TEXT);
	}

	private static boolean hovered() {
		if (menu.texts().isEmpty() || hits.isEmpty() || Util.getMillis() - drawnAt > STALE_MS) {
			return false;
		}
		Minecraft client = Minecraft.getInstance();
		return area.contains(client.mouseHandler.getScaledXPos(client.getWindow()), client.mouseHandler.getScaledYPos(client.getWindow()));
	}

	public static boolean mouse(int button, boolean down) {
		if (!down || !hovered()) {
			return false;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT) {
			Minecraft client = Minecraft.getInstance();
			double x = client.mouseHandler.getScaledXPos(client.getWindow());
			double y = client.mouseHandler.getScaledYPos(client.getWindow());
			for (Hit hit : hits) {
				if (hit.contains(x, y)) {
					Theme.click();
					hit.action().run();
					break;
				}
			}
		}
		return true;
	}

	public static boolean scroll(double amount) {
		if (!hovered()) {
			return false;
		}
		if (amount != 0) {
			turn(amount > 0 ? -1 : 1, false);
		}
		return true;
	}

	private static void turn(int direction, boolean wrap) {
		Menu current = moving();
		int index = turned(current, direction, wrap);
		if (index != current.selected()) {
			send(keysTo(current, index, false));
			target = index;
			targetAt = Util.getMillis();
		}
	}

	static int turned(Menu current, int direction, boolean wrap) {
		int column = current.column() + direction;
		if (wrap) {
			column = Math.floorMod(column, current.columns());
		} else if (column < 0 || column >= current.columns()) {
			return current.selected();
		}
		return Math.min(column * current.rows() + Math.max(0, current.selected()) % current.rows(), current.texts().size() - 1);
	}

	private static void choose(int index) {
		Menu current = moving();
		if (index < current.texts().size()) {
			send(keysTo(current, index, true));
		}
	}

	static List<Integer> keysTo(Menu current, int index, boolean commit) {
		List<Integer> keys = new ArrayList<>();
		if (!commit || index / current.rows() != current.column()) {
			int steps = index - Math.max(0, current.selected());
			for (int i = 0; i < Math.abs(steps); i++) {
				keys.add(steps > 0 ? WinUserKeys.DOWN : WinUserKeys.UP);
			}
		}
		if (commit) {
			keys.add('0' + (index % current.rows() + 1) % 10);
		}
		return keys;
	}

	private static final class WinUserKeys {
		static final int LEFT = 0x25;
		static final int UP = 0x26;
		static final int RIGHT = 0x27;
		static final int DOWN = 0x28;
	}

	private static void send(List<Integer> keys) {
		if (keys.isEmpty() || Util.getPlatform() != Util.OS.WINDOWS) {
			return;
		}
		WinUser.INPUT[] inputs = (WinUser.INPUT[]) new WinUser.INPUT().toArray(keys.size() * 2);
		for (int i = 0; i < inputs.length; i++) {
			int key = keys.get(i / 2);
			int flags = (key <= WinUserKeys.DOWN ? WinUser.KEYBDINPUT.KEYEVENTF_EXTENDEDKEY : 0) | (i % 2 == 1 ? WinUser.KEYBDINPUT.KEYEVENTF_KEYUP : 0);
			inputs[i].type = new WinDef.DWORD(WinUser.INPUT.INPUT_KEYBOARD);
			inputs[i].input.setType("ki");
			inputs[i].input.ki.wVk = new WinDef.WORD(key);
			inputs[i].input.ki.wScan = new WinDef.WORD(User32.INSTANCE.MapVirtualKeyEx(key, 0, null));
			inputs[i].input.ki.dwFlags = new WinDef.DWORD(flags);
		}
		User32.INSTANCE.SendInput(new WinDef.DWORD(inputs.length), inputs, inputs[0].size());
	}

	public static void main(String[] args) {
		Memory list = new Memory(64);
		list.clear();
		list.setInt(8, 2);
		list.setInt(24, 32);
		list.setInt(28, 40);
		list.setWideString(32, "是");
		list.setWideString(40, "事件");
		check(texts(list).equals(List.of("是", "事件")), "candidate list memory");
		list.setInt(28, 900);
		check(texts(list).equals(List.of("是")), "offset outside the list");
		List<String> eleven = List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k");
		Menu last = new Menu(eleven, 10, 9);
		check(last.column() == 1 && last.columns() == 2, "last partial column");
		check(keysTo(last, 9, true).equals(List.of((int) '1')), "same column uses the number key");
		check(keysTo(new Menu(eleven, 7, 9), 10, true).equals(List.of(0x28, 0x28, 0x28, (int) '2')), "other column moves first");
		check(keysTo(last, 0, false).size() == 10 && keysTo(last, 0, false).getFirst() == 0x26, "previous page moves up");
		check(turned(new Menu(eleven, 1, 9), 1, true) == 10, "next column keeps the row");
		check(turned(new Menu(eleven, 7, 9), 1, true) == 10, "short column stops at its last row");
		check(turned(last, 1, true) == 1, "last column wraps to the first");
		check(turned(last, 1, false) == 10, "no wrap for the wheel");
		check(firstColumn(6, 5) == 5 && firstColumn(4, 5) == 0, "visible columns");
		check(withoutKey("3 是 的").equals("是 的"), "sdl label");
		check(top(100, 120, 112, 240) == 123, "opens below");
		check(top(200, 220, 112, 240) == 85, "opens above near the bottom");
		System.out.println("ImeCandidates OK");
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}

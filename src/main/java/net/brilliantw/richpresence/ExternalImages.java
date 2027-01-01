package net.brilliantw.richpresence;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;

public final class ExternalImages {
	private enum Kind {
		EMOJI("pixel_emoji", "https://cdn\\.discordapp\\.com/emojis/\\d{16,20}\\.(?:gif|png)", 32, 32, 32, 32, 0xF340, 192),
		STICKER("pixel_image", "https://media\\.discordapp\\.net/stickers/\\d{16,20}\\.(?:gif|png)", 72, 72, 120, 120, 0xF300, 64),
		MEDIA("pixel_image", "https://media\\.discordapp\\.net/attachments/\\d{16,20}/\\d{16,20}/[\\w.%-]+\\?[\\w=&]+", 144, 72, 240, 120, 0xF400, 32);

		final FontDescription font;
		final Pattern url;
		final int width;
		final int height;
		final int cellWidth;
		final int cellHeight;
		final int first;
		final int count;

		Kind(String font, String url, int width, int height, int cellWidth, int cellHeight, int first, int count) {
			this.font = new FontDescription.Resource(Identifier.fromNamespaceAndPath("brilliant", font));
			this.url = Pattern.compile(url);
			this.width = width;
			this.height = height;
			this.cellWidth = cellWidth;
			this.cellHeight = cellHeight;
			this.first = first;
			this.count = count;
		}

		String download(String url) {
			return this == MEDIA ? url : url + (this == EMOJI ? "?size=64" : url.endsWith(".gif") ? "?size=160" : "");
		}
	}

	record Run(String text, int color) {}

	private static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("brilliant-server-mod", "external"));
	private static final char GLYPHS = '\uEE00';
	private static final char NO_MOVE = '\uF1A0';
	private static final int MAX_MOVE = 160;
	private static final int GLYPH_ADVANCE = 4;

	private ExternalImages() {}

	static void eachCodepoint(java.util.function.IntConsumer consumer) {
		for (Kind kind : Kind.values()) {
			for (int i = 0; i < kind.count; i++) {
				consumer.accept(kind.first + i);
			}
		}
	}

	public static Component apply(Component message) {
		if (message == null || !hasImage(message, Style.EMPTY)) {
			return message;
		}
		MutableComponent out = Component.empty();
		List<Component> parts = new ArrayList<>();
		flatten(message, Style.EMPTY, parts);
		appendAll(out, parts);
		return out;
	}

	private static Kind kind(Style style) {
		String url = style.getInsertion();
		if (url != null) {
			for (Kind kind : Kind.values()) {
				if (kind.font.equals(style.getFont()) && kind.url.matcher(url).matches()) {
					return kind;
				}
			}
		}
		return null;
	}

	private static boolean hasImage(Component component, Style parent) {
		Style style = component.getStyle().applyTo(parent);
		return kind(style) != null || component.getSiblings().stream().anyMatch(child -> hasImage(child, style));
	}

	private static void flatten(Component component, Style parent, List<Component> parts) {
		Style style = component.getStyle().applyTo(parent);
		if (!(component.getContents() instanceof PlainTextContents text) || !text.text().isEmpty()) {
			parts.add(MutableComponent.create(component.getContents()).setStyle(style));
		}
		component.getSiblings().forEach(child -> flatten(child, style, parts));
	}

	private static void appendAll(MutableComponent out, List<Component> parts) {
		for (int i = 0; i < parts.size();) {
			Style style = parts.get(i).getStyle();
			Kind kind = kind(style);
			if (kind == null) {
				out.append(parts.get(i));
				i++;
				continue;
			}
			List<Run> runs = new ArrayList<>();
			int end = i;
			for (; end < parts.size(); end++) {
				Style next = parts.get(end).getStyle();
				if (!kind.font.equals(next.getFont()) || next.getInsertion() != null && !style.getInsertion().equals(next.getInsertion())) {
					break;
				}
				collect(parts.get(end), runs);
			}
			List<int[]> images = decode(runs, kind.width, kind.height);
			if (images.isEmpty()) {
				parts.subList(i, end).forEach(out::append);
			}
			for (int[] image : images) {
				int codepoint = StickerAnimator.assign(kind.first, kind.count, kind.download(style.getInsertion()), resize(image, kind.width, kind.height, kind.cellWidth, kind.cellHeight));
				out.append(Component.literal(Character.toString(codepoint)).setStyle(style.withFont(FONT).withColor(0xFFFFFF).withShadowColor(0)));
			}
			i = end;
		}
	}

	private static void collect(Component component, List<Run> runs) {
		//? if >=26.4 {
		/*component.visitUnbounded((Style style, String text) -> {
		*///?} else {
		component.visit((Style style, String text) -> {
		//?}
			runs.add(new Run(text, style.getColor() == null ? 0xFFFFFF : style.getColor().getValue()));
			return Optional.empty();
		}, Style.EMPTY);
	}

	static List<int[]> decode(List<Run> runs, int width, int height) {
		List<int[]> images = new ArrayList<>();
		int[] image = null;
		int cursor = 0;
		for (Run run : runs) {
			for (int i = 0; i < run.text().length(); i++) {
				char c = run.text().charAt(i);
				int move = c - NO_MOVE;
				if (Math.abs(move) <= MAX_MOVE) {
					if (move > 0 && i + 1 < run.text().length() && run.text().charAt(i + 1) == NO_MOVE - move) {
						image = new int[width * height];
						images.add(image);
						cursor = 0;
						i++;
					} else {
						cursor += move;
					}
					continue;
				}
				int glyph = c - GLYPHS;
				if (image == null || glyph < 0 || glyph >= height / 4 * 15 || cursor < 0 || cursor >= width) {
					return List.of();
				}
				for (int bit = 0; bit < 4; bit++) {
					if ((glyph % 15 + 1 >> bit & 1) != 0) {
						image[(glyph / 15 * 4 + bit) * width + cursor] = 0xFF000000 | run.color();
					}
				}
				cursor += GLYPH_ADVANCE;
			}
		}
		return images;
	}

	static int[] resize(int[] image, int width, int height, int cellWidth, int cellHeight) {
		int used = 0;
		for (int i = 0; i < image.length; i++) {
			if (image[i] != 0) {
				used = Math.max(used, i % width + 1);
			}
		}
		int left = width == height ? (width - used) / 2 : 0;
		int[] out = new int[cellWidth * cellHeight];
		for (int y = 0; y < cellHeight; y++) {
			for (int x = 0; x < cellWidth; x++) {
				int column = x * width / cellWidth - left;
				if (column >= 0 && column < width) {
					out[y * cellWidth + x] = image[y * height / cellHeight * width + column];
				}
			}
		}
		return out;
	}
}

package net.brilliantw.richpresence;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

public final class ExternalImages {
	private enum Kind {
		EMOJI("pixel_emoji", "https://cdn\\.discordapp\\.com/emojis/\\d{16,20}\\.(?:gif|png)", 32, 32, 0xF340, 192),
		STICKER("pixel_image", "https://media\\.discordapp\\.net/stickers/\\d{16,20}\\.(?:gif|png)", 72, 120, 0xF300, 64);

		final FontDescription font;
		final Pattern url;
		final int size;
		final int resolution;
		final int first;
		final int count;

		Kind(String font, String url, int size, int resolution, int first, int count) {
			this.font = new FontDescription.Resource(Identifier.fromNamespaceAndPath("brilliant", font));
			this.url = Pattern.compile(url);
			this.size = size;
			this.resolution = resolution;
			this.first = first;
			this.count = count;
		}

		String download(String url) {
			return url + (this == EMOJI ? "?size=64" : url.endsWith(".gif") ? "?size=160" : "?size=320&passthrough=false");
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
		appendAll(out, List.of(message), Style.EMPTY);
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

	private static void appendAll(MutableComponent out, List<Component> children, Style parent) {
		for (int i = 0; i < children.size();) {
			Component child = children.get(i);
			Style style = child.getStyle().applyTo(parent);
			Kind kind = kind(style);
			if (kind == null) {
				MutableComponent copy = MutableComponent.create(child.getContents()).setStyle(child.getStyle());
				appendAll(copy, child.getSiblings(), style);
				out.append(copy);
				i++;
				continue;
			}
			List<Run> runs = new ArrayList<>();
			int end = i;
			for (; end < children.size(); end++) {
				Style next = children.get(end).getStyle().applyTo(parent);
				if (kind(next) != kind || !style.getInsertion().equals(next.getInsertion())) {
					break;
				}
				collect(children.get(end), parent, runs);
			}
			List<int[]> images = decode(runs, kind.size);
			if (images.isEmpty()) {
				children.subList(i, end).forEach(out::append);
			}
			for (int[] image : images) {
				int codepoint = StickerAnimator.assign(kind.first, kind.count, kind.download(style.getInsertion()), resize(image, kind.size, kind.resolution));
				out.append(Component.literal(Character.toString(codepoint)).setStyle(style.withFont(FONT).withColor(0xFFFFFF).withShadowColor(0)));
			}
			i = end;
		}
	}

	private static void collect(Component component, Style parent, List<Run> runs) {
		//? if >=26.4 {
		/*component.visitUnbounded((Style style, String text) -> {
		*///?} else {
		component.visit((Style style, String text) -> {
		//?}
			runs.add(new Run(text, style.getColor() == null ? 0xFFFFFF : style.getColor().getValue()));
			return Optional.empty();
		}, parent);
	}

	static List<int[]> decode(List<Run> runs, int size) {
		List<int[]> images = new ArrayList<>();
		int[] image = null;
		int cursor = 0;
		for (Run run : runs) {
			for (int i = 0; i < run.text().length(); i++) {
				char c = run.text().charAt(i);
				int move = c - NO_MOVE;
				if (Math.abs(move) <= MAX_MOVE) {
					if (move > 0 && i + 1 < run.text().length() && run.text().charAt(i + 1) == NO_MOVE - move) {
						image = new int[size * size];
						images.add(image);
						cursor = 0;
						i++;
					} else {
						cursor += move;
					}
					continue;
				}
				int glyph = c - GLYPHS;
				if (image == null || glyph < 0 || glyph >= size / 4 * 15 || cursor < 0 || cursor >= size) {
					return List.of();
				}
				for (int bit = 0; bit < 4; bit++) {
					if ((glyph % 15 + 1 >> bit & 1) != 0) {
						image[(glyph / 15 * 4 + bit) * size + cursor] = 0xFF000000 | run.color();
					}
				}
				cursor += GLYPH_ADVANCE;
			}
		}
		return images;
	}

	static int[] resize(int[] image, int size, int resolution) {
		int width = 0;
		for (int i = 0; i < image.length; i++) {
			if (image[i] != 0) {
				width = Math.max(width, i % size + 1);
			}
		}
		int left = (size - width) / 2;
		int[] out = new int[resolution * resolution];
		for (int y = 0; y < resolution; y++) {
			for (int x = 0; x < resolution; x++) {
				int column = x * size / resolution - left;
				if (column >= 0 && column < size) {
					out[y * resolution + x] = image[y * size / resolution * size + column];
				}
			}
		}
		return out;
	}
}

package net.brilliantw.richpresence;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
//? if >=26.3 {
/*import com.mojang.renderpearl.api.textures.GpuTexture;
*///?} else {
import com.mojang.blaze3d.textures.GpuTexture;
//?}
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import net.brilliantw.richpresence.mixin.BakedSheetGlyphAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.w3c.dom.Node;

public final class StickerAnimator {
	private static final long ACTIVE_MS = 5_000;
	private static final long FORGET_MS = 60_000;
	private static final long RETRY_MS = 300_000;
	private static final float MAX_RATIO = 1.7f;
	private static final HttpClient HTTP = RPConfig.HTTP_REDIRECT;

	private record Info(String url, int x0, int y0, int x1, int y1, int[] preview) {}

	private record Frames(NativeImage[] images, int[] ends) {
		int at(long now) {
			long t = now % ends[ends.length - 1];
			for (int i = 0; i < ends.length; i++) {
				if (t < ends[i]) {
					return i;
				}
			}
			return 0;
		}

		void close() {
			for (NativeImage image : images) {
				image.close();
			}
		}
	}

	private static final class Slot {
		final int codepoint;
		final Info info;
		final GpuTexture texture;
		final int x;
		final int y;
		final int width;
		final int height;
		NativeImage preview;
		volatile Frames frames;
		volatile boolean loading;
		long failedAt;
		int shown = -1;

		Slot(int codepoint, Info info, GpuTexture texture, int x, int y, int width, int height) {
			this.codepoint = codepoint;
			this.info = info;
			this.texture = texture;
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
		}

		void close() {
			if (frames != null) {
				frames.close();
				frames = null;
			}
			if (preview != null) {
				preview.close();
				preview = null;
			}
		}
	}

	private static final Map<Integer, Info> INFO = load();
	private static final BitSet ANIMATED = new BitSet(0x10000);
	private static final Map<Object, Integer> UNBAKED = Collections.synchronizedMap(new WeakHashMap<>());
	private static final Map<Integer, Slot> SLOTS = new HashMap<>();
	private static final Map<Integer, Long> SEEN = new java.util.concurrent.ConcurrentHashMap<>();

	static {
		INFO.keySet().forEach(ANIMATED::set);
		ExternalImages.eachCodepoint(ANIMATED::set);
	}

	private StickerAnimator() {}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
	}

	private static Map<Integer, Info> load() {
		Map<Integer, Info> info = new java.util.concurrent.ConcurrentHashMap<>();
		read(info, "/stickers.txt", parts -> parts.length >= 6 && parts[4].equals("gif") ? new String[] { parts[0], "https://media.discordapp.net/stickers/" + parts[3] + ".gif?size=320", parts[3], parts[5] } : null);		return info;
	}

	private static void read(Map<Integer, Info> info, String resource, java.util.function.Function<String[], String[]> row) {
		var stream = StickerAnimator.class.getResourceAsStream(resource);
		if (stream == null) {
			return;
		}
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
			reader.lines().map(line -> row.apply(line.split("\t"))).filter(java.util.Objects::nonNull).forEach(parts -> {
				String[] box = parts[3].split(",");
				int codepoint = Integer.parseInt(parts[0], 16);
				if (box.length == 4 && parts[2].matches("\\d{1,20}") && codepoint <= 0xFFFF) {
					info.put(codepoint, new Info(parts[1], Integer.parseInt(box[0]), Integer.parseInt(box[1]), Integer.parseInt(box[2]), Integer.parseInt(box[3]), null));
				}
			});
		} catch (Exception ignored) {
		}
	}

	public static boolean isAnimated(char c) {
		return ANIMATED.get(c);
	}

	public static void seen(char c) {
		SEEN.put((int) c, System.currentTimeMillis());
	}

	static int assign(int first, int count, String url, int[] preview) {
		int chosen = first;
		long oldest = Long.MAX_VALUE;
		for (int codepoint = first; codepoint < first + count; codepoint++) {
			Info info = INFO.get(codepoint);
			if (info != null && info.url().equals(url)) {
				seen((char) codepoint);
				return codepoint;
			}
			long at = info == null ? -1 : SEEN.getOrDefault(codepoint, 0L);
			if (at < oldest) {
				chosen = codepoint;
				oldest = at;
			}
		}
		Info info = new Info(url, 0, 0, 0, 0, preview);
		INFO.put(chosen, info);
		seen((char) chosen);
		Slot old = SLOTS.get(chosen);
		if (old != null) {
			SLOTS.put(chosen, new Slot(chosen, info, old.texture, old.x, old.y, old.width, old.height));
			old.close();
		}
		return chosen;
	}

	public static void unbaked(int codepoint, Object glyph) {
		if (glyph != null && INFO.containsKey(codepoint)) {
			UNBAKED.put(glyph, codepoint);
		}
	}

	public static void baked(Object glyph, Object baked) {
		Integer codepoint = UNBAKED.get(glyph);
		if (codepoint == null || !(baked instanceof BakedSheetGlyph)) {
			return;
		}
		BakedSheetGlyphAccessor sheet = (BakedSheetGlyphAccessor) baked;
		GpuTexture texture = sheet.brilliant$textureView().texture();
		int size = texture.getWidth(0);
		int x = Math.round(sheet.brilliant$u0() * size);
		int y = Math.round(sheet.brilliant$v0() * size);
		int width = Math.round((sheet.brilliant$u1() - sheet.brilliant$u0()) * size);
		int height = Math.round((sheet.brilliant$v1() - sheet.brilliant$v0()) * size);
		Slot old = SLOTS.put(codepoint, new Slot(codepoint, INFO.get(codepoint), texture, x, y, width, height));
		if (old != null) {
			old.close();
		}
	}

	private static void tick() {
		if (SLOTS.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		for (Iterator<Map.Entry<Integer, Slot>> it = SLOTS.entrySet().iterator(); it.hasNext();) {
			Map.Entry<Integer, Slot> entry = it.next();
			Slot slot = entry.getValue();
			if (slot.texture.isClosed()) {
				it.remove();
				slot.close();
				continue;
			}
			int[] preview = slot.info.preview();
			if (preview != null && slot.preview == null && preview.length == slot.width * slot.height) {
				slot.preview = new NativeImage(slot.width, slot.height, false);
				for (int i = 0; i < preview.length; i++) {
					slot.preview.setPixel(i % slot.width, i / slot.width, preview[i]);
				}
				upload(slot, slot.preview);
			}
			long idle = now - SEEN.getOrDefault(entry.getKey(), 0L);
			if (idle > FORGET_MS) {
				if (slot.frames != null) {
					slot.frames.close();
					slot.frames = null;
					slot.shown = -1;
				}
				continue;
			}
			if (idle > ACTIVE_MS) {
				continue;
			}
			Frames frames = slot.frames;
			if (frames == null) {
				if (!slot.loading && now - slot.failedAt > RETRY_MS) {
					fetch(slot);
				}
				continue;
			}
			int index = frames.at(now);
			if (index != slot.shown) {
				slot.shown = index;
				upload(slot, frames.images[index]);
			}
		}
	}

	private static void upload(Slot slot, NativeImage image) {
		//? if >=26.4 {
		/*image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), slot.texture, 0, 0, slot.x, slot.y);
		*///?} else if >=26.2 {
		RenderSystem.getDevice().createCommandEncoder().writeToTexture(slot.texture, image, 0, 0, slot.x, slot.y);
		//?} else {
		/*RenderSystem.getDevice().createCommandEncoder().writeToTexture(slot.texture, image, 0, 0, slot.x, slot.y, slot.width, slot.height, 0, 0);
		*///?}
	}

	private static void fetch(Slot slot) {
		slot.loading = true;
		HttpRequest request = HttpRequest.newBuilder(URI.create(slot.info.url()))
				.timeout(Duration.ofSeconds(20)).header("User-Agent", RPConfig.USER_AGENT).GET().build();
		HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).thenApply(response -> {
			if (response.statusCode() != 200 || response.body().length > 8 << 20) {
				throw new IllegalStateException("HTTP " + response.statusCode());
			}
			return frames(response.body(), slot);
		}).whenComplete((frames, error) -> {
			if (error != null || frames == null) {
				slot.failedAt = System.currentTimeMillis();
				slot.loading = false;
				return;
			}
			Minecraft.getInstance().execute(() -> {
				if (SLOTS.get(slot.codepoint) == slot) {
					slot.frames = frames;
				} else {
					frames.close();
				}
				slot.loading = false;
			});
		});
	}

	private static Frames frames(byte[] gif, Slot slot) {
		List<Integer> delays = new ArrayList<>();
		boolean external = slot.info.preview() != null;
		List<BufferedImage> canvases = external ? decodeExternal(gif, slot.width, slot.height, delays) : decode(gif, slot.info, slot.width, slot.height, delays);
		if (canvases == null || canvases.size() < (external ? 1 : 2)) {
			return null;
		}
		NativeImage[] images = new NativeImage[canvases.size()];
		int[] ends = new int[canvases.size()];
		int total = 0;
		for (int i = 0; i < images.length; i++) {
			BufferedImage source = canvases.get(i);
			NativeImage image = new NativeImage(slot.width, slot.height, false);
			for (int py = 0; py < slot.height; py++) {
				for (int px = 0; px < slot.width; px++) {
					image.setPixel(px, py, source.getRGB(px, py));
				}
			}
			images[i] = image;
			total += delays.get(i);
			ends[i] = total;
		}
		return new Frames(images, ends);
	}

	static List<BufferedImage> decode(byte[] gif, int x0, int y0, int x1, int y1, int width, int height, List<Integer> delays) {
		return decode(gif, new Info("", x0, y0, x1, y1, null), width, height, delays);
	}

	static List<BufferedImage> decodeExternal(byte[] data, int width, int height, List<Integer> delays) {
		List<BufferedImage> canvases;
		if (data.length > 10 && data[0] == 'G' && data[1] == 'I' && data[2] == 'F') {
			canvases = decode(data, data[6] & 0xFF | (data[7] & 0xFF) << 8, data[8] & 0xFF | (data[9] & 0xFF) << 8, StickerAnimator::copy, delays);
		} else {
			try {
				canvases = decodeApng(data, delays);
				if (canvases.isEmpty()) {
					BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
					canvases = image == null ? null : List.of(image);
					delays.add(1000);
				}
			} catch (java.io.IOException e) {
				return null;
			}
		}
		if (canvases == null) {
			return null;
		}
		java.awt.Rectangle box = new java.awt.Rectangle(-1, -1);
		for (BufferedImage canvas : canvases) {
			for (int y = 0; y < canvas.getHeight(); y++) {
				for (int x = 0; x < canvas.getWidth(); x++) {
					if (canvas.getRGB(x, y) >>> 24 >= 110) {
						box.add(new java.awt.Rectangle(x, y, 1, 1));
					}
				}
			}
		}
		return box.isEmpty() ? null : canvases.stream().map(canvas -> contain(canvas, box, width, height)).toList();
	}

	private static List<BufferedImage> decodeApng(byte[] png, List<Integer> delays) throws java.io.IOException {
		List<BufferedImage> canvases = new ArrayList<>();
		if (png.length < 33 || png[0] != (byte) 0x89) {
			return canvases;
		}
		ByteBuffer in = ByteBuffer.wrap(png);
		BufferedImage canvas = null;
		ByteArrayOutputStream shared = new ByteArrayOutputStream();
		ByteArrayOutputStream pixels = new ByteArrayOutputStream();
		byte[] header = Arrays.copyOfRange(png, 16, 29);
		ByteBuffer control = null;
		for (int at = 8; at + 12 <= png.length && canvases.size() < 240;) {
			int length = in.getInt(at);
			if (length < 0 || length > png.length - at - 12) {
				break;
			}
			String type = new String(png, at + 4, 4, StandardCharsets.US_ASCII);
			int start = at + 8;
			at = start + length + 4;
			if (type.equals("PLTE") || type.equals("tRNS")) {
				chunk(shared, type, Arrays.copyOfRange(png, start, start + length));
			} else if (type.equals("IDAT") && control != null) {
				pixels.write(png, start, length);
			} else if (type.equals("fdAT") && control != null && length > 4) {
				pixels.write(png, start + 4, length - 4);
			} else if (type.equals("fcTL") && length >= 26 || type.equals("IEND")) {
				if (control != null) {
					if (canvas == null) {
						canvas = new BufferedImage(Math.min(in.getInt(16), 512), Math.min(in.getInt(20), 512), BufferedImage.TYPE_INT_ARGB);
					}
					canvas = drawFrame(canvas, control, header, shared, pixels, canvases, delays);
					pixels.reset();
				}
				control = type.equals("IEND") ? null : ByteBuffer.wrap(png, start, 26).slice();
			}
		}
		return canvases;
	}

	private static BufferedImage drawFrame(BufferedImage canvas, ByteBuffer control, byte[] header, ByteArrayOutputStream shared, ByteArrayOutputStream pixels, List<BufferedImage> canvases, List<Integer> delays) throws java.io.IOException {
		int width = control.getInt(4);
		int height = control.getInt(8);
		int left = control.getInt(12);
		int top = control.getInt(16);
		if (width <= 0 || height <= 0 || left < 0 || top < 0 || left + (long) width > canvas.getWidth() || top + (long) height > canvas.getHeight()) {
			throw new java.io.IOException("APNG frame out of bounds");
		}
		ByteBuffer.wrap(header).putInt(width).putInt(height);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.writeBytes(new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' });
		chunk(out, "IHDR", header);
		shared.writeTo(out);
		chunk(out, "IDAT", pixels.toByteArray());
		chunk(out, "IEND", new byte[0]);
		BufferedImage frame = ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
		int disposal = control.get(24);
		BufferedImage previous = disposal == 2 ? copy(canvas) : null;
		Graphics2D g = canvas.createGraphics();
		if (control.get(25) == 0) {
			g.setComposite(java.awt.AlphaComposite.Src);
		}
		g.drawImage(frame, left, top, null);
		canvases.add(copy(canvas));
		int divisor = Short.toUnsignedInt(control.getShort(22));
		int delay = Short.toUnsignedInt(control.getShort(20)) * 1000 / (divisor == 0 ? 100 : divisor);
		delays.add(delay <= 10 ? 100 : delay);
		if (disposal == 1) {
			g.setComposite(java.awt.AlphaComposite.Clear);
			g.fillRect(left, top, width, height);
		}
		g.dispose();
		return previous == null ? canvas : previous;
	}

	private static void chunk(ByteArrayOutputStream out, String type, byte[] data) {
		byte[] name = type.getBytes(StandardCharsets.US_ASCII);
		CRC32 crc = new CRC32();
		crc.update(name);
		crc.update(data);
		out.writeBytes(ByteBuffer.allocate(4).putInt(data.length).array());
		out.writeBytes(name);
		out.writeBytes(data);
		out.writeBytes(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
	}

	private static BufferedImage contain(BufferedImage canvas, java.awt.Rectangle box, int width, int height) {
		double scale = Math.min((double) width / box.width, (double) height / box.height);
		int w = Math.max(1, (int) Math.round(box.width * scale));
		int h = Math.max(1, (int) Math.round(box.height * scale));
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(canvas.getSubimage(box.x, box.y, box.width, box.height), width == height ? (width - w) / 2 : 0, height - h, w, h, null);
		g.dispose();
		return out;
	}

	private static List<BufferedImage> decode(byte[] gif, Info info, int width, int height, List<Integer> delays) {
		return decode(gif, 320, 320, canvas -> fit(canvas, info, width, height), delays);
	}

	private static List<BufferedImage> decode(byte[] gif, int minWidth, int minHeight, java.util.function.UnaryOperator<BufferedImage> finish, List<Integer> delays) {
		List<BufferedImage> canvases = new ArrayList<>();
		try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(gif))) {
			ImageReader reader = ImageIO.getImageReadersByFormatName("gif").next();
			reader.setInput(input, false);
			int count = reader.getNumImages(true);
			BufferedImage canvas = null;
			for (int i = 0; i < count && i < 240; i++) {
				BufferedImage frame = reader.read(i);
				IIOMetadataNode root = (IIOMetadataNode) reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
				Node descriptor = root.getElementsByTagName("ImageDescriptor").item(0);
				Node control = root.getElementsByTagName("GraphicControlExtension").item(0);
				int left = attribute(descriptor, "imageLeftPosition", 0);
				int top = attribute(descriptor, "imageTopPosition", 0);
				if (canvas == null) {
					canvas = new BufferedImage(Math.max(minWidth, left + frame.getWidth()), Math.max(minHeight, top + frame.getHeight()), BufferedImage.TYPE_INT_ARGB);
				}
				String disposal = control == null ? "none" : control.getAttributes().getNamedItem("disposalMethod").getNodeValue();
				int delay = attribute(control, "delayTime", 10);
				BufferedImage previous = disposal.equals("restoreToPrevious") ? copy(canvas) : null;
				Graphics2D g = canvas.createGraphics();
				g.drawImage(frame, left, top, null);
				g.dispose();
				canvases.add(finish.apply(canvas));
				delays.add(delay <= 1 ? 100 : delay * 10);
				if (disposal.equals("restoreToBackgroundColor")) {
					Graphics2D clear = canvas.createGraphics();
					clear.setComposite(java.awt.AlphaComposite.Clear);
					clear.fillRect(left, top, frame.getWidth(), frame.getHeight());
					clear.dispose();
				} else if (previous != null) {
					canvas = previous;
				}
			}
			reader.dispose();
		} catch (Exception e) {
			return null;
		}
		return canvases;
	}

	private static BufferedImage fit(BufferedImage canvas, Info info, int width, int height) {
		int x0 = Math.clamp(info.x0(), 0, canvas.getWidth() - 1);
		int y0 = Math.clamp(info.y0(), 0, canvas.getHeight() - 1);
		int cw = Math.clamp(info.x1(), x0 + 1, canvas.getWidth()) - x0;
		int ch = Math.clamp(info.y1(), y0 + 1, canvas.getHeight()) - y0;
		int padded = Math.max(ch, Math.round(cw / MAX_RATIO));
		double scale = (double) height / padded;
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(canvas.getSubimage(x0, y0, cw, ch), 0, (int) Math.round((padded - ch) * scale), width, (int) Math.round(ch * scale), null);
		g.dispose();
		return out;
	}

	private static BufferedImage copy(BufferedImage image) {
		BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.drawImage(image, 0, 0, null);
		g.dispose();
		return out;
	}

	private static int attribute(Node node, String name, int fallback) {
		if (node == null || node.getAttributes().getNamedItem(name) == null) {
			return fallback;
		}
		try {
			return Integer.parseInt(node.getAttributes().getNamedItem(name).getNodeValue());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}

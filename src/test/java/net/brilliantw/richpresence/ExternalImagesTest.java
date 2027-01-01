package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;
import javax.imageio.ImageIO;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ExternalImagesTest {
	private static final String RESERVE = "\uF1A8\uF198";

	private static Style style(String url) {
		return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("brilliant", "pixel_emoji"))).withInsertion(url);
	}

	private static MutableComponent image(String url) {
		return Component.empty().setStyle(style(url))
				.append(RESERVE)
				.append(Component.literal("\uEE00").withColor(0xFF0000))
				.append(Component.literal("\uF19D\uEE0F").withColor(0x00FF00))
				.append("\uF1A3");
	}

	@Test
	void replacesEachImageWithOneGlyph() {
		String url = "https://cdn.discordapp.com/emojis/1354725445408522274.gif";
		Component nested = Component.literal("a").append(image(url)).append(image(url)).append("b");
		Component replaced = ExternalImages.apply(nested);
		assertEquals("a\uF340\uF340b", replaced.getString());

		MutableComponent flat = Component.literal("a");
		for (Component part : image(url).getSiblings()) {
			flat.append(part.copy().setStyle(part.getStyle().applyTo(style(url))));
		}
		assertEquals("a\uF340b", ExternalImages.apply(flat.append("b")).getString());
	}

	@Test
	void replacesAttachments() {
		Style style = style("https://media.discordapp.net/attachments/1065528252166312006/1354725445408522274/a-b_1.png?ex=6a&is=6b&hm=0c&width=480&height=240&format=png")
				.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("brilliant", "pixel_image")));
		Component wide = Component.empty().setStyle(style).append("\uF234\uF10C\uF22F\uEE00\uF10D");
		assertEquals("\uF400", ExternalImages.apply(wide).getString());
		Component marked = Component.empty().setStyle(style.withInsertion(null))
				.append(Component.literal("\uF234\uF10C").withStyle(part -> part.withInsertion(style.getInsertion())))
				.append(Component.empty().setStyle(Style.EMPTY.withBold(false)).append(Component.literal("\uF22F\uEE00").withColor(0xFF0000))).append("\uF10D");
		assertEquals("a\uF400b", ExternalImages.apply(Component.literal("a").append(marked).append("b")).getString());
		int[] image = ExternalImages.decode(List.of(new ExternalImages.Run("\uF234\uF10C\uF22F\uEE00", 0xFF0000)), 144, 72).getFirst();
		assertEquals(0xFFFF0000, image[143]);
		int[] cell = ExternalImages.resize(image, 144, 72, 240, 120);
		assertEquals(0xFFFF0000, cell[239]);
		assertEquals(0, cell[0]);
	}

	@Test
	void ignoresOtherAddresses() {
		Component other = image("https://example.com/emojis/1354725445408522274.gif");
		assertSame(other, ExternalImages.apply(other));
	}

	@Test
	void decodesPixelsInOrder() {
		int[] image = ExternalImages.decode(List.of(new ExternalImages.Run(RESERVE + "\uEE00", 0xFF0000), new ExternalImages.Run("\uF19D\uEE0F", 0x00FF00)), 32, 32).getFirst();
		assertEquals(0xFFFF0000, image[0]);
		assertEquals(0xFF00FF00, image[4 * 32 + 1]);
	}

	private static byte[] chunk(String type, byte[] data) {
		byte[] body = (type + new String(data, StandardCharsets.ISO_8859_1)).getBytes(StandardCharsets.ISO_8859_1);
		CRC32 crc = new CRC32();
		crc.update(body);
		return ByteBuffer.allocate(body.length + 8).putInt(data.length).put(body).putInt((int) crc.getValue()).array();
	}

	private static byte[] pixels(int width, int height, int rgba) throws Exception {
		ByteBuffer raw = ByteBuffer.allocate(height * (width * 4 + 1));
		for (int y = 0; y < height; y++) {
			raw.put((byte) 0);
			for (int x = 0; x < width; x++) {
				raw.putInt(rgba);
			}
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (DeflaterOutputStream deflater = new DeflaterOutputStream(out)) {
			deflater.write(raw.array());
		}
		return out.toByteArray();
	}

	private static byte[] control(int sequence, int size, int offset, int delay, int disposal, int blend) {
		return ByteBuffer.allocate(26).putInt(sequence).putInt(size).putInt(size).putInt(offset).putInt(offset)
				.putShort((short) delay).putShort((short) 100).put((byte) disposal).put((byte) blend).array();
	}

	@Test
	void decodesApngFrames() throws Exception {
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		png.writeBytes(new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' });
		png.writeBytes(chunk("IHDR", ByteBuffer.allocate(13).putInt(8).putInt(8).put(new byte[] { 8, 6, 0, 0, 0 }).array()));
		png.writeBytes(chunk("acTL", ByteBuffer.allocate(8).putInt(4).putInt(0).array()));
		png.writeBytes(chunk("fcTL", control(0, 8, 0, 4, 0, 0)));
		png.writeBytes(chunk("IDAT", pixels(8, 8, 0xFF0000FF)));
		int sequence = 1;
		int[][] frames = { { 2, 0x00FF00FF, 1 }, { 1, 0x0000FFFF, 0 }, { 0, 0x00000000, 1 } };
		for (int[] frame : frames) {
			png.writeBytes(chunk("fcTL", control(sequence++, 4, 2, 0, frame[0], frame[2])));
			byte[] data = pixels(4, 4, frame[1]);
			png.writeBytes(chunk("fdAT", ByteBuffer.allocate(data.length + 4).putInt(sequence++).put(data).array()));
		}
		png.writeBytes(chunk("IEND", new byte[0]));
		List<Integer> delays = new ArrayList<>();
		List<BufferedImage> decoded = StickerAnimator.decodeExternal(png.toByteArray(), 8, 8, delays);
		assertEquals(List.of(40, 100, 100, 100), delays);
		assertEquals(List.of(0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0), decoded.stream().map(image -> image.getRGB(4, 4)).toList());
		assertEquals(List.of(0xFFFF0000, 0xFFFF0000, 0xFFFF0000, 0xFFFF0000), decoded.stream().map(image -> image.getRGB(0, 0)).toList());
	}

	@Test
	void cropsAndFitsStaticImages() throws Exception {
		BufferedImage source = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		for (int i = 0; i < 16 * 32; i++) {
			source.setRGB(10 + i % 16, 20 + i / 16, 0xFF0000FF);
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(source, "png", out);
		BufferedImage fitted = StickerAnimator.decodeExternal(out.toByteArray(), 32, 32, new ArrayList<>()).getFirst();
		assertEquals(0xFF0000FF, fitted.getRGB(16, 0));
		assertEquals(0xFF0000FF, fitted.getRGB(16, 31));
		assertEquals(0, fitted.getRGB(4, 16));
	}
}

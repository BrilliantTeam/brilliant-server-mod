package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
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
	void ignoresOtherAddresses() {
		Component other = image("https://example.com/emojis/1354725445408522274.gif");
		assertSame(other, ExternalImages.apply(other));
	}

	@Test
	void decodesPixelsInOrder() {
		int[] image = ExternalImages.decode(List.of(new ExternalImages.Run(RESERVE + "\uEE00", 0xFF0000), new ExternalImages.Run("\uF19D\uEE0F", 0x00FF00)), 32).getFirst();
		assertEquals(0xFFFF0000, image[0]);
		assertEquals(0xFF00FF00, image[4 * 32 + 1]);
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

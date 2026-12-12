package net.brilliantw.richpresence;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.server.packs.resources.ResourceManager;

public final class DynamicTexture implements TextureProvider<ExternalTextureProvider.ExternalTexture, TextureHandle> {
	private static final Map<Identifier, DynamicTexture> LIVE = new HashMap<>();

	private final NativeImage pixels;
	private final TextureResources resources;

	public DynamicTexture(Supplier<String> label, int width, int height, boolean clear) {
		this(label, new NativeImage(width, height, clear));
	}

	public DynamicTexture(Supplier<String> label, NativeImage image) {
		pixels = image;
		resources = TextureResources.from2dImage(label, image);
	}

	public NativeImage getPixels() {
		return pixels;
	}

	public void upload() {
		pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
	}

	public void register(Identifier id) {
		Minecraft.getInstance().getTextureManager().registerProvider(id, this);
		DynamicTexture old = LIVE.put(id, this);
		if (old != null && old != this) {
			old.close();
		}
	}

	public static void release(Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
		DynamicTexture texture = LIVE.remove(id);
		if (texture != null) {
			texture.close();
		}
	}

	public void close() {
		resources.close();
		pixels.close();
	}

	@Override
	public ExternalTextureProvider.ExternalTexture prepareState(ResourceManager manager, Identifier id) {
		return new ExternalTextureProvider.ExternalTexture(resources);
	}

	@Override
	public ExternalTextureProvider.ExternalTexture missingState() {
		return new ExternalTextureProvider.ExternalTexture(resources);
	}

	@Override
	public TextureHandle createTexture(ExternalTextureProvider.ExternalTexture state, Identifier id) {
		return state.handle();
	}

	@Override
	public void dumpContents(Identifier id, Path dir, TextureHandle texture) {
		resources.dumpContents(id, dir);
	}

	@Override
	public void releaseTexture(TextureHandle texture) {
	}
}
*///?} else {
public final class DynamicTexture extends net.minecraft.client.renderer.texture.DynamicTexture {
	public DynamicTexture(Supplier<String> label, int width, int height, boolean clear) {
		super(label, width, height, clear);
	}

	public DynamicTexture(Supplier<String> label, NativeImage image) {
		super(label, image);
	}

	public void register(Identifier id) {
		Minecraft.getInstance().getTextureManager().register(id, this);
	}

	public static void release(Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
	}
}
//?}

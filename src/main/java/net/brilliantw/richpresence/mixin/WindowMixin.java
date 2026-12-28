package net.brilliantw.richpresence.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import net.brilliantw.richpresence.ImeCandidates;
import org.lwjgl.sdl.SDL_Event;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(Window.class)
public class WindowMixin {
	//? if >=26.3 {
	/*@Inject(method = "handleEvent", at = @At("HEAD"))
	private void brilliant$candidates(SDL_Event event, CallbackInfo ci) {
		ImeCandidates.handle(event);
	}
	*///?}
}

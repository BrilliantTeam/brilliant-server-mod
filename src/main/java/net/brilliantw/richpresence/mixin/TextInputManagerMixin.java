package net.brilliantw.richpresence.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
import com.mojang.blaze3d.platform.TextInputManager;
import net.brilliantw.richpresence.ImeCandidates;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextInputManager.class)
//?} else {
/*@Mixin(com.mojang.blaze3d.platform.Window.class)
*///?}
public class TextInputManagerMixin {
	//? if >=26.1 {
	@Inject(method = "stopTextInput()V", at = @At("TAIL"))
	private void brilliant$clearCandidates(CallbackInfo ci) {
		ImeCandidates.clear();
	}
	//?}
}

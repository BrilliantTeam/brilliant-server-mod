package net.brilliantw.richpresence.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
import net.brilliantw.richpresence.Gfx;
import net.brilliantw.richpresence.ImeCandidates;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IMEPreeditOverlay.class)
//?} else {
/*@Mixin(com.mojang.blaze3d.platform.Window.class)
*///?}
public class IMEPreeditOverlayMixin {
	//? if >=26.1 {
	@Shadow
	@Final
	private Font font;
	@Shadow
	private int inputLeft;
	@Shadow
	private int inputTop;
	@Shadow
	@Final
	private int inputHeight;
	@Shadow
	@Final
	private int preEditTextWidth;

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	//?}
	//? if >=26.4 {
	/*private void brilliant$candidates(GuiGraphicsExtractor graphics, CallbackInfo ci) {
	*///?} else if >=26.1 {
	private void brilliant$candidates(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
	//?}
	//? if >=26.1 {
		int left = Math.min(inputLeft, graphics.guiWidth() - preEditTextWidth);
		int bottom = inputTop + inputHeight + 4 + 9;
		if (bottom > graphics.guiHeight()) {
			bottom = inputTop - 4 - 9;
		}
		ImeCandidates.draw(new Gfx(graphics), font, left, bottom - 9, bottom, graphics.guiWidth(), graphics.guiHeight());
	}
	//?}
}

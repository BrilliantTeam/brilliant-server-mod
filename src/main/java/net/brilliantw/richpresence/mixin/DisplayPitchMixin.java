package net.brilliantw.richpresence.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class DisplayPitchMixin {
	@Shadow
	private float xRot;

	@Shadow
	public abstract Level level();

	@Inject(method = "setXRot", at = @At("HEAD"), cancellable = true)
	private void brilliant$unclampDisplayPitch(float xRot, CallbackInfo ci) {
		if ((Object) this instanceof Display && Float.isFinite(xRot) && this.level().isClientSide()) {
			this.xRot = xRot % 360.0F;
			ci.cancel();
		}
	}
}

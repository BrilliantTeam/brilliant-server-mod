package net.brilliantw.richpresence.mixin;

import net.brilliantw.richpresence.CommandAliases;
//? if >=26.4 {
/*import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
*///?} else {
import net.minecraft.client.multiplayer.ClientPacketListener;
//?}
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.4 {
/*@Mixin(ClientCommonPacketListenerImpl.class)
*///?} else {
@Mixin(ClientPacketListener.class)
//?}
public abstract class CommandsPacketMixin {
	@Inject(method = "handleCommands", at = @At("TAIL"))
	private void brilliant$installAliases(ClientboundCommandsPacket packet, CallbackInfo ci) {
		CommandAliases.install();
	}
}

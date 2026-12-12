package net.brilliantw.richpresence.mixin;

import net.brilliantw.richpresence.ChatReply;
import net.brilliantw.richpresence.CommandAliases;
import net.brilliantw.richpresence.DiscordImageLinks;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.brilliantw.richpresence.ScriptEngine;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Inject(method = "sendUnattendedCommand", at = @At("HEAD"), cancellable = true)
	private void brilliant$openImageViewer(String command, Screen screen, CallbackInfo ci) {
		if (DiscordImageLinks.intercept(command) || ChatReply.intercept(command, screen)) {
			ci.cancel();
		}
	}

	@Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
	private void brilliant$expandAlias(String command, CallbackInfo ci) {
		if (CommandAliases.send((ClientPacketListener) (Object) this, command)) {
			ci.cancel();
		}
	}

	@Inject(method = "handleSoundEvent", at = @At("TAIL"))
	private void brilliant$heardSound(ClientboundSoundPacket packet, CallbackInfo ci) {
		ScriptEngine.onSound(packet.getSound().value().location().toString(), packet.getX(), packet.getY(), packet.getZ());
	}

	@Inject(method = "handleSoundEntityEvent", at = @At("TAIL"))
	private void brilliant$heardEntitySound(ClientboundSoundEntityPacket packet, CallbackInfo ci) {
		var level = net.minecraft.client.Minecraft.getInstance().level;
		var entity = level == null ? null : level.getEntity(packet.getId());
		if (entity != null) {
			ScriptEngine.onSound(packet.getSound().value().location().toString(), entity.getX(), entity.getY(), entity.getZ());
		}
	}

	@Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
	private void brilliant$pickedUp(net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
		var client = net.minecraft.client.Minecraft.getInstance();
		//? if >=26.4 {
		/*if (client.isSameThread() && client.level != null && client.player != null && packet.playerId() == client.player.getId()
				&& client.level.getEntity(packet.itemId()) instanceof net.minecraft.world.entity.item.ItemEntity item) {
			ScriptEngine.onPickup(item.getItem(), packet.amount());
		}
		*///?} else {
		if (client.isSameThread() && client.level != null && client.player != null && packet.getPlayerId() == client.player.getId()
				&& client.level.getEntity(packet.getItemId()) instanceof net.minecraft.world.entity.item.ItemEntity item) {
			ScriptEngine.onPickup(item.getItem(), packet.getAmount());
		}
		//?}
	}

	@Inject(method = "handleForgetLevelChunk", at = @At("HEAD"), cancellable = true)
	private void brilliant$keepChunk(net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket packet, CallbackInfo ci) {
		if (!net.minecraft.client.Minecraft.getInstance().isSameThread()) {
			return;
		}
		net.brilliantw.richpresence.FakeChunks.onForget(packet.pos());
		if (net.brilliantw.richpresence.FakeChunks.keep(packet.pos())) {
			ci.cancel();
		}
	}

	@Inject(method = "handleRespawn", at = @At("HEAD"))
	private void brilliant$saveBeforeRespawn(net.minecraft.network.protocol.game.ClientboundRespawnPacket packet, CallbackInfo ci) {
		if (net.minecraft.client.Minecraft.getInstance().isSameThread()) {
			net.brilliantw.richpresence.FakeChunks.saveAround(net.minecraft.client.Minecraft.getInstance());
		}
	}
}

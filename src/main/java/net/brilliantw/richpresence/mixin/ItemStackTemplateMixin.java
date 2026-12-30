package net.brilliantw.richpresence.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
import net.brilliantw.richpresence.RichPresenceModClient;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStackTemplate.class)
//?} else {
/*@Mixin(net.minecraft.world.item.ItemStack.class)
*///?}
public class ItemStackTemplateMixin {
	//? if >=26.1 {
	@Shadow @Final private Holder<Item> item;
	@Shadow @Final private int count;
	@Shadow @Final private DataComponentPatch components;

	@Inject(method = "create", at = @At("HEAD"), cancellable = true)
	private void brilliant$allowOversized(CallbackInfoReturnable<ItemStack> cir) {
		if (count <= 1) {
			return;
		}
		ItemStack stack = new ItemStack(item, count, components);
		if (count > stack.getMaxStackSize() && RichPresenceModClient.isOnBrilliantServer()
				&& ItemStack.validateStrict(stack.copyWithCount(1)).isSuccess()) {
			cir.setReturnValue(stack);
		}
	}
	//?}
}

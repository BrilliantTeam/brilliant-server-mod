package net.brilliantw.richpresence.mixin;

import java.util.List;
import net.brilliantw.richpresence.ShulkerPreview;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ShulkerPinMixin {
	//? if >=26.4 {
	/*@Shadow
	protected abstract net.minecraft.client.gui.components.inventory.SlotWidget getHoveredSlot();

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void brilliant$pinnedPreview(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		var widget = getHoveredSlot();
		ItemStack hovered = widget != null && screen.getMenu().getCarried().isEmpty() ? widget.slot().getItem() : ItemStack.EMPTY;
		ItemStack stack = ShulkerPreview.pinned(screen, hovered, graphics.mouseX(), graphics.mouseY());
		if (stack == null) {
			return;
		}
		List<net.minecraft.util.FormattedCharSequence> lines = net.minecraft.client.gui.screens.Screen.getTooltipFromItem(Minecraft.getInstance(), stack).stream().map(Component::getVisualOrderText).toList();
		graphics.setTooltipForNextFrame(Minecraft.getInstance().font, lines, stack.getTooltipImage(), net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE,
				ShulkerPreview.pinX(), ShulkerPreview.pinY(), true, stack.get(DataComponents.TOOLTIP_STYLE));
	}
	*///?} else if >=26.1 {
	@Shadow protected Slot hoveredSlot;

	@Shadow
	protected abstract List<Component> getTooltipFromContainerItem(ItemStack stack);

	@Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
	private void brilliant$pinnedPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		ItemStack hovered = hoveredSlot != null && screen.getMenu().getCarried().isEmpty() ? hoveredSlot.getItem() : ItemStack.EMPTY;
		ItemStack stack = ShulkerPreview.pinned(screen, hovered, mouseX, mouseY);
		if (stack == null) {
			return;
		}
		graphics.setTooltipForNextFrame(Minecraft.getInstance().font, getTooltipFromContainerItem(stack), stack.getTooltipImage(),
				ShulkerPreview.pinX(), ShulkerPreview.pinY(), stack.get(DataComponents.TOOLTIP_STYLE));
		ci.cancel();
	}
	//?} else {
	/*@Shadow protected Slot hoveredSlot;

	@Shadow
	protected abstract List<Component> getTooltipFromContainerItem(ItemStack stack);

	@Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true)
	private void brilliant$pinnedPreview(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		ItemStack hovered = hoveredSlot != null && screen.getMenu().getCarried().isEmpty() ? hoveredSlot.getItem() : ItemStack.EMPTY;
		ItemStack stack = ShulkerPreview.pinned(screen, hovered, mouseX, mouseY);
		if (stack == null) {
			return;
		}
		graphics.setTooltipForNextFrame(Minecraft.getInstance().font, getTooltipFromContainerItem(stack), stack.getTooltipImage(),
				ShulkerPreview.pinX(), ShulkerPreview.pinY(), stack.get(DataComponents.TOOLTIP_STYLE));
		ci.cancel();
	}
	*///?}

	@Unique private boolean brilliant$swallowRelease;

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void brilliant$blockClicksOnPinned(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (ShulkerPreview.consumesClick(this, event.x(), event.y())) {
			brilliant$swallowRelease = true;
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void brilliant$blockReleaseOnPinned(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (brilliant$swallowRelease) {
			brilliant$swallowRelease = false;
			cir.setReturnValue(true);
		}
	}
}

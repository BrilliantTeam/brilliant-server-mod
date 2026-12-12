package net.brilliantw.richpresence.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int brilliant$leftPos();

	@Accessor("topPos")
	int brilliant$topPos();

	//? if >=26.4 {
	/*@Invoker("getHoveredSlot")
	net.minecraft.client.gui.components.inventory.SlotWidget brilliant$hoveredSlotWidget();

	@Accessor("slotGroups")
	java.util.List<net.minecraft.client.gui.components.inventory.SlotGroup> brilliant$slotGroups();

	@Invoker("slotClicked")
	void brilliant$slotClicked(net.minecraft.client.gui.components.inventory.SlotWidget slot, int index, int button, net.minecraft.world.inventory.ContainerInput input);
	*///?} else if >=26.1 {
	@Accessor("hoveredSlot")
	Slot brilliant$hoveredSlot();

	@Invoker("slotClicked")
	void brilliant$slotClicked(Slot slot, int index, int button, net.minecraft.world.inventory.ContainerInput input);
	//?} else {
	/*@Accessor("hoveredSlot")
	Slot brilliant$hoveredSlot();

	@Invoker("slotClicked")
	void brilliant$slotClicked(Slot slot, int index, int button, net.minecraft.world.inventory.ClickType input);
	*///?}
}

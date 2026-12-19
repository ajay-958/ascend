package com.ascend.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 2.39: the inventory, chests and workstations are dark System glass now, so vanilla's dark-grey labels ("Inventory",
 * "Chest", enchanting text...) would vanish. While a container screen is open those few colours are swapped for
 * light ones. Every other text colour is left alone.
 */
@Mixin(GuiGraphics.class)
public abstract class ContainerTextMixin {
	private static int ascend$light(int color) {
		if (!(Minecraft.getInstance().screen instanceof AbstractContainerScreen<?>)) return color;
		int a = color & 0xFF000000;
		return switch (color & 0xFFFFFF) {
			case 0x404040 -> a | 0xC8DCEC;   // titles and "Inventory"
			case 0x685E4A -> a | 0x8FB0CC;   // enchanting: unaffordable option
			case 0x342F25 -> a | 0x5A7A98;   // enchanting: unaffordable option, shadow tone
			case 0x407F10 -> a | 0x6BCF6B;   // enchanting: level cost
			default -> color;
		};
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I", at = @At("HEAD"), ordinal = 2, argsOnly = true, require = 0)
	private int ascend$stringColor(int color) {
		return ascend$light(color);
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I", at = @At("HEAD"), ordinal = 2, argsOnly = true, require = 0)
	private int ascend$sequenceColor(int color) {
		return ascend$light(color);
	}
}

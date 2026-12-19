package com.ascend.client.mixin;

import com.ascend.client.Ui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 2.38: boss bars are drawn in the same System style as every other bar in the mod. */
@Mixin(BossHealthOverlay.class)
public abstract class BossBarMixin {
	@Inject(method = "drawBar(Lnet/minecraft/client/gui/GuiGraphics;IILnet/minecraft/world/BossEvent;)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void ascend$systemBar(GuiGraphics g, int x, int y, BossEvent event, CallbackInfo ci) {
		Ui.bossBar(g, x, y, event);
		ci.cancel();
	}
}

package com.ascend.client.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 2.19: health is drawn as one System bar with numbers (Hud.drawHealth) instead of rows of hearts, which filled the
 * screen once you had lots of max health. The armor row sits right above the bar instead of above many heart rows.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Inject(method = "renderHearts", at = @At("HEAD"), cancellable = true, require = 0)
	private void ascend$noHearts(GuiGraphics g, Player player, int x, int y, int rowHeight, int regen, float maxHealth, int health,
								 int displayHealth, int absorption, boolean blink, CallbackInfo ci) {
		ci.cancel();
	}

	@ModifyVariable(method = "renderArmor", at = @At("HEAD"), ordinal = 1, argsOnly = true, require = 0)
	private static int ascend$oneRow(int rows) {
		return 1;
	}
}

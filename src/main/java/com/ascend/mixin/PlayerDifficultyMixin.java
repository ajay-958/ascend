package com.ascend.mixin;

import com.ascend.Difficulty;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 2.39 difficulty, per player: monster hits on you are scaled by your difficulty (before armour, like vanilla's own
 * difficulty), and on Easy you keep your items and levels when you die.
 */
@Mixin(Player.class)
public abstract class PlayerDifficultyMixin {
	@ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), ordinal = 0, argsOnly = true, require = 0)
	private float ascend$scaleByDifficulty(float amount) {
		if ((Object) this instanceof ServerPlayer p && Difficulty.lastSource != null) {
			return amount * Difficulty.scaleHit(p, Difficulty.lastSource.getEntity());
		}
		return amount;
	}

	@Inject(method = "dropEquipment", at = @At("HEAD"), cancellable = true, require = 0)
	private void ascend$easyKeepsItems(CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer p && Difficulty.keepsInventory(p)) ci.cancel();
	}

	@Inject(method = "getBaseExperienceReward", at = @At("HEAD"), cancellable = true, require = 0)
	private void ascend$easyKeepsLevels(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this instanceof ServerPlayer p && Difficulty.keepsInventory(p)) cir.setReturnValue(0);
	}
}

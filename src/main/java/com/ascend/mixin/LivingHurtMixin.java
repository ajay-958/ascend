package com.ascend.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 2.39: remembers the damage source of the hit being processed, for PlayerDifficultyMixin. */
@Mixin(LivingEntity.class)
public abstract class LivingHurtMixin {
	@Inject(method = "hurt", at = @At("HEAD"), require = 0)
	private void ascend$rememberSource(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		com.ascend.Difficulty.lastSource = source;
	}
}

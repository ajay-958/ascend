package com.ascend.mixin;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 2.40.1: vanilla caps max health at 1024. Ascend's bosses are meant to have thousands (Kamish ~11,000, Monarchs at
 * higher stars, scaled Gate bosses), and were all silently clamped to 1024. The cap is raised to 1,000,000.
 */
@Mixin(RangedAttribute.class)
public abstract class AttributeCapMixin {
	@Shadow @Final @Mutable private double maxValue;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void ascend$raiseHealthCap(String id, double defaultValue, double min, double max, CallbackInfo ci) {
		if ("attribute.name.generic.max_health".equals(id)) this.maxValue = 1_000_000.0;
	}
}

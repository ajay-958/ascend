package com.ascend.client.mixin;

import com.ascend.client.RedMoonSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 2.22: a red sky during the Red Moon. */
@Mixin(ClientLevel.class)
public abstract class RedMoonLevelMixin {
	@Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void ascend$redSky(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
		cir.setReturnValue(RedMoonSky.tintSky(cir.getReturnValue()));
	}
}

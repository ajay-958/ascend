package com.ascend.client.mixin;

import com.ascend.client.RedMoonSky;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 2.22: the red moon is drawn right after the vanilla sky. */
@Mixin(LevelRenderer.class)
public abstract class RedMoonSkyMixin {
	@Inject(method = "renderSky", at = @At("TAIL"), require = 0)
	private void ascend$redMoon(Matrix4f frustum, Matrix4f projection, float partialTick, Camera camera, boolean foggy, Runnable fogSetup, CallbackInfo ci) {
		RedMoonSky.drawMoon(frustum, partialTick);
	}
}

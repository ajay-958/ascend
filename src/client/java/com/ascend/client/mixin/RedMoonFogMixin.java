package com.ascend.client.mixin;

import com.ascend.client.RedMoonSky;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 2.22: red fog / horizon during the Red Moon. */
@Mixin(FogRenderer.class)
public abstract class RedMoonFogMixin {
	@Shadow private static float fogRed;
	@Shadow private static float fogGreen;
	@Shadow private static float fogBlue;

	@Inject(method = "setupColor", at = @At("TAIL"), require = 0)
	private static void ascend$redFog(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorld, CallbackInfo ci) {
		float[] c = RedMoonSky.tintFog(fogRed, fogGreen, fogBlue);
		if (c[0] == fogRed && c[1] == fogGreen && c[2] == fogBlue) return;
		fogRed = c[0];
		fogGreen = c[1];
		fogBlue = c[2];
		RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0f);
	}
}

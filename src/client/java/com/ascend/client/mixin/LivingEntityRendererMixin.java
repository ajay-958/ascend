package com.ascend.client.mixin;

import com.ascend.client.Poses;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whole-body motion for fight animations: Phantom Dance spins, leaping bosses tilt forward. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"), require = 0)
	private void ascend$animTransform(LivingEntity entity, PoseStack pose, float bob, float bodyRot, float partialTick, float scale, CallbackInfo ci) {
		Poses.transform(entity, pose, partialTick);
	}
}

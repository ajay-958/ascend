package com.ascend.client.mixin;

import com.ascend.client.Poses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets players (and Ren, who uses the player model) strike anime poses when they use skills.
 * Runs at the end of HumanoidModel.setupAnim, before PlayerModel copies the arms onto the sleeves.
 * Bosses don't need this: their own model classes apply poses directly.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"), require = 0)
	private void ascend$skillPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
								  float netHeadYaw, float headPitch, CallbackInfo ci) {
		Object self = this;
		if (self instanceof PlayerModel<?> model) Poses.humanoid(model, entity, ageInTicks);
	}
}

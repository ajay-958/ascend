package com.ascend.client;

import com.ascend.client.model.LairBossModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

/**
 * 2.24: the Ender Dragon gets a new body (modelgen/dragon_model.py): an obsidian-scaled void dragon with glowing
 * violet veins and crystal spines. It replaces the vanilla renderer; flight still comes from the vanilla AI.
 */
public final class DragonBody {
	private DragonBody() {}

	static final MonarchBodies.Set SET = new MonarchBodies.Set("none", LairBossAnims.ED_IDLE, LairBossAnims.ED_WALK, LairBossAnims.ED_SWING, null, null,
			java.util.Map.of(com.ascend.Anim.ROAR, LairBossAnims.ED_ROAR, com.ascend.Anim.CAST, LairBossAnims.ED_CAST));

	static final class Renderer extends MonarchBodies.Renderer<EnderDragon> {
		Renderer(EntityRendererProvider.Context ctx) {
			super(ctx, LairBossModels.ENDER_DRAGON_BODY, SET, "ender_dragon_body", 4f);
		}

		@Override
		protected void scale(EnderDragon entity, PoseStack pose, float partialTick) {
			pose.scale(3.5f, 3.5f, 3.5f);
		}

		@Override
		protected void setupRotations(EnderDragon entity, PoseStack pose, float bob, float bodyYaw, float partialTick, float scale) {
			// the dragon's yaw points the other way from other mobs'; tilt it with its climb/dive
			pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
			double dy = entity.getDeltaMovement().y;
			pose.mulPose(Axis.XP.rotationDegrees((float) Mth.clamp(-dy * 35, -25, 25)));
			if (entity.dragonDeathTime > 0) pose.mulPose(Axis.ZP.rotationDegrees((entity.dragonDeathTime + partialTick) * 0.6f));
		}
	}

	static void register() {
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.ENDER_DRAGON_BODY, LairBossModels::ender_dragon_body);
		EntityRendererRegistry.register(EntityType.ENDER_DRAGON, Renderer::new);
	}
}

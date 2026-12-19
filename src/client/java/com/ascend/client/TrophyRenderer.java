package com.ascend.client;

import com.ascend.Trophies;
import com.ascend.client.model.GateBossModels;
import com.ascend.client.model.MonarchModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** Draws a small, slowly animated statue of the boss on top of its trophy pedestal. */
public class TrophyRenderer implements BlockEntityRenderer<Trophies.TrophyBlockEntity> {
	private record Statue(MonarchBodies.Model<Mob> model, ResourceLocation tex, RenderType glow, float scale) {}

	private final Statue[] statues = new Statue[Trophies.Kind.values().length];

	public TrophyRenderer(BlockEntityRendererProvider.Context ctx) {
		statues[0] = statue(ctx, com.ascend.client.model.LairBossModels.SEAL_CRYSTAL_COLOSSUS, LairBodies.CRYSTAL_COLOSSUS, "seal_crystal_colossus", 0.26f);
		statues[1] = statue(ctx, com.ascend.client.model.LairBossModels.SEAL_AURORA_WRAITH, LairBodies.AURORA_WRAITH, "seal_aurora_wraith", 0.24f);
		statues[2] = statue(ctx, com.ascend.client.model.LairBossModels.SEAL_NEON_STALKER, LairBodies.NEON_STALKER, "seal_neon_stalker", 0.24f);
		statues[3] = statue(ctx, com.ascend.client.model.LairBossModels.SEAL_VOID_KNIGHT, LairBodies.VOID_KNIGHT, "seal_void_knight", 0.28f);
		statues[4] = statue(ctx, MonarchModels.MONARCH_AZGAROTH, MonarchBodies.AZGAROTH, "monarch_azgaroth", 0.24f);
		statues[5] = statue(ctx, MonarchModels.MONARCH_SYLVARA, MonarchBodies.SYLVARA, "monarch_sylvara", 0.3f);
		statues[6] = statue(ctx, MonarchModels.MONARCH_AURELION, MonarchBodies.AURELION, "monarch_aurelion", 0.26f);
		statues[7] = statue(ctx, com.ascend.client.model.LairBossModels.LAIR_PRISMARA, LairBodies.PRISMARA, "lair_prismara", 0.24f);
		statues[8] = statue(ctx, com.ascend.client.model.LairBossModels.LAIR_AURORAX, LairBodies.AURORAX, "lair_aurorax", 0.2f);
		statues[9] = statue(ctx, com.ascend.client.model.LairBossModels.LAIR_VORR, LairBodies.VORR, "lair_vorr", 0.24f);
		statues[10] = statue(ctx, com.ascend.client.model.LairBossModels.LAIR_NYXERIS, LairBodies.NYXERIS, "lair_nyxeris", 0.22f);
		statues[11] = statue(ctx, com.ascend.client.model.LairBossModels.LAIR_LUMARA, LairBodies.LUMARA, "lair_lumara", 0.26f);
		statues[12] = statue(ctx, com.ascend.client.model.LairBossModels.GUARDIAN_INFERNAL_CHAMPION, LairBodies.INFERNAL_CHAMPION, "guardian_infernal_champion", 0.22f);
		statues[13] = statue(ctx, com.ascend.client.model.LairBossModels.GUARDIAN_FROZEN_REGENT, LairBodies.FROZEN_REGENT, "guardian_frozen_regent", 0.2f);
		statues[14] = statue(ctx, com.ascend.client.model.LairBossModels.GUARDIAN_STAR_ORACLE, LairBodies.STAR_ORACLE, "guardian_star_oracle", 0.24f);
		statues[15] = statue(ctx, com.ascend.client.model.LairBossModels.BOSS_DEMON_KING, LairBodies.DEMON_KING, "boss_demon_king", 0.2f);
		statues[16] = statue(ctx, com.ascend.client.model.LairBossModels.BOSS_SHADOW_ECHO, LairBodies.SHADOW_ECHO, "boss_shadow_echo", 0.26f);
		statues[17] = statue(ctx, com.ascend.client.model.LairBossModels.ENDER_DRAGON_BODY, DragonBody.SET, "ender_dragon_body", 0.12f);
	}

	private static Statue statue(BlockEntityRendererProvider.Context ctx, ModelLayerLocation layer, MonarchBodies.Set set, String name, float scale) {
		return new Statue(new MonarchBodies.Model<>(ctx.bakeLayer(layer), set), BossRenderers.tex(name),
				RenderType.eyes(BossRenderers.tex(name + "_glow")), scale);
	}

	@Override
	public void render(Trophies.TrophyBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		if (!(be.getBlockState().getBlock() instanceof Trophies.TrophyBlock block)) return;
		Statue s = statues[block.kind.ordinal()];
		float age = (be.getLevel() == null ? 0 : be.getLevel().getGameTime()) + partialTick;
		s.model().poseStatue(age);
		pose.pushPose();
		pose.translate(0.5, 5 / 16.0, 0.5); // top of the pedestal
		float facing = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot();
		pose.mulPose(Axis.YP.rotationDegrees(-facing));
		pose.scale(-s.scale(), -s.scale(), s.scale());
		pose.translate(0, -1.501, 0); // same as a living entity's model space
		s.model().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(s.tex())), light, OverlayTexture.NO_OVERLAY);
		s.model().renderToBuffer(pose, buffers.getBuffer(s.glow()), 0xF000F0, OverlayTexture.NO_OVERLAY);
		pose.popPose();
	}
}

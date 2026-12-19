package com.ascend.client;

import com.ascend.Ascend;
import com.ascend.entity.RiftEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A Gate: a solid swirling oval (opaque core) with a counter-rotating layer of bright wisps
 * and a pulsing glow ring, always turned toward the camera.
 */
public class RiftRenderer extends EntityRenderer<RiftEntity> {
	private static final ResourceLocation CORE = Ascend.id("textures/entity/rift_core.png");
	private static final ResourceLocation WISP = Ascend.id("textures/entity/rift_wisp.png");
	private static final ResourceLocation GLOW = Ascend.id("textures/entity/rift_glow.png");
	private static final int FULL_BRIGHT = 0xF000F0;

	public RiftRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		this.shadowRadius = 0f;
	}

	@Override
	public void render(RiftEntity rift, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
		float t = rift.tickCount + partialTick;
		float s = rift.size() * Math.min(1f, t / 12f); // opens over half a second
		if (s <= 0.01f) return;
		int c = rift.color();
		int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
		float pulse = 0.5f + 0.5f * Mth.sin(t * 0.12f);

		pose.pushPose();
		pose.translate(0, 1.7f * rift.size(), 0);
		pose.mulPose(Axis.YP.rotationDegrees(180f - entityRenderDispatcher.camera.getYRot()));
		// outer glow (bigger quad; the ring sits at its 1/1.35 radius)
		quad(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), 1.3f * 1.35f * s, 1.8f * 1.35f * s, t * 0.4f, -0.03f,
				r, g, b, (int) (170 + 80 * pulse));
		// solid swirling core
		quad(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CORE)), 1.3f * s, 1.8f * s, t * 2.2f, 0f, r, g, b, 255);
		// bright wisps spinning the other way
		quad(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(WISP)), 1.3f * s, 1.8f * s, -t * 3.5f, 0.03f,
				(r + 255 * 2) / 3, (g + 255 * 2) / 3, (b + 255 * 2) / 3, 220);
		pose.popPose();
		if (rift.beam()) { // 2.21: a pillar of light in the Gate's colour, seen from far across the Overworld
			int top = 3 + (int) (3.6f * rift.size());
			int height = Math.max(32, 330 - (int) rift.getY() - top);
			pose.pushPose();
			pose.translate(-0.5, top, -0.5);
			int beamCol = 0xFF000000 | (Math.min(255, r + 40) << 16) | (Math.min(255, g + 40) << 8) | Math.min(255, b + 40);
			net.minecraft.client.renderer.blockentity.BeaconRenderer.renderBeaconBeam(pose, buffers,
					net.minecraft.client.renderer.blockentity.BeaconRenderer.BEAM_LOCATION, partialTick, 1f, rift.level().getGameTime(),
					0, height, beamCol, 0.35f + 0.08f * pulse, 0.6f);
			pose.popPose();
		}
		super.render(rift, yaw, partialTick, pose, buffers, light);
	}

	/** A unit quad, spun around its centre, then stretched to an oval of half-size w x h. */
	private static void quad(PoseStack pose, VertexConsumer vc, float w, float h, float spinDeg, float z, int r, int g, int b, int a) {
		pose.pushPose();
		pose.translate(0, 0, z);
		pose.scale(w, h, 1f);
		pose.mulPose(Axis.ZP.rotationDegrees(spinDeg));
		PoseStack.Pose last = pose.last();
		vertex(vc, last, -1, -1, 0, 1, r, g, b, a);
		vertex(vc, last, 1, -1, 1, 1, r, g, b, a);
		vertex(vc, last, 1, 1, 1, 0, r, g, b, a);
		vertex(vc, last, -1, 1, 0, 0, r, g, b, a);
		pose.popPose();
	}

	private static void vertex(VertexConsumer vc, PoseStack.Pose last, float x, float y, float u, float v, int r, int g, int b, int a) {
		vc.addVertex(last, x, y, 0).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT).setNormal(last, 0, 0, 1);
	}

	@Override
	public ResourceLocation getTextureLocation(RiftEntity rift) {
		return CORE;
	}
}

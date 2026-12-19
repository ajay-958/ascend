package com.ascend.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.ascend.Ascend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 2.22 Red Moon look for the Overworld: a huge blood-red moon drawn over the vanilla one, and a red cast on the
 * sky and fog. Fades in at dusk and out at dawn. Called from the sky/fog mixins.
 */
public final class RedMoonSky {
	private RedMoonSky() {}

	private static final ResourceLocation MOON = Ascend.id("textures/environment/red_moon.png");
	private static float strength;   // 0..1, eased
	private static long lastFrame;

	/** How red the world is right now (0 = normal). */
	public static float strength() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || !mc.level.dimension().equals(Level.OVERWORLD)) return 0f;
		long now = System.currentTimeMillis();
		float dt = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1000f);
		lastFrame = now;
		float target = ClientState.redMoon ? nightFactor(mc) : 0f;
		strength += (target - strength) * Math.min(1f, dt * 0.6f);
		return strength;
	}

	private static float nightFactor(Minecraft mc) {
		long tod = mc.level.getDayTime() % 24000L;
		if (tod < 12500 || tod > 23500) return 0f;
		return Mth.clamp(Math.min((tod - 12500) / 1000f, (23500 - tod) / 1000f), 0f, 1f);
	}

	public static Vec3 tintSky(Vec3 c) {
		float k = strength();
		if (k <= 0.001f) return c;
		return new Vec3(Mth.lerp(k, c.x, 0.32), Mth.lerp(k, c.y, 0.02), Mth.lerp(k, c.z, 0.03));
	}

	public static float[] tintFog(float r, float g, float b) {
		float k = strength() * 0.85f;
		return new float[]{Mth.lerp(k, r, 0.28f), Mth.lerp(k, g, 0.03f), Mth.lerp(k, b, 0.04f)};
	}

	/** Draw the red moon where the vanilla moon is (same rotation), a bit bigger, with a glow. */
	public static void drawMoon(Matrix4f frustum, float partialTick) {
		float k = strength;
		Minecraft mc = Minecraft.getInstance();
		if (k <= 0.01f || mc.level == null) return;
		PoseStack pose = new PoseStack();
		pose.mulPose(frustum);
		pose.mulPose(Axis.YP.rotationDegrees(-90f));
		pose.mulPose(Axis.XP.rotationDegrees(mc.level.getTimeOfDay(partialTick) * 360f));
		Matrix4f m = pose.last().pose();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		RenderSystem.setShaderTexture(0, MOON);
		RenderSystem.setShaderColor(1f, 1f, 1f, k);
		float s = 34f;
		BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		b.addVertex(m, -s, -100f, s).setUv(0f, 1f);
		b.addVertex(m, s, -100f, s).setUv(1f, 1f);
		b.addVertex(m, s, -100f, -s).setUv(1f, 0f);
		b.addVertex(m, -s, -100f, -s).setUv(0f, 0f);
		BufferUploader.drawWithShader(b.buildOrThrow());
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
	}
}

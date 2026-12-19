package com.ascend.client;

import com.ascend.Monarchs;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The sky of the Monarchs' Domain (2.40): a permanent eclipse. A black sun with a burning corona and slow light
 * rays, the Monarchs' gold seal turning around it, a horizon that glows like an endless sunset, slow smoke
 * clouds, glowing cracks and embers rising from the islands. Each biome tints it (fire, silver, midnight gold).
 */
public final class DomainSky {
	private DomainSky() {}

	private static final float R = 100f;
	private static float[][] stars;
	private static List<float[][]> cracks;

	public static void register() {
		DimensionRenderingRegistry.registerSkyRenderer(Monarchs.REALM, DomainSky::render);
		DimensionRenderingRegistry.registerCloudRenderer(Monarchs.REALM, ctx -> { });
		DimensionRenderingRegistry.registerWeatherRenderer(Monarchs.REALM, ctx -> { });
	}

	// ---------------------------------------------------------------- helpers

	private static Vector3f dir(double az, double el) {
		double c = Math.cos(el);
		return new Vector3f((float) (c * Math.sin(az)) * R, (float) Math.sin(el) * R, (float) (c * Math.cos(az)) * R);
	}

	private static void v(BufferBuilder b, Matrix4f m, Vector3f p, int rgb, float a) {
		b.addVertex(m, p.x, p.y, p.z).setColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, a);
	}

	/** Two axes perpendicular to the view direction of a sky point, for drawing flat things there. */
	private static Vector3f[] basis(Vector3f center) {
		Vector3f n = new Vector3f(center).normalize();
		Vector3f u = new Vector3f(n).cross(0, 1, 0);
		if (u.lengthSquared() < 1e-4f) u.set(1, 0, 0);
		u.normalize();
		Vector3f w = new Vector3f(n).cross(u).normalize();
		return new Vector3f[]{u, w};
	}

	/** A soft disc: colour `in` at the centre fading to `out` (alpha aOut) at the rim. Triangles. */
	private static void disc(BufferBuilder b, Matrix4f m, Vector3f c, float radius, float squash, float tilt,
							 int in, float aIn, int out, float aOut, int seg) {
		Vector3f[] uw = basis(c);
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2 * i / seg + tilt, a1 = Math.PI * 2 * (i + 1) / seg + tilt;
			v(b, m, c, in, aIn);
			v(b, m, point(c, uw, radius, squash, a0), out, aOut);
			v(b, m, point(c, uw, radius, squash, a1), out, aOut);
		}
	}

	private static Vector3f point(Vector3f c, Vector3f[] uw, float r, float squash, double a) {
		return new Vector3f(c).add(new Vector3f(uw[0]).mul((float) Math.cos(a) * r)).add(new Vector3f(uw[1]).mul((float) Math.sin(a) * r * squash));
	}

	/** A ring band between two radii (for the planet's ring and the eclipse rim). Triangles. */
	private static void band(BufferBuilder b, Matrix4f m, Vector3f c, float r0, float r1, float squash, double tilt,
							 int col, float a0, float a1, int seg, boolean frontOnly) {
		Vector3f[] uw = basis(c);
		for (int i = 0; i < seg; i++) {
			double t0 = Math.PI * 2 * i / seg, t1 = Math.PI * 2 * (i + 1) / seg;
			if (frontOnly && Math.sin(t0) < 0) continue;
			Vector3f p0 = rot(c, uw, r0, squash, t0, tilt), p1 = rot(c, uw, r0, squash, t1, tilt);
			Vector3f q0 = rot(c, uw, r1, squash, t0, tilt), q1 = rot(c, uw, r1, squash, t1, tilt);
			v(b, m, p0, col, a0); v(b, m, q0, col, a1); v(b, m, q1, col, a1);
			v(b, m, p0, col, a0); v(b, m, q1, col, a1); v(b, m, p1, col, a0);
		}
	}

	private static Vector3f rot(Vector3f c, Vector3f[] uw, float r, float squash, double t, double tilt) {
		double x = Math.cos(t) * r, y = Math.sin(t) * r * squash;
		double xr = x * Math.cos(tilt) - y * Math.sin(tilt), yr = x * Math.sin(tilt) + y * Math.cos(tilt);
		return new Vector3f(c).add(new Vector3f(uw[0]).mul((float) xr)).add(new Vector3f(uw[1]).mul((float) yr));
	}

	private static BufferBuilder tris() {
		return Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
	}

	// ---------------------------------------------------------------- the sky

	private static int mixRgb(int a, int b, float t) {
		int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
		int g = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
		int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
		return (r << 16) | (g << 8) | bl;
	}

	// 2.40: the Domain is the Monarchs' eclipse: a warm, burning sky, nothing like the Abyss's cold space.
	// Each biome tints it: { horizon glow, low sky, high sky, zenith, accent (rays, ring, cracks) }.
	private static final int[][] PALETTE = {
			{0xFF7A2A, 0x5A0E0C, 0x220406, 0x070103, 0xFFB040},   // Demon Wastes: fire and ash
			{0xC8D8F0, 0x34405E, 0x101626, 0x040610, 0xDDE8FF},   // Frozen Kingdom: silver and pale blue
			{0xE8B860, 0x23305E, 0x0C1230, 0x030514, 0xFFD27A},   // Celestial Highlands: midnight and gold
	};
	private static final float[] W = {0, 0, 1};

	private static void updateWeights(Minecraft mc) {
		int target = 2;
		if (mc.level != null && mc.player != null) {
			var key = mc.level.getBiome(mc.player.blockPosition()).unwrapKey();
			if (key.isPresent()) {
				String p = key.get().location().getPath();
				target = p.contains("demon") || p.contains("bone") ? 0 : p.contains("frozen") ? 1 : 2;
			}
		}
		for (int i = 0; i < W.length; i++) W[i] += ((i == target ? 1f : 0f) - W[i]) * 0.02f;
	}

	private static int pal(int slot) {
		float r = 0, g = 0, bl = 0, sum = 0;
		for (int i = 0; i < PALETTE.length; i++) {
			int c = PALETTE[i][slot];
			r += ((c >> 16) & 0xFF) * W[i];
			g += ((c >> 8) & 0xFF) * W[i];
			bl += (c & 0xFF) * W[i];
			sum += W[i];
		}
		sum = Math.max(0.001f, sum);
		return ((int) (r / sum) << 16) | ((int) (g / sum) << 8) | (int) (bl / sum);
	}

	static void render(WorldRenderContext ctx) {
		PoseStack pose = new PoseStack();
		pose.mulPose(ctx.positionMatrix());
		Matrix4f m = pose.last().pose();
		float time = (System.nanoTime() / 1_000_000_000f) % 10000f;
		updateWeights(Minecraft.getInstance());
		int horizon = pal(0), low = pal(1), high = pal(2), zenith = pal(3), accent = pal(4);

		RenderSystem.depthMask(false);
		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		float[] fc = RenderSystem.getShaderFogColor();
		int fog = ((int) (fc[0] * 255) << 16) | ((int) (fc[1] * 255) << 8) | (int) (fc[2] * 255);

		// 1) dome: the biome's low sky at the horizon, darkening to near-black overhead
		BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		int[] col = {low, mixRgb(low, high, 0.5f), high, mixRgb(high, zenith, 0.6f), zenith};
		double[] el = {Math.toRadians(-30), 0, Math.toRadians(10), Math.toRadians(28), Math.toRadians(55), Math.toRadians(90)};
		int seg = 32;
		for (int ring = 0; ring < el.length - 1; ring++) {
			int c0 = col[Math.max(0, ring - 1)], c1 = col[Math.min(col.length - 1, ring)];
			if (ring <= 1) c0 = ring == 0 ? fog : mixRgb(fog, c0, 0.5f);   // land melts into the sky with no seam
			if (ring == 0) c1 = mixRgb(fog, c1, 0.35f);
			for (int i = 0; i < seg; i++) {
				double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
				v(b, m, dir(a0, el[ring]), c0, 1f);
				v(b, m, dir(a1, el[ring]), c0, 1f);
				v(b, m, dir(a1, el[ring + 1]), c1, 1f);
				v(b, m, dir(a0, el[ring + 1]), c1, 1f);
			}
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE); // additive light from here
		// 2) the never-ending sunset: a burning band all around the horizon, brightest under the eclipse
		double sunAz = Math.toRadians(20);
		b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		for (int i = 0; i < 64; i++) {
			double a0 = Math.PI * 2 * i / 64, a1 = Math.PI * 2 * (i + 1) / 64;
			float k0 = 0.35f + 0.45f * (float) Math.pow(0.5 + 0.5 * Math.cos(a0 - sunAz), 3);
			float k1 = 0.35f + 0.45f * (float) Math.pow(0.5 + 0.5 * Math.cos(a1 - sunAz), 3);
			double lo = Math.toRadians(-4), hi = Math.toRadians(22);
			v(b, m, dir(a0, lo), horizon, k0);
			v(b, m, dir(a1, lo), horizon, k1);
			v(b, m, dir(a1, hi), horizon, 0f);
			v(b, m, dir(a0, hi), horizon, 0f);
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		// 3) slow smoke clouds in the sky's own colour (no rainbow nebulae)
		b = tris();
		RandomSource nr = RandomSource.create(4242L);
		for (int i = 0; i < 14; i++) {
			double az = i * 0.45 + nr.nextDouble() * 0.3 + time * 0.004, e = Math.toRadians(14 + 26 * nr.nextDouble());
			int c = mixRgb(horizon, low, 0.55f);
			float pulse = 0.8f + 0.2f * Mth.sin(time * 0.15f + i);
			disc(b, m, dir(az, e), 26 + nr.nextFloat() * 18, 0.35f + nr.nextFloat() * 0.25f, nr.nextFloat() * 0.6f - 0.3f, c, 0.10f * pulse, c, 0f, 20);
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		// 4) stars: fewer and dimmer, only high up where the sky is dark
		if (stars == null) {
			RandomSource r = RandomSource.create(5150L);
			stars = new float[700][];
			for (int i = 0; i < stars.length; i++) {
				double az = r.nextDouble() * Math.PI * 2, e = Math.asin(0.35 + r.nextDouble() * 0.65);
				stars[i] = new float[]{(float) az, (float) e, 0.1f + r.nextFloat() * 0.22f, r.nextFloat() * 6.28f, r.nextFloat()};
			}
		}
		b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		for (float[] st : stars) {
			Vector3f c = dir(st[0], st[1]);
			Vector3f[] uw = basis(c);
			Vector3f u = new Vector3f(uw[0]).mul(st[2]), w = new Vector3f(uw[1]).mul(st[2]);
			float a = 0.25f + 0.25f * Mth.sin(time * (0.6f + st[4]) + st[3]);
			int sc = st[4] > 0.85f ? accent : 0xFFFFFF;
			v(b, m, new Vector3f(c).sub(u).sub(w), sc, a);
			v(b, m, new Vector3f(c).add(u).sub(w), sc, a);
			v(b, m, new Vector3f(c).add(u).add(w), sc, a);
			v(b, m, new Vector3f(c).sub(u).add(w), sc, a);
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		// 5) cracks of light across the sky, in the accent colour
		if (cracks == null) cracks = makeCracks();
		b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		int crackGlow = mixRgb(accent, 0xFF3010, 0.4f), crackCore = mixRgb(accent, 0xFFFFFF, 0.6f);
		for (int k = 0; k < cracks.size(); k++) {
			float[][] pts = cracks.get(k);
			float glow = 0.45f + 0.35f * Mth.sin(time * 0.9f + k * 1.7f);
			for (int i = 0; i + 1 < pts.length; i++) {
				Vector3f p0 = dir(pts[i][0], pts[i][1]), p1 = dir(pts[i + 1][0], pts[i + 1][1]);
				float width = pts[i][2];
				Vector3f along = new Vector3f(p1).sub(p0);
				Vector3f side = new Vector3f(along).cross(new Vector3f(p0).normalize()).normalize();
				for (int pass = 0; pass < 2; pass++) {
					float wdt = pass == 0 ? width * 3.5f : width;
					int c = pass == 0 ? crackGlow : crackCore;
					float a = (pass == 0 ? 0.22f : 0.8f) * glow;
					Vector3f sv = new Vector3f(side).mul(wdt);
					v(b, m, new Vector3f(p0).sub(sv), c, 0f);
					v(b, m, new Vector3f(p0), c, a);
					v(b, m, new Vector3f(p1), c, a);
					v(b, m, new Vector3f(p1).sub(sv), c, 0f);
					v(b, m, new Vector3f(p0), c, a);
					v(b, m, new Vector3f(p0).add(sv), c, 0f);
					v(b, m, new Vector3f(p1).add(sv), c, 0f);
					v(b, m, new Vector3f(p1), c, a);
				}
			}
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		// 6) the eclipse: long slow light rays, a wide glow, the corona and flame rays, then the black sun
		Vector3f sun = dir(sunAz, Math.toRadians(30));
		Vector3f[] suw = basis(sun);
		b = tris();
		for (int i = 0; i < 18; i++) {   // god rays, turning very slowly
			double a = Math.PI * 2 * i / 18 + time * 0.01;
			float len = 60f + 25f * (0.5f + 0.5f * Mth.sin(time * 0.3f + i * 1.9f));
			Vector3f b0 = point(sun, suw, 12f, 1f, a - 0.05), b1 = point(sun, suw, 12f, 1f, a + 0.05);
			v(b, m, b0, accent, 0.22f); v(b, m, b1, accent, 0.22f); v(b, m, point(sun, suw, len, 1f, a), accent, 0f);
		}
		disc(b, m, sun, 48f, 1f, 0f, mixRgb(accent, 0xFF4020, 0.5f), 0.35f, 0x200000, 0f, 48);   // wide glow
		disc(b, m, sun, 22f, 1f, 0f, mixRgb(accent, 0xFFFFFF, 0.35f), 0.9f, accent, 0f, 48);        // hot corona
		for (int i = 0; i < 40; i++) {   // flickering flame rays
			double a = Math.PI * 2 * i / 40 + 0.03 * Math.sin(time * 0.5 + i);
			float len = 18f + 9f * (0.5f + 0.5f * Mth.sin(time * 2.3f + i * 2.1f)) + (i % 3 == 0 ? 7f : 0f);
			Vector3f base0 = point(sun, suw, 11f, 1f, a - 0.06), base1 = point(sun, suw, 11f, 1f, a + 0.06);
			v(b, m, base0, mixRgb(accent, 0xFFFFFF, 0.4f), 0.7f); v(b, m, base1, mixRgb(accent, 0xFFFFFF, 0.4f), 0.7f);
			v(b, m, point(sun, suw, len, 1f, a), 0xFF2000, 0f);
		}
		band(b, m, sun, 11.2f, 12.8f, 1f, 0, 0xFFF4D0, 1f, 0f, 64, false);   // blazing rim
		// 7) the Monarchs' seal: a gold rune ring turning slowly around the eclipse, ticks turning the other way
		float spin = time * 0.05f;
		band(b, m, sun, 27f, 27.7f, 1f, spin, accent, 0.75f, 0.75f, 96, false);
		band(b, m, sun, 31.5f, 32f, 1f, spin, accent, 0.5f, 0.5f, 96, false);
		for (int i = 0; i < 24; i++) {   // rune ticks between the rings
			double a = Math.PI * 2 * i / 24 - spin * 1.6;
			float out = i % 4 == 0 ? 33.5f : 31.3f;
			Vector3f p0 = point(sun, suw, 27.8f, 1f, a - 0.02), p1 = point(sun, suw, 27.8f, 1f, a + 0.02), p2 = point(sun, suw, out, 1f, a);
			v(b, m, p0, accent, 0.8f); v(b, m, p1, accent, 0.8f); v(b, m, p2, accent, 0.8f);
		}
		for (int i = 0; i < 6; i++) {   // six diamonds on the outer ring
			double a = Math.PI * 2 * i / 6 + spin;
			Vector3f c = point(sun, suw, 31.75f, 1f, a);
			Vector3f t0 = point(sun, suw, 34f, 1f, a), t1 = point(sun, suw, 29.5f, 1f, a);
			Vector3f s0 = point(sun, suw, 31.75f, 1f, a - 0.05), s1 = point(sun, suw, 31.75f, 1f, a + 0.05);
			v(b, m, t0, 0xFFFFFF, 0.9f); v(b, m, s0, accent, 0.9f); v(b, m, s1, accent, 0.9f);
			v(b, m, t1, 0xFFFFFF, 0.9f); v(b, m, s0, accent, 0.9f); v(b, m, s1, accent, 0.9f);
		}
		BufferUploader.drawWithShader(b.buildOrThrow());
		RenderSystem.defaultBlendFunc();
		b = tris();
		disc(b, m, sun, 11.4f, 1f, 0f, 0x000000, 1f, 0x050003, 1f, 48);   // the black sun
		BufferUploader.drawWithShader(b.buildOrThrow());

		RenderSystem.disableBlend();
		RenderSystem.enableCull();
		RenderSystem.depthMask(true);
	}

	/** Jagged branching cracks, generated once. Each point: azimuth, elevation, width. */
	private static List<float[][]> makeCracks() {
		List<float[][]> list = new ArrayList<>();
		RandomSource r = RandomSource.create(777L);
		for (int k = 0; k < 6; k++) {
			double az = r.nextDouble() * Math.PI * 2, e = Math.toRadians(30 + r.nextDouble() * 45);
			double heading = r.nextDouble() * Math.PI * 2;
			int n = 9 + r.nextInt(6);
			float[][] pts = new float[n][];
			for (int i = 0; i < n; i++) {
				pts[i] = new float[]{(float) az, (float) e, 0.9f * (1f - i / (float) n) + 0.2f};
				heading += (r.nextDouble() - 0.5) * 1.4;
				az += Math.cos(heading) * 0.07 / Math.max(0.3, Math.cos(e));
				e = Mth.clamp((float) (e + Math.sin(heading) * 0.06), 0.15f, 1.45f);
			}
			list.add(pts);
			// a branch from the middle
			int from = n / 2;
			double baz = pts[from][0], be = pts[from][1], bh = heading + 1.2;
			float[][] br = new float[5][];
			for (int i = 0; i < 5; i++) {
				br[i] = new float[]{(float) baz, (float) be, 0.45f * (1f - i / 5f) + 0.12f};
				bh += (r.nextDouble() - 0.5) * 1.2;
				baz += Math.cos(bh) * 0.06;
				be = Mth.clamp((float) (be + Math.sin(bh) * 0.05), 0.15f, 1.45f);
			}
			list.add(br);
		}
		return list;
	}

	/** Embers drifting up around the player (called every client tick). */
	public static void tickEmbers(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.dimension() != Monarchs.REALM) return;
		RandomSource r = mc.level.random;
		for (int i = 0; i < 3; i++) {
			double x = mc.player.getX() + (r.nextDouble() - 0.5) * 28, y = mc.player.getY() + (r.nextDouble() - 0.3) * 14,
					z = mc.player.getZ() + (r.nextDouble() - 0.5) * 28;
			mc.level.addParticle(r.nextInt(4) == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME, x, y, z,
					(r.nextDouble() - 0.5) * 0.01, 0.02 + r.nextDouble() * 0.03, (r.nextDouble() - 0.5) * 0.01);
		}
	}
}

package com.ascend.client;

import com.ascend.Abyss;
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
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The sky of The Abyss: a dark dome, a river of stars with nebula clouds, a huge ringed planet on the horizon,
 * a pale moon and shooting stars everywhere. On top of that each biome has its own sky (2.19), blended smoothly
 * as you walk from one to the next:
 * <ul>
 *   <li>Crystal Expanse - a rose and white sky with a great prismatic halo and drifting crystal glints</li>
 *   <li>Aurora Tundra - the five great curtains of aurora (only here now)</li>
 *   <li>Neon Fungal Forest - cyan and magenta spore lights rising from a glowing horizon</li>
 *   <li>Void Scar - a darker sky, dimmer stars and a huge glowing rift torn across it</li>
 * </ul>
 */
public final class AbyssSky {
	private AbyssSky() {}

	private static final float R = 100f;
	private static float[][] stars;
	private static float[][] nebula;
	private static float[][] motes, glints;
	private static float[][] rift;

	// biome blend weights: crystal, aurora, fungal, void
	private static final float[] W = {0, 1, 0, 0};
	private static long lastNanos;
	private static final String[] BIOMES = {"crystal_expanse", "aurora_tundra", "neon_fungal_forest", "void_scar"};
	private static final int[] DOME = {0x6a3a58, 0x1c2a4a, 0x0c2a34, 0x180a26};
	private static final int[][] NEB = {{0xff9ac8, 0xffffff, 0x9ae8ff}, {0x2ad8c8, 0x7a4ad8, 0x3cff9e}, {0x20e0ff, 0xff40c8, 0x40ffb0}, {0x7a3aff, 0x3a0a8a, 0xd04aff}};

	private static void updateWeights() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		int cur = -1;
		if (mc.level != null && mc.player != null) {
			var key = mc.level.getBiome(mc.player.blockPosition()).unwrapKey();
			if (key.isPresent()) {
				String path = com.ascend.Abyss.base(key.get().location().getPath()); // 2.31 variants use their parent's sky
				for (int i = 0; i < 4; i++) if (BIOMES[i].equals(path)) cur = i;
			}
		}
		long now = System.nanoTime();
		float dt = lastNanos == 0 ? 1f : Math.min(1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		if (cur < 0) return; // underground (Neon Caverns) keeps the last sky
		float k = Math.min(1f, dt * 0.6f); // a few seconds to fade across a biome border
		for (int i = 0; i < 4; i++) W[i] += ((i == cur ? 1f : 0f) - W[i]) * k;
	}

	private static int blend(int[] cols) {
		float r = 0, g = 0, bl = 0, sum = 0;
		for (int i = 0; i < 4; i++) {
			r += ((cols[i] >> 16) & 0xFF) * W[i];
			g += ((cols[i] >> 8) & 0xFF) * W[i];
			bl += (cols[i] & 0xFF) * W[i];
			sum += W[i];
		}
		if (sum < 1e-3f) return cols[1];
		return ((int) (r / sum) << 16) | ((int) (g / sum) << 8) | (int) (bl / sum);
	}

	public static void register() {
		DimensionRenderingRegistry.registerSkyRenderer(Abyss.ABYSS, AbyssSky::render);
		DimensionRenderingRegistry.registerCloudRenderer(Abyss.ABYSS, ctx -> { });
		DimensionRenderingRegistry.registerWeatherRenderer(Abyss.ABYSS, ctx -> { });
	}

	// ---------------------------------------------------------------- helpers

	private static Vector3f dir(double az, double el) {
		double c = Math.cos(el);
		return new Vector3f((float) (c * Math.sin(az)) * R, (float) Math.sin(el) * R, (float) (c * Math.cos(az)) * R);
	}

	private static void v(BufferBuilder b, Matrix4f m, Vector3f p, int rgb, float a) {
		b.addVertex(m, p.x, p.y, p.z).setColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, a);
	}

	private static int mixRgb(int a, int b, float t) {
		int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
		int g = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
		int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
		return (r << 16) | (g << 8) | bl;
	}

	private static Vector3f[] basis(Vector3f center) {
		Vector3f n = new Vector3f(center).normalize();
		Vector3f u = new Vector3f(n).cross(0, 1, 0);
		if (u.lengthSquared() < 1e-4f) u.set(1, 0, 0);
		u.normalize();
		Vector3f w = new Vector3f(n).cross(u).normalize();
		return new Vector3f[]{u, w};
	}

	private static Vector3f rot(Vector3f c, Vector3f[] uw, float r, float squash, double t, double tilt) {
		double x = Math.cos(t) * r, y = Math.sin(t) * r * squash;
		double xr = x * Math.cos(tilt) - y * Math.sin(tilt), yr = x * Math.sin(tilt) + y * Math.cos(tilt);
		return new Vector3f(c).add(new Vector3f(uw[0]).mul((float) xr)).add(new Vector3f(uw[1]).mul((float) yr));
	}

	/** A soft disc (triangles): colour `in` at the centre fading to `out` at the rim. */
	private static void disc(BufferBuilder b, Matrix4f m, Vector3f c, float radius, float squash, float tilt,
							 int in, float aIn, int out, float aOut, int seg) {
		Vector3f[] uw = basis(c);
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
			v(b, m, c, in, aIn);
			v(b, m, rot(c, uw, radius, squash, a0, tilt), out, aOut);
			v(b, m, rot(c, uw, radius, squash, a1, tilt), out, aOut);
		}
	}

	private static void band(BufferBuilder b, Matrix4f m, Vector3f c, float r0, float r1, float squash, double tilt, int col, float a0, float a1, int seg) {
		Vector3f[] uw = basis(c);
		for (int i = 0; i < seg; i++) {
			double t0 = Math.PI * 2 * i / seg, t1 = Math.PI * 2 * (i + 1) / seg;
			Vector3f p0 = rot(c, uw, r0, squash, t0, tilt), p1 = rot(c, uw, r0, squash, t1, tilt);
			Vector3f q0 = rot(c, uw, r1, squash, t0, tilt), q1 = rot(c, uw, r1, squash, t1, tilt);
			v(b, m, p0, col, a0); v(b, m, q0, col, a1); v(b, m, q1, col, a1);
			v(b, m, p0, col, a0); v(b, m, q1, col, a1); v(b, m, p1, col, a0);
		}
	}

	private static void quad(BufferBuilder b, Matrix4f m, Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, int c0, int c1, int c2, int c3,
							 float a0, float a1, float a2, float a3) {
		v(b, m, p0, c0, a0); v(b, m, p1, c1, a1); v(b, m, p2, c2, a2);
		v(b, m, p0, c0, a0); v(b, m, p2, c2, a2); v(b, m, p3, c3, a3);
	}

	private static BufferBuilder tris() {
		return Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
	}

	/** A point on the tilted great circle the star river follows. */
	private static Vector3f river(double s) {
		double x = Math.cos(s), y = 0, z = Math.sin(s);
		double tilt = Math.toRadians(62), yaw = Math.toRadians(35);
		double y2 = y * Math.cos(tilt) - z * Math.sin(tilt), z2 = y * Math.sin(tilt) + z * Math.cos(tilt);
		double x3 = x * Math.cos(yaw) + z2 * Math.sin(yaw), z3 = -x * Math.sin(yaw) + z2 * Math.cos(yaw);
		return new Vector3f((float) x3, (float) y2, (float) z3).mul(R);
	}

	private static void init() {
		if (stars != null) return;
		RandomSource r = RandomSource.create(5150L);
		stars = new float[2700][];
		for (int i = 0; i < 1500; i++) { // dense river of stars
			Vector3f p = river(r.nextDouble() * Math.PI * 2).add((float) r.nextGaussian() * 9, (float) r.nextGaussian() * 9, (float) r.nextGaussian() * 9);
			p.normalize(R);
			stars[i] = new float[]{p.x, p.y, p.z, 0.08f + r.nextFloat() * 0.18f, r.nextFloat() * 6.28f, r.nextFloat() > 0.2f ? 0 : 1};
		}
		for (int i = 1500; i < stars.length; i++) {
			Vector3f p = dir(r.nextDouble() * Math.PI * 2, Math.asin(r.nextDouble() * 1.05 - 0.05));
			stars[i] = new float[]{p.x, p.y, p.z, 0.1f + r.nextFloat() * 0.25f, r.nextFloat() * 6.28f, 0};
		}
		RandomSource n = RandomSource.create(77L);
		nebula = new float[44][];
		for (int i = 0; i < nebula.length; i++) {
			Vector3f p = river(n.nextDouble() * Math.PI * 2);
			nebula[i] = new float[]{p.x, p.y, p.z, 10 + n.nextFloat() * 14, 0.5f + n.nextFloat() * 0.4f, n.nextFloat() * 3, 0.12f + n.nextFloat() * 0.08f, i % 3};
		}
		RandomSource q = RandomSource.create(9001L);
		motes = new float[260][]; // fungal spore lights: azimuth, start elevation, speed, size, phase, colour
		for (int i = 0; i < motes.length; i++)
			motes[i] = new float[]{q.nextFloat() * 6.283f, q.nextFloat(), 0.01f + q.nextFloat() * 0.02f, 0.4f + q.nextFloat() * 0.6f, q.nextFloat() * 6.28f, q.nextInt(3)};
		glints = new float[90][]; // crystal glints: azimuth, elevation, drift, size, phase, colour
		for (int i = 0; i < glints.length; i++)
			glints[i] = new float[]{q.nextFloat() * 6.283f, (float) Math.toRadians(8 + q.nextFloat() * 70), (q.nextFloat() - 0.5f) * 0.01f, 0.6f + q.nextFloat() * 1.4f, q.nextFloat() * 6.28f, q.nextInt(3)};
		// the Void Scar's rift: a jagged line across the sky, as (azimuth, elevation, half-width) points
		rift = new float[34][];
		double az = Math.toRadians(200), e = Math.toRadians(12);
		for (int i = 0; i < rift.length; i++) {
			float f = i / (float) (rift.length - 1);
			double w = Math.toRadians(0.6 + 5.5 * Math.pow(Math.sin(Math.PI * f), 1.4));
			rift[i] = new float[]{(float) az, (float) e, (float) w};
			az += Math.toRadians(3.2 + q.nextFloat() * 2.4);
			e += Math.toRadians(1.9 + (q.nextFloat() - 0.35f) * 3.4);
		}
	}

	// ---------------------------------------------------------------- the sky

	static void render(WorldRenderContext ctx) {
		init();
		updateWeights();
		float wCrystal = W[0], wAurora = W[1], wFungal = W[2], wVoid = W[3];
		PoseStack pose = new PoseStack();
		pose.mulPose(ctx.positionMatrix());
		Matrix4f m = pose.last().pose();
		float time = (System.nanoTime() / 1_000_000_000f) % 100000f;

		RenderSystem.depthMask(false);
		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		float[] fc = RenderSystem.getShaderFogColor();
		int fog = ((int) (fc[0] * 255) << 16) | ((int) (fc[1] * 255) << 8) | (int) (fc[2] * 255);

		// 1) dome: the horizon takes the live fog colour, then deep teal-blue, then black space overhead
		BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		int tint = blend(DOME);
		int[] col = {fog, mixRgb(fog, tint, 0.5f), mixRgb(tint, 0x0a0a20, 0.35f), mixRgb(tint, 0x06061a, 0.6f), 0x080818, 0x04040c};
		if (wVoid > 0.01f) for (int i = 2; i < 6; i++) col[i] = mixRgb(col[i], 0x020006, wVoid * 0.5f);
		double[] el = {Math.toRadians(-20), 0, Math.toRadians(10), Math.toRadians(25), Math.toRadians(45), Math.toRadians(70), Math.toRadians(90)};
		for (int ring = 0; ring < 6; ring++) {
			int c0 = col[ring], c1 = col[Math.min(5, ring + 1)];
			for (int i = 0; i < 32; i++) {
				double a0 = Math.PI * 2 * i / 32, a1 = Math.PI * 2 * (i + 1) / 32;
				v(b, m, dir(a0, el[ring]), c0, 1f);
				v(b, m, dir(a1, el[ring]), c0, 1f);
				v(b, m, dir(a1, el[ring + 1]), c1, 1f);
				v(b, m, dir(a0, el[ring + 1]), c1, 1f);
			}
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE); // additive light
		// 2) nebula clouds along the star river
		b = tris();
		int[] nebCol = new int[3];
		for (int k = 0; k < 3; k++) nebCol[k] = blend(new int[]{NEB[0][k], NEB[1][k], NEB[2][k], NEB[3][k]});
		for (float[] n : nebula) {
			if (n[1] < -10) continue;
			float pulse = 0.85f + 0.15f * Mth.sin(time * 0.15f + n[5]);
			int c = nebCol[(int) n[7]];
			disc(b, m, new Vector3f(n[0], n[1], n[2]), n[3], n[4], n[5], c, n[6] * pulse, c, 0f, 16);
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		// 3) stars
		b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		for (float[] s : stars) {
			if (s[1] < -5) continue;
			Vector3f c = new Vector3f(s[0], s[1], s[2]);
			Vector3f[] uw = basis(c);
			Vector3f u = uw[0].mul(s[3]), w = uw[1].mul(s[3]);
			float a = (0.5f + 0.35f * Mth.sin(time * 1.3f + s[4])) * (1f - 0.55f * wVoid);
			int sc = s[5] > 0 ? 0xBFE8FF : 0xFFFFFF;
			v(b, m, new Vector3f(c).sub(u).sub(w), sc, a);
			v(b, m, new Vector3f(c).add(u).sub(w), sc, a);
			v(b, m, new Vector3f(c).add(u).add(w), sc, a);
			v(b, m, new Vector3f(c).sub(u).add(w), sc, a);
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		// 4) a huge ringed planet low over the horizon, and a pale moon
		Vector3f planet = dir(Math.toRadians(300), Math.toRadians(14));
		b = tris();
		disc(b, m, planet, 36f, 1f, 0f, 0x2a8ab0, 0.30f, 0x0a2030, 0f, 48);
		Vector3f moon = dir(Math.toRadians(150), Math.toRadians(58));
		disc(b, m, moon, 12f, 1f, 0f, 0xb8a0ff, 0.25f, 0x1a1030, 0f, 24);
		BufferUploader.drawWithShader(b.buildOrThrow());
		RenderSystem.defaultBlendFunc();
		b = tris();
		disc(b, m, planet, 28f, 1f, 0f, 0x1e5a7a, 1f, 0x081a2c, 1f, 48);
		disc(b, m, moon, 7f, 1f, 0f, 0xe6dcff, 1f, 0xa898d8, 1f, 24);
		BufferUploader.drawWithShader(b.buildOrThrow());
		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		b = tris();
		Vector3f[] puw = basis(planet);
		disc(b, m, new Vector3f(planet).add(new Vector3f(puw[0]).mul(9)).add(new Vector3f(puw[1]).mul(10)), 18f, 0.8f, 0.6f, 0x3ae0d0, 0.35f, 0x3ae0d0, 0f, 32);
		band(b, m, planet, 34f, 46f, 0.22f, 0.3, 0x9ad8ff, 0.32f, 0.04f, 64);

		// 5) Aurora Tundra: five great curtains with moving rays, bright along the bottom edge
		if (wAurora > 0.01f) {
			auroraK = wAurora;
			curtain(b, m, time, 20, 170, 18, 38, 0x3CFF9E, 0x7A4CFF, 0.0f);
			curtain(b, m, time, 140, 150, 24, 34, 0x30E8FF, 0x5A3CFF, 1.7f);
			curtain(b, m, time, 250, 160, 20, 40, 0x50FFB0, 0xD050FF, 3.1f);
			curtain(b, m, time, 330, 120, 35, 30, 0xFF5AD8, 0x6A2CFF, 4.4f);
			curtain(b, m, time, 80, 100, 48, 26, 0x9CFF6A, 0x3AC8FF, 5.6f);
		}
		// Crystal Expanse: a great prismatic halo high in the sky, and drifting crystal glints
		if (wCrystal > 0.01f) {
			Vector3f sun = dir(Math.toRadians(40), Math.toRadians(62));
			int[] rainbow = {0xff6ab0, 0xffb070, 0xfff08a, 0x8affb0, 0x8ad8ff, 0xc08aff};
			for (int k = 0; k < rainbow.length; k++)
				band(b, m, sun, 22f + k * 1.6f, 23.8f + k * 1.6f, 1f, 0, rainbow[k], 0.34f * wCrystal, 0.34f * wCrystal, 72);
			disc(b, m, sun, 9f, 1f, 0f, 0xffffff, 0.55f * wCrystal, 0xffc8e0, 0f, 32);
			disc(b, m, sun, 40f, 1f, 0f, 0xff9ac8, 0.16f * wCrystal, 0xff9ac8, 0f, 48); // rosy glow around the halo
			for (float[] g : glints) {
				double gaz = g[0] + time * g[2];
				Vector3f c = dir(gaz, g[1]);
				float tw = Math.max(0, Mth.sin(time * 1.7f + g[4]));
				int gc = g[5] == 0 ? 0xffffff : g[5] == 1 ? 0xffb8dc : 0x9ae8ff;
				float sz = g[3] * (0.6f + 0.6f * tw);
				Vector3f[] uw = basis(c);
				Vector3f u = new Vector3f(uw[0]).mul(sz), w2 = new Vector3f(uw[1]).mul(sz * 1.8f);
				float a = 0.8f * tw * wCrystal;
				v(b, m, new Vector3f(c).add(w2), gc, a); v(b, m, new Vector3f(c).add(u), gc, a); v(b, m, new Vector3f(c).sub(w2), gc, a);
				v(b, m, new Vector3f(c).add(w2), gc, a); v(b, m, new Vector3f(c).sub(w2), gc, a); v(b, m, new Vector3f(c).sub(u), gc, a);
			}
		}
		// Neon Fungal Forest: a glowing horizon and spore lights drifting up into the sky
		if (wFungal > 0.01f) {
			for (int i = 0; i < 96; i++) { // the glow drifts slowly between cyan and magenta around the horizon
				double a0 = Math.PI * 2 * i / 96, a1 = Math.PI * 2 * (i + 1) / 96;
				int h0 = mixRgb(0x20e0ff, 0xff40c8, 0.5f + 0.5f * Mth.sin((float) a0 * 3 + time * 0.1f));
				int h1 = mixRgb(0x20e0ff, 0xff40c8, 0.5f + 0.5f * Mth.sin((float) a1 * 3 + time * 0.1f));
				quad(b, m, dir(a0, 0), dir(a1, 0), dir(a1, Math.toRadians(16)), dir(a0, Math.toRadians(16)), h0, h1, h1, h0,
						0.3f * wFungal, 0.3f * wFungal, 0, 0);
			}
			int[] mc = {0x40f0ff, 0xff50d0, 0x80ffb0};
			for (float[] q : motes) {
				float rise = (q[1] + time * q[2]) % 1f;
				double mel = Math.toRadians(-2 + rise * 70);
				Vector3f c = dir(q[0] + 0.05 * Mth.sin(time * 0.3f + q[4]), mel);
				float a = wFungal * 0.9f * Mth.sin((float) Math.PI * rise) * (0.6f + 0.4f * Mth.sin(time * 2f + q[4]));
				Vector3f[] uw = basis(c);
				Vector3f u = new Vector3f(uw[0]).mul(q[3]), w2 = new Vector3f(uw[1]).mul(q[3]);
				int cc = mc[(int) q[5]];
				v(b, m, new Vector3f(c).sub(u).sub(w2), cc, a); v(b, m, new Vector3f(c).add(u).sub(w2), cc, a); v(b, m, new Vector3f(c).add(u).add(w2), cc, a);
				v(b, m, new Vector3f(c).sub(u).sub(w2), cc, a); v(b, m, new Vector3f(c).add(u).add(w2), cc, a); v(b, m, new Vector3f(c).sub(u).add(w2), cc, a);
			}
		}
		// Void Scar: the rift's glowing edges (its black core is drawn below, with normal blending)
		if (wVoid > 0.01f) {
			float pulse = 0.75f + 0.25f * Mth.sin(time * 0.8f);
			for (int i = 1; i < rift.length; i++) {
				float[] p0 = rift[i - 1], p1 = rift[i];
				for (int side = -1; side <= 1; side += 2) {
					double g0 = p0[2] * 2.4, g1 = p1[2] * 2.4;
					quad(b, m, dir(p0[0], p0[1]), dir(p1[0], p1[1]), dir(p1[0], p1[1] + side * g1), dir(p0[0], p0[1] + side * g0),
							0xc060ff, 0xc060ff, 0x5a1aff, 0x5a1aff, 0.7f * wVoid * pulse, 0.7f * wVoid * pulse, 0, 0);
				}
			}
		}

		// 6) a shooting star every few seconds
		int slot = (int) (time / 5f);
		float p = (time % 5f) / 0.9f;
		if (p < 1f) {
			RandomSource r = RandomSource.create(slot * 31L + 7L);
			double az = r.nextDouble() * Math.PI * 2, e = Math.toRadians(30 + r.nextDouble() * 40);
			double daz = (r.nextBoolean() ? 1 : -1) * Math.toRadians(35), de = -Math.toRadians(18);
			double hAz = az + daz * p, hEl = e + de * p;
			double tAz = az + daz * Math.max(0, p - 0.35f), tEl = e + de * Math.max(0, p - 0.35f);
			Vector3f head = dir(hAz, hEl), tail = dir(tAz, tEl);
			Vector3f side = new Vector3f(head).sub(tail).cross(new Vector3f(head).normalize()).normalize().mul(0.25f);
			float fade = Mth.sin((float) Math.PI * p);
			v(b, m, new Vector3f(head).add(side), 0xFFFFFF, fade);
			v(b, m, new Vector3f(head).sub(side), 0xFFFFFF, fade);
			v(b, m, tail, 0x9ad8ff, 0f);
		}
		BufferUploader.drawWithShader(b.buildOrThrow());

		RenderSystem.defaultBlendFunc();
		if (wVoid > 0.01f) { // the rift's dark core: a tear into nothing
			b = tris();
			for (int i = 1; i < rift.length; i++) {
				float[] p0 = rift[i - 1], p1 = rift[i];
				quad(b, m, dir(p0[0], p0[1] - p0[2]), dir(p1[0], p1[1] - p1[2]), dir(p1[0], p1[1] + p1[2]), dir(p0[0], p0[1] + p0[2]),
						0x05000c, 0x05000c, 0x05000c, 0x05000c, wVoid, wVoid, wVoid, wVoid);
				quad(b, m, dir(p0[0], p0[1] - p0[2] * 0.25), dir(p1[0], p1[1] - p1[2] * 0.25), dir(p1[0], p1[1] + p1[2] * 0.25), dir(p0[0], p0[1] + p0[2] * 0.25),
						0x2a0050, 0x2a0050, 0x2a0050, 0x2a0050, 0.6f * wVoid, 0.6f * wVoid, 0.6f * wVoid, 0.6f * wVoid);
			}
			BufferUploader.drawWithShader(b.buildOrThrow());
		}
		RenderSystem.disableBlend();
		RenderSystem.enableCull();
		RenderSystem.depthMask(true);
	}

	private static float auroraK = 1f;

	private static void curtain(BufferBuilder b, Matrix4f m, float t, double centerDeg, double spanDeg, double baseDeg, double heightDeg,
								int low, int high, float ph) {
		double c = Math.toRadians(centerDeg), span = Math.toRadians(spanDeg), base = Math.toRadians(baseDeg), h = Math.toRadians(heightDeg);
		int n = 96;
		double pAz = 0, pB = 0;
		float pA = 0;
		for (int i = 0; i <= n; i++) {
			float f = i / (float) n;
			double az = c - span / 2 + span * f + 0.12 * Math.sin(t * 0.25 + f * 7 + ph);
			double b0 = base + 0.06 * Math.sin(f * 5 + t * 0.3 + ph);
			float edge = (float) Math.pow(Math.max(0, Math.sin(Math.PI * f)), 0.7);
			float rays = 0.55f + 0.45f * Mth.sin(f * 60 + t * 1.5f + ph) * Mth.sin(f * 23 - t * 0.7f);
			float a = edge * rays * 0.85f * auroraK;
			if (i > 0) {
				double m0 = pB + h * 0.45, m1 = b0 + h * 0.45;
				quad(b, m, dir(pAz, pB - 0.02), dir(az, b0 - 0.02), dir(az, b0), dir(pAz, pB), low, low, low, low, 0, 0, a, pA);
				quad(b, m, dir(pAz, pB), dir(az, b0), dir(az, m1), dir(pAz, m0), low, low, low, low, pA, a, a * 0.6f, pA * 0.6f);
				quad(b, m, dir(pAz, m0), dir(az, m1), dir(az, b0 + h), dir(pAz, pB + h), low, low, high, high, pA * 0.6f, a * 0.6f, 0, 0);
			}
			pAz = az;
			pB = b0;
			pA = a;
		}
	}
}

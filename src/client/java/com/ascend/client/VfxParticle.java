package com.ascend.client;

import com.ascend.Vfx;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 2.25: draws Vfx effects as glowing textured shapes (two passes: a soft coloured glow and a bright core).
 * Sprites (textures/particle): vfx_slash, vfx_ring, vfx_flare, vfx_beam, vfx_spark.
 */
public class VfxParticle extends TextureSheetParticle {
	private final Vfx.Options o;
	private final SpriteSet sprites;
	private final Vec3 dir;
	private final float r, g, b;
	private final long seed;

	VfxParticle(ClientLevel level, double x, double y, double z, Vfx.Options o, SpriteSet sprites) {
		super(level, x, y, z);
		this.o = o;
		this.sprites = sprites;
		this.dir = new Vec3(o.dx(), o.dy(), o.dz());
		this.r = ((o.color() >> 16) & 0xFF) / 255f;
		this.g = ((o.color() >> 8) & 0xFF) / 255f;
		this.b = (o.color() & 0xFF) / 255f;
		this.seed = level.random.nextLong();
		this.hasPhysics = false;
		this.gravity = 0;
		this.friction = 1f;
		this.xd = this.yd = this.zd = 0;
		int life = o.life() > 0 ? o.life() : switch (o.kind()) {
			case Vfx.SLASH -> 7;
			case Vfx.WAVE -> 12;
			case Vfx.FLARE -> 6;
			case Vfx.BEAM -> 8;
			case Vfx.STREAK -> 8;
			case Vfx.WARN -> 30;
			case Vfx.ORB -> 20;
			default -> 10;
		};
		setLifetime(life);
		if (o.kind() == Vfx.STREAK || o.kind() == Vfx.ORB) {
			this.xd = o.dx();
			this.yd = o.dy();
			this.zd = o.dz();
		}
		int idx = switch (o.kind()) {
			case Vfx.SLASH -> 0;
			case Vfx.WAVE, Vfx.WARN, Vfx.RING -> 1;
			case Vfx.FLARE, Vfx.ORB -> 2;
			case Vfx.BEAM, Vfx.PILLAR -> 3;
			default -> 4;
		};
		setSprite(sprites.get(idx, 4));
	}

	@Override
	public void tick() {
		xo = x;
		yo = y;
		zo = z;
		if (age++ >= lifetime) {
			remove();
			return;
		}
		if (o.kind() == Vfx.STREAK) {
			x += xd;
			y += yd;
			z += zd;
			xd *= 0.82;
			yd *= 0.82;
			zd *= 0.82;
		} else if (o.kind() == Vfx.ORB) {
			x += xd;
			y += yd;
			z += zd;
			if (age % 2 == 0) // a short trail behind the orb
				level.addParticle(new Vfx.Options(Vfx.STREAK, o.color(), o.size() * 1.2f, (float) (-xd * 0.15), (float) (-yd * 0.15), (float) (-zd * 0.15), 5, 0), x, y, z, 0, 0, 0);
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	protected int getLightColor(float partialTick) {
		return 0xF000F0;
	}

	// ---------------------------------------------------------------- drawing

	private static float easeOut(float t) {
		return 1 - (1 - t) * (1 - t);
	}

	@Override
	public void render(VertexConsumer vc, Camera camera, float pt) {
		float t = Mth.clamp((age + pt) / lifetime, 0f, 1f);
		Vec3 cam = camera.getPosition();
		Vec3 pos = new Vec3(Mth.lerp(pt, xo, x), Mth.lerp(pt, yo, y), Mth.lerp(pt, zo, z));
		switch (o.kind()) {
			case Vfx.SLASH -> slash(vc, cam, pos, t);
			case Vfx.WAVE -> ground(vc, cam, pos, o.size() * (0.15f + 0.85f * easeOut(t)), (1 - t), 1f);
			case Vfx.RING -> ground(vc, cam, pos, o.size(), Math.min(1f, (age + pt) / 2f) * (1 - t * t), 1f);
			case Vfx.WARN -> {
				float pulse = 0.6f + 0.4f * Mth.sin((age + pt) * 0.5f);
				float grow = Math.min(1f, (age + pt) / 5f);
				ground(vc, cam, pos, o.size() * grow, pulse * (t > 0.85f ? (1 - t) / 0.15f : 1f), 1f);
			}
			case Vfx.FLARE -> billboard(vc, camera, pos, o.size() * (0.5f + 0.9f * easeOut(t)), 1 - t * t, (age + pt) * 0.12f);
			case Vfx.ORB -> {
				billboard(vc, camera, pos, o.size() * (0.9f + 0.15f * Mth.sin((age + pt) * 0.8f)), t > 0.85f ? (1 - t) / 0.15f : 1f, (age + pt) * 0.2f);
			}
			case Vfx.BEAM -> {
				float w = o.size() * (1 - t * 0.7f);
				if (o.extra() > 0.5f) bolt(vc, cam, pos, pos.add(dir), w, 1 - t);
				else ribbon(vc, cam, pos, pos.add(dir), w, 1 - t);
			}
			case Vfx.PILLAR -> {
				float w = o.size() * (t < 0.2f ? t / 0.2f : 1f - (t - 0.2f) * 0.6f);
				ribbon(vc, cam, pos, pos.add(0, o.dy() * easeOut(Math.min(1, t * 3)), 0), w, 1 - t);
			}
			default -> { // STREAK: a short line pointing the way it flies
				Vec3 v = new Vec3(xd, yd, zd);
				if (v.lengthSqr() < 1e-6) return;
				Vec3 tail = pos.subtract(v.normalize().scale(o.size() * (1 - t)));
				ribbon(vc, cam, tail, pos, 0.08f, 1 - t);
			}
		}
	}

	/** Two passes: a wide soft glow in the effect colour, then a thin near-white core. */
	private void quad(VertexConsumer vc, Vec3 cam, Vec3 a, Vec3 b2, Vec3 c, Vec3 d, float alpha, boolean core) {
		TextureAtlasSprite s = sprite;
		float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV1();
		float cr = core ? 0.75f + r * 0.25f : r, cg = core ? 0.75f + g * 0.25f : g, cb = core ? 0.75f + b * 0.25f : b;
		float ca = Mth.clamp(alpha * (core ? 1f : 0.85f), 0, 1);
		vertex(vc, cam, a, u0, v1, cr, cg, cb, ca);
		vertex(vc, cam, b2, u1, v1, cr, cg, cb, ca);
		vertex(vc, cam, c, u1, v0, cr, cg, cb, ca);
		vertex(vc, cam, d, u0, v0, cr, cg, cb, ca);
		// back face
		vertex(vc, cam, d, u0, v0, cr, cg, cb, ca);
		vertex(vc, cam, c, u1, v0, cr, cg, cb, ca);
		vertex(vc, cam, b2, u1, v1, cr, cg, cb, ca);
		vertex(vc, cam, a, u0, v1, cr, cg, cb, ca);
	}

	private static void vertex(VertexConsumer vc, Vec3 cam, Vec3 p, float u, float v, float r, float g, float b, float a) {
		vc.addVertex((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).setUv(u, v).setColor(r, g, b, a).setLight(0xF000F0);
	}

	private void slash(VertexConsumer vc, Vec3 cam, Vec3 center, float t) {
		Vec3 f = dir.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : dir.normalize();
		Vec3 worldUp = Math.abs(f.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		Vec3 right = f.cross(worldUp).normalize();
		Vec3 up = right.cross(f).normalize();
		double tilt = o.extra();
		Vec3 side = right.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
		// the blade sweeps through the arc as it plays: from the swordsman's right to his left (a forehand cut,
		// like the arm in the skill poses); tilt + PI on the server gives a backhand (left to right), and with
		// tilt = PI/2 it chops from top to bottom
		double sweep = Math.toRadians(40 - 70 * easeOut(t));
		Vec3 sf = f.scale(Math.cos(sweep)).add(side.scale(Math.sin(sweep)));
		Vec3 ss = side.scale(Math.cos(sweep)).subtract(f.scale(Math.sin(sweep)));
		float R = o.size() * (0.85f + 0.3f * easeOut(t));
		float alpha = t < 0.35f ? 1f : 1f - (t - 0.35f) / 0.65f;
		for (int pass = 0; pass < 2; pass++) {
			float k = pass == 0 ? 1.1f : 0.95f;
			Vec3 a = center.add(ss.scale(-R * k)).add(sf.scale(-0.2 * R * k));
			Vec3 b2 = center.add(ss.scale(R * k)).add(sf.scale(-0.2 * R * k));
			Vec3 c = center.add(ss.scale(R * k)).add(sf.scale(R * k));
			Vec3 d = center.add(ss.scale(-R * k)).add(sf.scale(R * k));
			quad(vc, cam, a, b2, c, d, alpha, pass == 1);
		}
	}

	private void ground(VertexConsumer vc, Vec3 cam, Vec3 c, float radius, float alpha, float thickness) {
		if (radius <= 0.01f) return;
		for (int pass = 0; pass < 2; pass++) {
			float rr = radius * (pass == 0 ? 1.04f : 1f);
			quad(vc, cam, c.add(-rr, 0, rr), c.add(rr, 0, rr), c.add(rr, 0, -rr), c.add(-rr, 0, -rr), alpha, pass == 1);
		}
	}

	private void billboard(VertexConsumer vc, Camera camera, Vec3 c, float size, float alpha, float roll) {
		Quaternionf q = new Quaternionf(camera.rotation()).rotateZ(roll);
		Vector3f[] corners = {new Vector3f(-1, -1, 0), new Vector3f(1, -1, 0), new Vector3f(1, 1, 0), new Vector3f(-1, 1, 0)};
		for (int pass = 0; pass < 2; pass++) {
			float s = size * (pass == 0 ? 1.3f : 0.7f);
			Vec3[] w = new Vec3[4];
			for (int i = 0; i < 4; i++) {
				Vector3f v = new Vector3f(corners[i]).rotate(q).mul(s);
				w[i] = c.add(v.x, v.y, v.z);
			}
			quad(vc, camera.getPosition(), w[0], w[1], w[2], w[3], alpha, pass == 1);
		}
	}

	/** A flat strip from a to b that always turns its face to the camera. */
	private void ribbon(VertexConsumer vc, Vec3 cam, Vec3 a, Vec3 b2, float width, float alpha) {
		Vec3 axis = b2.subtract(a);
		if (axis.lengthSqr() < 1e-6) return;
		Vec3 view = a.add(b2).scale(0.5).subtract(cam);
		Vec3 side = axis.cross(view);
		if (side.lengthSqr() < 1e-6) side = axis.cross(new Vec3(0, 1, 0));
		side = side.normalize();
		for (int pass = 0; pass < 2; pass++) {
			double w = width * (pass == 0 ? 1.6 : 0.6) / 2;
			Vec3 s = side.scale(w);
			// the beam texture runs across the strip (u) and along it (v)
			quad(vc, cam, a.subtract(s), a.add(s), b2.add(s), b2.subtract(s), alpha, pass == 1);
		}
	}

	/** A zig-zag lightning bolt: a ribbon broken into jittered segments that re-roll every two ticks. */
	private void bolt(VertexConsumer vc, Vec3 cam, Vec3 a, Vec3 b2, float width, float alpha) {
		java.util.Random rnd = new java.util.Random(seed + age / 2);
		int n = Math.max(4, (int) (a.distanceTo(b2) * 1.5));
		Vec3 prev = a;
		double jitter = Math.min(0.8, a.distanceTo(b2) * 0.08);
		for (int i = 1; i <= n; i++) {
			Vec3 next = a.lerp(b2, (double) i / n);
			if (i < n) next = next.add((rnd.nextDouble() - 0.5) * jitter * 2, (rnd.nextDouble() - 0.5) * jitter * 2, (rnd.nextDouble() - 0.5) * jitter * 2);
			ribbon(vc, cam, prev, next, width, alpha);
			prev = next;
		}
	}

	public static void register() {
		ParticleFactoryRegistry.getInstance().register(Vfx.TYPE, sprites -> (ParticleProvider<Vfx.Options>)
				(options, level, x, y, z, dx, dy, dz) -> new VfxParticle(level, x, y, z, options, sprites));
	}
}

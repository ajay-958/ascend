package com.ascend.client;

import com.ascend.Anim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Anime fight poses. The server tells us "entity X plays animation Y"; while it runs, the entity's model
 * is bent into keyframed poses that blend in and out of its normal animation.
 */
public final class Poses {
	private Poses() {}

	private record Active(Anim anim, float start) {}

	private static final Map<Integer, Active> ACTIVE = new HashMap<>();

	/** Called when the server says an entity starts an animation. */
	public static void start(int entityId, Anim anim) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || anim == null) return;
		Entity e = mc.level.getEntity(entityId);
		if (e == null) return;
		ACTIVE.put(entityId, new Active(anim, e.tickCount + mc.getTimer().getGameTimeDeltaPartialTick(false)));
	}

	public static boolean active(LivingEntity e) {
		return ACTIVE.containsKey(e.getId());
	}

	public static void clear() {
		ACTIVE.clear();
	}

	/** The running animation and how far along it is (0..1), or null. */
	record Now(Anim anim, float t, float ticks, float weight) {}

	static Now now(LivingEntity e, float ageInTicks) {
		Active a = ACTIVE.get(e.getId());
		if (a == null) return null;
		float ticks = ageInTicks - a.start();
		float t = ticks / a.anim().ticks;
		if (t > 1f || ticks < -2f || !e.isAlive()) {
			if (t > 1.2f || ticks < -2f || !e.isAlive()) ACTIVE.remove(e.getId());
			return null;
		}
		t = Math.max(0f, t);
		// blend in fast, hold, blend out over the last 20%
		float w = t < 0.1f ? smooth(t / 0.1f) : t > 0.8f ? smooth((1f - t) / 0.2f) : 1f;
		return new Now(a.anim(), t, Math.max(0f, ticks), w);
	}

	static float smooth(float x) {
		x = Mth.clamp(x, 0f, 1f);
		return x * x * (3 - 2 * x);
	}

	/** 0 before `from`, 1 after `to`, smooth in between. */
	static float phase(float t, float from, float to) {
		return smooth((t - from) / (to - from));
	}

	static void rot(ModelPart p, float w, float x, float y, float z) {
		p.xRot = Mth.lerp(w, p.xRot, x);
		p.yRot = Mth.lerp(w, p.yRot, y);
		p.zRot = Mth.lerp(w, p.zRot, z);
	}

	static float mix(float a, float b, float f) {
		return a + (b - a) * f;
	}

	// ================================================================ humanoids (players, Ren, humanoid bosses)

	/** The limbs a humanoid-shaped model has (players, skeletons, zombies, illagers). */
	public static final class Rig {
		final ModelPart head, hat, body, rightArm, leftArm, rightLeg, leftLeg;

		public Rig(ModelPart head, ModelPart hat, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
			this.head = head;
			this.hat = hat;
			this.body = body;
			this.rightArm = rightArm;
			this.leftArm = leftArm;
			this.rightLeg = rightLeg;
			this.leftLeg = leftLeg;
		}
	}

	/** Returns true if a pose was applied. Call after the model's own setupAnim. */
	public static boolean humanoid(HumanoidModel<?> m, LivingEntity e, float ageInTicks) {
		if (!ACTIVE.containsKey(e.getId())) return false;
		return pose(new Rig(m.head, m.hat, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg), e, ageInTicks);
	}

	public static boolean pose(Rig m, LivingEntity e, float ageInTicks) {
		Now n = now(e, ageInTicks);
		if (n == null) return false;
		float t = n.t(), w = n.weight(), k = n.ticks();
		float headX = m.head.xRot; // where the player is looking, so aimed poses follow it
		float bodyY = 0f;

		switch (n.anim()) {
			case POWER_UP -> { // gather, then burst outward
				float b = phase(t, 0.25f, 0.4f);
				rot(m.body, w, mix(0.25f, -0.12f, b), 0, 0);
				rot(m.rightArm, w, mix(-0.9f, 0.15f, b), mix(-0.5f, 0, b), mix(-0.3f, 1.1f, b));
				rot(m.leftArm, w, mix(-0.9f, 0.15f, b), mix(0.5f, 0, b), mix(0.3f, -1.1f, b));
				rot(m.head, w, mix(0.35f, -0.55f, b), m.head.yRot, 0);
				rot(m.rightLeg, w, 0, 0, mix(0, 0.18f, b));
				rot(m.leftLeg, w, 0, 0, mix(0, -0.18f, b));
			}
			case AUTHORITY, SUMMON -> { // arms rise high and wide... (Authority then slams at 75%)
				float rise = phase(t, 0f, 0.6f);
				float slam = n.anim() == Anim.AUTHORITY ? phase(t, 0.75f, 0.82f) : 0f;
				float shake = Mth.sin(k * 2.2f) * 0.05f * (1 - slam);
				float armX = mix(mix(-0.4f, -2.8f, rise), -0.5f, slam) + shake;
				rot(m.rightArm, w, armX, 0, mix(0.55f, 0.1f, slam));
				rot(m.leftArm, w, armX, 0, mix(-0.55f, -0.1f, slam));
				rot(m.head, w, mix(-0.45f * rise, 0.25f, slam), m.head.yRot, 0);
				rot(m.body, w, mix(-0.12f * rise, 0.45f, slam), 0, 0);
			}
			case LUNGE -> { // wind back, then a wide horizontal cut while lunging
				float cut = phase(t, 0.15f, 0.45f);
				bodyY = mix(0.45f, -0.55f, cut);
				rot(m.body, w, 0.35f, bodyY, 0);
				rot(m.rightArm, w, mix(-2.3f, -0.9f, cut), mix(0.9f, -1.1f, cut), mix(0.6f, -0.2f, cut));
				rot(m.leftArm, w, 0.7f, 0, -0.35f);
				rot(m.rightLeg, w, 0.75f, 0, 0);
				rot(m.leftLeg, w, -0.75f, 0, 0);
			}
			case FLURRY -> { // rapid alternating strikes
				float s = k * 1.6f;
				bodyY = Mth.sin(k * 0.8f) * 0.35f;
				rot(m.body, w, 0.2f, bodyY, 0);
				rot(m.rightArm, w, -1.5f + Mth.sin(s) * 0.9f, Mth.cos(s) * 0.7f, 0.2f);
				rot(m.leftArm, w, -1.5f + Mth.sin(s + Mth.PI) * 0.9f, -Mth.cos(s) * 0.7f, -0.2f);
				rot(m.rightLeg, w, 0.4f, 0, 0);
				rot(m.leftLeg, w, -0.4f, 0, 0);
			}
			case OVERHEAD, SLAM -> { // both hands overhead, then a huge chop
				float chop = phase(t, 0.55f, 0.66f);
				float lift = phase(t, 0f, 0.45f);
				float armX = mix(mix(-0.6f, -3.0f, lift), -0.45f, chop);
				rot(m.rightArm, w, armX, mix(0, -0.35f, chop), mix(-0.15f, 0.05f, chop));
				rot(m.leftArm, w, armX, mix(0, 0.35f, chop), mix(0.15f, -0.05f, chop));
				rot(m.body, w, mix(-0.18f * lift, 0.5f, chop), 0, 0);
				rot(m.head, w, mix(-0.35f * lift, 0.3f, chop), m.head.yRot, 0);
				rot(m.rightLeg, w, mix(0, 0.45f, chop), 0, 0);
				rot(m.leftLeg, w, mix(0, -0.45f, chop), 0, 0);
			}
			case THRUST -> { // pull back, then a straight thrust where you are looking
				float go = phase(t, 0.2f, 0.4f);
				bodyY = mix(0.4f, -0.3f, go);
				rot(m.body, w, 0.1f, bodyY, 0);
				rot(m.rightArm, w, mix(-0.9f, -1.57f + headX, go), mix(0.4f, -0.1f, go), mix(0.4f, 0, go));
				rot(m.leftArm, w, 0.5f, 0, -0.3f);
			}
			case CAST_FORWARD, CAST -> { // both hands forward, channelling
				float tremble = Mth.sin(k * 3.1f) * 0.06f;
				rot(m.rightArm, w, -1.5f + headX + tremble, -0.3f, 0);
				rot(m.leftArm, w, -1.5f + headX - tremble, 0.3f, 0);
				rot(m.body, w, 0.08f, 0, 0);
			}
			case SKY_CAST -> { // raise a hand to the sky, then bring it down toward the target
				float point = phase(t, 0.82f, 0.9f);
				float tremble = Mth.sin(k * 2.5f) * 0.05f * (1 - point);
				rot(m.rightArm, w, mix(-3.0f, -1.3f + headX, point) + tremble, 0, mix(0.25f, 0, point));
				rot(m.leftArm, w, -0.3f, 0, -0.7f);
				rot(m.head, w, mix(-0.65f, headX, point), m.head.yRot, 0);
				rot(m.body, w, mix(-0.12f, 0.15f, point), 0, 0);
			}
			case CROUCH -> { // drop low, arms back: vanish
				rot(m.body, w, 0.5f, 0, 0);
				rot(m.rightArm, w, 0.6f, 0, 0.25f);
				rot(m.leftArm, w, 0.6f, 0, -0.25f);
				rot(m.head, w, 0.35f, m.head.yRot, 0);
			}
			case DASH -> { // ninja run: lean far forward, arms trailing
				rot(m.body, w, 0.6f, 0, 0);
				rot(m.rightArm, w, 1.1f, 0, 0.3f);
				rot(m.leftArm, w, 1.1f, 0, -0.3f);
				rot(m.rightLeg, w, -0.8f, 0, 0);
				rot(m.leftLeg, w, 0.7f, 0, 0);
				rot(m.head, w, -0.2f, m.head.yRot, 0);
			}
			case SPIN -> { // blades out while the whole body spins (see transform)
				rot(m.rightArm, w, -0.15f, 0, 1.45f);
				rot(m.leftArm, w, -0.15f, 0, -1.45f);
				rot(m.body, w, 0.15f, 0, 0);
				rot(m.rightLeg, w, 0, 0, 0.2f);
				rot(m.leftLeg, w, 0, 0, -0.2f);
			}
			case ARISE -> { // palm to the ground... then raise it: "Arise."
				float up = phase(t, 0.35f, 0.55f);
				rot(m.rightArm, w, mix(-0.55f, -2.6f, up), 0, mix(0.1f, 0.3f, up));
				rot(m.leftArm, w, 0.2f, 0, -0.45f);
				rot(m.head, w, mix(0.5f, -0.35f, up), m.head.yRot, 0);
				rot(m.body, w, mix(0.3f, -0.05f, up), 0, 0);
			}
			case SNAP -> { // quick command gesture
				float out = phase(t, 0f, 0.25f) * (1 - phase(t, 0.7f, 1f));
				rot(m.rightArm, w, mix(0, -1.9f, out), mix(0, -0.4f, out), 0);
			}
			case DOMAIN, ROAR -> { // arms spread, head thrown back
				float open = phase(t, 0f, 0.3f);
				float tremble = Mth.sin(k * 2.8f) * 0.06f;
				boolean domain = n.anim() == Anim.DOMAIN;
				rot(m.rightArm, w, (domain ? -2.1f : -0.5f) * open + tremble, 0, 1.1f * open);
				rot(m.leftArm, w, (domain ? -2.1f : -0.5f) * open - tremble, 0, -1.1f * open);
				rot(m.head, w, -0.6f * open, m.head.yRot, 0);
				rot(m.body, w, -0.15f * open, 0, 0);
			}
			case LEAP -> { // arms swept back, legs tucked
				rot(m.rightArm, w, 1.0f, 0, 0.4f);
				rot(m.leftArm, w, 1.0f, 0, -0.4f);
				rot(m.rightLeg, w, -1.0f, 0, 0);
				rot(m.leftLeg, w, -0.6f, 0, 0);
				rot(m.body, w, 0.35f, 0, 0);
			}
		}
		// keep the shoulders attached when the torso twists (same maths vanilla uses for attacks)
		if (bodyY != 0f) {
			float by = Mth.lerp(w, 0f, bodyY);
			m.rightArm.z = Mth.sin(by) * 5f;
			m.rightArm.x = -Mth.cos(by) * 5f;
			m.leftArm.z = -Mth.sin(by) * 5f;
			m.leftArm.x = Mth.cos(by) * 5f;
		}
		if (m.hat != null) m.hat.copyFrom(m.head);
		return true;
	}

	// ================================================================ Spider Queen

	/** legs: right/left pairs from front to back: [rf, lf, rmf, lmf, rmh, lmh, rh, lh] */
	public static void spider(ModelPart head, ModelPart[] legs, LivingEntity e, float ageInTicks) {
		Now n = now(e, ageInTicks);
		if (n == null) return;
		float w = n.weight(), t = n.t(), k = n.ticks();
		switch (n.anim()) {
			case SLAM, ROAR, SUMMON, CAST -> { // rear up, front legs high, then (slam) stab down
				float stab = n.anim() == Anim.SLAM ? phase(t, 0.55f, 0.66f) : 0f;
				float up = phase(t, 0f, 0.4f) * (1 - stab);
				float shake = Mth.sin(k * 2.4f) * 0.08f;
				for (int i = 0; i < 4; i++) { // front two pairs
					ModelPart leg = legs[i];
					float side = i % 2 == 0 ? 1f : -1f; // right legs have negative zRot at rest
					leg.zRot = Mth.lerp(w, leg.zRot, side * mix(-0.785f, (i < 2 ? 0.55f : 0.1f) + shake, up) + side * stab * -0.35f);
					leg.yRot = Mth.lerp(w, leg.yRot, leg.yRot + side * (i < 2 ? -0.4f : -0.15f) * up);
				}
				head.xRot = Mth.lerp(w, head.xRot, -0.6f * up + 0.3f * stab);
			}
			case LEAP -> {
				for (int i = 0; i < 8; i++) {
					float side = i % 2 == 0 ? 1f : -1f;
					legs[i].zRot = Mth.lerp(w, legs[i].zRot, side * -0.3f);
				}
			}
			default -> { }
		}
	}

	// ================================================================ Behemoth (ravager body)

	public static void beast(ModelPart neck, ModelPart head, ModelPart mouth, ModelPart[] legs, LivingEntity e, float ageInTicks) {
		Now n = now(e, ageInTicks);
		if (n == null) return;
		float w = n.weight(), t = n.t(), k = n.ticks();
		switch (n.anim()) {
			case SLAM -> { // rear the head up, then gore down into the ground
				float down = phase(t, 0.55f, 0.66f);
				float up = phase(t, 0f, 0.45f) * (1 - down);
				head.xRot = Mth.lerp(w, head.xRot, -0.8f * up + 0.9f * down);
				mouth.xRot = Mth.lerp(w, mouth.xRot, 0.6f * up);
				legs[0].xRot = Mth.lerp(w, legs[0].xRot, -0.9f * up); // front legs lift
				legs[1].xRot = Mth.lerp(w, legs[1].xRot, -0.9f * up);
			}
			case ROAR, SUMMON, CAST -> {
				float open = phase(t, 0f, 0.25f);
				head.xRot = Mth.lerp(w, head.xRot, -0.7f * open + Mth.sin(k * 3f) * 0.05f);
				mouth.xRot = Mth.lerp(w, mouth.xRot, 1.0f * open);
			}
			case LEAP -> {
				for (ModelPart leg : legs) leg.xRot = Mth.lerp(w, leg.xRot, leg == legs[0] || leg == legs[1] ? -0.9f : 0.9f);
				head.xRot = Mth.lerp(w, head.xRot, 0.3f);
			}
			default -> { }
		}
	}

	/** Extra wing spread for winged bosses while they slam, cast or roar (radians). */
	public static float wingFlare(LivingEntity e, float ageInTicks) {
		Now n = now(e, ageInTicks);
		if (n == null) return 0f;
		return switch (n.anim()) {
			case SUMMON, ROAR, CAST -> 0.6f * n.weight();
			case SLAM -> (n.t() < 0.55f ? 0.7f : -0.2f) * n.weight();
			case LEAP -> -0.5f * n.weight();
			default -> 0f;
		};
	}

	// ================================================================ whole-body motion (spins, leaps)

	/** Applied right after the renderer turns the model to face its direction. */
	public static void transform(LivingEntity e, PoseStack pose, float partialTick) {
		if (ACTIVE.isEmpty()) return;
		Now n = now(e, e.tickCount + partialTick);
		if (n == null) return;
		switch (n.anim()) {
			case SPIN -> pose.mulPose(Axis.YP.rotationDegrees(360f * 2f * smooth(n.t())));
			case LEAP -> pose.mulPose(Axis.XP.rotationDegrees(-25f * n.weight()));
			case LUNGE, DASH -> pose.mulPose(Axis.XP.rotationDegrees(-8f * n.weight()));
			default -> { }
		}
	}
}

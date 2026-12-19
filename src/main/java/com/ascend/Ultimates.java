package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Ultimates (C key, Lv 25+, needs a class).
 *
 *  1. The Ultimate gauge fills as you land hits (and a little when you get hit). No cooldown, no mana.
 *  2. Full gauge + C = AWAKENING: 20 seconds of class buffs and an aura. You don't grow; you get stronger.
 *  3. While awakened, a second gauge (Burst) fills from hits. Fill it before the Awakening ends and
 *     C fires the class FINISHER: a 3-4 second cinematic attack. Filling it takes a real fight, so it's rare.
 */
public final class Ultimates {
	private Ultimates() {}

	public static final int AWAKEN_TICKS = 20 * 20;
	private static final Set<UUID> APPLIED = new HashSet<>();
	private static final boolean[] IN_SKILL = {false};

	// ---------------------------------------------------------------- names (also used by the UI via Job)

	public static String awakeningName(Job job) {
		return switch (job) {
			case BLADE -> "Sword Saint Awakening";
			case MAGE -> "Arcane Overflow";
			case ASSASSIN -> "Phantom Mode";
			case SHADOW -> "Monarch's Presence";
			default -> "Awakening";
		};
	}

	public static String finisherName(Job job) {
		return switch (job) {
			case BLADE -> "Heaven Splitter: Final Form";
			case MAGE -> "Meteor Storm";
			case ASSASSIN -> "Phantom Requiem";
			case SHADOW -> "Army of the Monarch";
			default -> "Finisher";
		};
	}

	public static String awakeningEffects(Job job) {
		return switch (job) {
			case BLADE -> "+50% damage, +40% attack speed, +20% speed, skill cooldowns 3x faster, every swing sends out a slash wave.";
			case MAGE -> "Spells cost no mana, cooldowns 3x faster, +50% magic damage.";
			case ASSASSIN -> "+35% speed, +30% attack speed, +40% crit chance, every hit counts as a backstab.";
			case SHADOW -> "Your shadows gain Strength II and Speed II, nearby enemies are weakened and slowed, +30% damage.";
			default -> "";
		};
	}

	// ---------------------------------------------------------------- C key

	public static void use(ServerPlayer p, PlayerData d) {
		if (d.cinematic > 0) return;
		Job job = d.job();
		if (d.awaken > 0) {
			if (d.burst >= 100f) {
				d.burst = 0;
				finisher(p, d);
			} else {
				Fx.bar(p, finisherName(job) + ": Burst " + (int) d.burst + "%. Keep fighting!", job.color);
			}
			return;
		}
		if (d.ult < 100f) {
			Fx.bar(p, "Ultimate " + (int) d.ult + "%. Land hits to charge it.", Fx.RED);
			return;
		}
		awaken(p, d);
	}

	// ---------------------------------------------------------------- charging

	/** You hit something. */
	public static void onDealt(ServerPlayer p, PlayerData d, float taken) {
		if (!canUse(d) || d.cinematic > 0) return;
		if (d.awaken > 0) d.burst = Math.min(100f, d.burst + clamp(taken * 0.45f, 0.5f, 3.5f));
		else d.ult = Math.min(100f, d.ult + clamp(taken * 0.6f, 0.6f, 5f));
	}

	/** You killed something. */
	public static void onKill(ServerPlayer p, PlayerData d) {
		if (!canUse(d) || d.cinematic > 0) return;
		if (d.awaken > 0) d.burst = Math.min(100f, d.burst + 5f);
		else d.ult = Math.min(100f, d.ult + 3f);
	}

	/** Something hit you: a comeback mechanic. */
	public static void onTaken(ServerPlayer p, PlayerData d, float taken) {
		if (!canUse(d) || d.awaken > 0) return;
		d.ult = Math.min(100f, d.ult + clamp(taken * 0.5f, 0.3f, 6f));
	}

	private static boolean canUse(PlayerData d) {
		return d.job() != Job.NONE && d.level >= Formulas.ULTIMATE_LEVEL;
	}

	private static float clamp(float v, float lo, float hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	// ---------------------------------------------------------------- Awakening

	private static void awaken(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		Job job = d.job();
		d.ult = 0;
		d.burst = 0;
		d.awaken = AWAKEN_TICKS;
		d.awakenings++; // 2.36
		applyBuffs(p, d);
		Anims.play(p, Anim.POWER_UP);
		p.swing(InteractionHand.MAIN_HAND, true);
		aura(p, job.color, AWAKEN_TICKS);

		Skills.shout(p, awakeningName(job), job.color);
		Progress.bigTitle(p, awakeningName(job).toUpperCase(), "Fill the Burst gauge for your finisher", job.color);
		Fx.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 1.2f, 0.7f);
		Fx.sound(level, p.position(), SoundEvents.ENDER_DRAGON_GROWL, 0.35f, 1.8f);
		Fx.impact(p, Fx.IMPACT_WHITE, 0.6f);
		Fx.shake(level, p.position(), 16, 1.0f);
		for (int i = 0; i < 4; i++) {
			final double r = 1 + i * 1.6;
			Fx.later(i * 2, () -> Vfx.wave(level, p.position(), r, job.color & 0xFFFFFF, 10));
		}
		Vfx.pillar(level, p.position(), 6, 1.2, job.color & 0xFFFFFF, 16);
		Vfx.burst(level, p.position().add(0, 1, 0), 12, 0.9, 1.4, job.color & 0xFFFFFF);
		Progress.sync(p);
	}

	private static final ResourceLocation DMG = Ascend.id("awaken_damage"), ASPD = Ascend.id("awaken_attack_speed"),
			SPD = Ascend.id("awaken_speed"), KB = Ascend.id("awaken_knockback");

	private static void applyBuffs(ServerPlayer p, PlayerData d) {
		APPLIED.add(p.getUUID());
		Progress.set(p, Attributes.KNOCKBACK_RESISTANCE, KB, 0.5, AttributeModifier.Operation.ADD_VALUE);
		switch (d.job()) {
			case BLADE -> {
				Progress.set(p, Attributes.ATTACK_DAMAGE, DMG, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				Progress.set(p, Attributes.ATTACK_SPEED, ASPD, 0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				Progress.set(p, Attributes.MOVEMENT_SPEED, SPD, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			}
			case ASSASSIN -> {
				Progress.set(p, Attributes.ATTACK_SPEED, ASPD, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				Progress.set(p, Attributes.MOVEMENT_SPEED, SPD, 0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				Progress.set(p, Attributes.ATTACK_DAMAGE, DMG, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			}
			case SHADOW -> Progress.set(p, Attributes.ATTACK_DAMAGE, DMG, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			default -> { }
		}
	}

	/** Remove Awakening modifiers (end of Awakening, death, logging in). */
	public static void clearBuffs(ServerPlayer p) {
		APPLIED.remove(p.getUUID());
		for (ResourceLocation id : new ResourceLocation[]{DMG, ASPD, SPD, KB}) {
			for (var attr : List.<net.minecraft.core.Holder<Attribute>>of(Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED, Attributes.MOVEMENT_SPEED, Attributes.KNOCKBACK_RESISTANCE)) {
				var inst = p.getAttribute(attr);
				if (inst != null) inst.removeModifier(id);
			}
		}
	}

	/** Damage multiplier for skill formulas while awakened. */
	public static float physMult(PlayerData d) {
		if (d.awaken <= 0) return 1f;
		return switch (d.job()) {
			case BLADE -> 1.5f;
			case ASSASSIN -> 1.3f;
			case SHADOW -> 1.3f;
			default -> 1f;
		};
	}

	public static float magicMult(PlayerData d) {
		if (d.awaken <= 0) return 1f;
		return switch (d.job()) {
			case MAGE -> 1.5f;
			case SHADOW -> 1.3f;
			default -> 1f;
		};
	}

	public static float bonusCrit(PlayerData d) {
		return d.awaken > 0 && d.job() == Job.ASSASSIN ? 0.4f : 0f;
	}

	public static boolean freeMana(PlayerData d) {
		return d.awaken > 0 && d.job() == Job.MAGE;
	}

	/** Every tick. */
	public static void tick(ServerPlayer p, PlayerData d, long tick) {
		if (d.cinematic > 0) d.cinematic--;
		if (d.awaken <= 0) {
			if (APPLIED.contains(p.getUUID())) clearBuffs(p);
			return;
		}
		if (d.cinematic <= 0) d.awaken--; // the clock pauses during a finisher
		if (!APPLIED.contains(p.getUUID())) applyBuffs(p, d);
		ServerLevel level = p.serverLevel();
		Job job = d.job();
		int rgb = job.color & 0xFFFFFF;

		// skills recharge 3x faster for Blade and Mage
		if (job == Job.BLADE || job == Job.MAGE) {
			for (int s = Formulas.SKILL_A; s <= Formulas.SKILL_B; s++) d.cooldown[s] = Math.max(0, d.cooldown[s] - 2);
		}
		// the aura: rising coloured dust and sparks
		if (tick % 2 == 0) {
			double a = tick * 0.25;
			for (int i = 0; i < 2; i++) {
				double ang = a + i * Math.PI;
				level.sendParticles(Fx.dust(rgb, 1.1f), p.getX() + Math.cos(ang) * 0.55, p.getY() + (tick % 24) * 0.08, p.getZ() + Math.sin(ang) * 0.55, 1, 0, 0, 0, 0);
			}
		}
		if (tick % 6 == 0) level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 1, 0.3, 0.5, 0.3, 0.02);
		if (tick % 20 == 0) Combat.give(p, MobEffects.REGENERATION, 40, 0);

		switch (job) {
			case MAGE -> d.mana = Math.max(d.mana, d.maxMana() * 0.5f);
			case ASSASSIN -> {
				if (tick % 4 == 0) Fx.afterimage(level, p.position(), p.getYRot(), rgb, 10);
			}
			case SHADOW -> {
				if (tick % 20 == 0) {
					for (Mob m : Shadows.activeShadows(p)) {
						Combat.give(m, MobEffects.DAMAGE_BOOST, 40, 1);
						Combat.give(m, MobEffects.MOVEMENT_SPEED, 40, 1);
					}
					for (LivingEntity e : Combat.enemiesNear(p, p.position(), 8)) {
						Combat.give(e, MobEffects.WEAKNESS, 40, 0);
						Combat.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 0);
					}
					Combat.give(p, MobEffects.DAMAGE_RESISTANCE, 40, 0);
				}
			}
			default -> { }
		}

		if (d.awaken == 60) Fx.bar(p, "Awakening fading: 3 seconds left" + (d.burst >= 100 ? " (FINISHER READY: press C!)" : ""), job.color);
		if (d.awaken == 0) {
			clearBuffs(p);
			aura(p, job.color, 0);
			d.burst = 0;
			Fx.bar(p, awakeningName(job) + " ended", job.color);
			Fx.sound(p, SoundEvents.BEACON_DEACTIVATE, 0.8f, 1f);
			Progress.sync(p);
		}
	}

	/** Blade Master while awakened: plain sword hits also send a slash wave through enemies in front. */
	public static void onMelee(ServerPlayer p, PlayerData d, LivingEntity target, float taken) {
		if (IN_SKILL[0] || Combat.inSkill || d.awaken <= 0 || d.job() != Job.BLADE) return;
		ServerLevel level = p.serverLevel();
		Vec3 look = p.getLookAngle();
		Fx.arc(level, p.position().add(0, 1.1, 0).add(look.scale(1.2)), look, 2.0, 0.35 + level.random.nextDouble() * 0.3, 0xFFFFFF, d.job().color & 0xFFFFFF); // the vanilla swing is a forehand
		IN_SKILL[0] = true;
		try {
			for (LivingEntity e : Combat.enemiesNear(p, p.position().add(look.scale(2.5)), 3.0)) {
				if (e != target) Combat.skillDamage(p, e, taken * 0.4f);
			}
		} finally {
			IN_SKILL[0] = false;
		}
	}

	/** Tell nearby clients to draw (or stop drawing, ticks = 0) an aura on this player. */
	static void aura(ServerPlayer p, int color, int ticks) {
		Payloads.Aura msg = new Payloads.Aura(p.getId(), color, ticks);
		for (ServerPlayer o : p.serverLevel().players()) if (o.distanceToSqr(p) < 96 * 96) ServerPlayNetworking.send(o, msg);
	}

	// ================================================================ finishers

	private static void finisher(ServerPlayer p, PlayerData d) {
		d.finishers++; // 2.36
		Job job = d.job();
		int length = switch (job) {
			case BLADE -> 70;
			case MAGE -> 80;
			case ASSASSIN -> 66;
			default -> 72;
		};
		d.cinematic = length;
		d.untouchable = Math.max(d.untouchable, length + 10);
		d.noFall = Math.max(d.noFall, length + 60);
		Fx.letterbox(p, length);
		Progress.bigTitle(p, finisherName(job).toUpperCase(), "", job.color);
		Fx.impact(p, Fx.IMPACT_WHITE, 0.8f);
		Fx.sound(p.serverLevel(), p.position(), SoundEvents.WITHER_SPAWN, 0.5f, 1.6f);
		switch (job) {
			case BLADE -> bladeFinisher(p, d);
			case MAGE -> mageFinisher(p, d);
			case ASSASSIN -> assassinFinisher(p, d);
			default -> shadowFinisher(p, d);
		}
		// the finisher ends the Awakening
		Fx.later(length, () -> {
			PlayerData dd = Progress.data(p);
			dd.awaken = Math.min(dd.awaken, 1);
		});
		Progress.sync(p);
	}

	private static List<LivingEntity> targets(ServerPlayer p, double radius) {
		List<LivingEntity> list = new ArrayList<>(Combat.enemiesNear(p, p.position(), radius));
		list.sort((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p)));
		return list;
	}

	private static void hit(ServerPlayer p, LivingEntity e, float damage) {
		if (!e.isAlive()) return;
		IN_SKILL[0] = true;
		try {
			Combat.skillDamage(p, e, damage);
		} finally {
			IN_SKILL[0] = false;
		}
	}

	private static void hover(ServerPlayer p, double up) {
		p.setDeltaMovement(0, up, 0);
		p.hurtMarked = true;
		Combat.give(p, MobEffects.SLOW_FALLING, 60, 0);
	}

	// Blade: rise, six blink-slashes through the crowd, then one colossal cut that splits the ground.
	private static void bladeFinisher(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		float dmg = Formulas.physPower(d);
		Vec3 home = p.position();
		Anims.play(p, Anim.SUMMON);
		hover(p, 0.7);
		for (int i = 0; i < 14; i += 2) {
			final double r = 4 - i * 0.25;
			Fx.later(i, () -> Vfx.wave(level, home, r, 0xFFE0A0, 10));
		}
		for (int k = 0; k < 6; k++) {
			final int n = k;
			Fx.later(16 + k * 5, () -> {
				List<LivingEntity> list = targets(p, 16);
				if (list.isEmpty()) return;
				LivingEntity e = list.get(n % list.size());
				Vec3 from = p.position();
				Vec3 side = e.position().subtract(from).normalize();
				Vec3 to = e.position().add(side.scale(1.6));
				Fx.afterimage(level, from, p.getYRot(), 0xFF6B6B, 22);
				p.teleportTo(level, to.x, e.getY(), to.z, Set.of(), p.getYRot() + 180, 0);
				Vfx.beam(level, from.add(0, 1, 0), to.add(0, 1, 0), 0.35, 0xFFFFFF, 6);
				Vfx.hit(level, e.position().add(0, e.getBbHeight() * 0.6, 0), 0xFF6060, 1.1);
				Fx.later(2, () -> Fx.arc(level, e.position().add(0, 1, 0), side, 1.8, n % 2 == 0 ? 0.5 : 0.5 + Math.PI, 0xFFFFFF, 0xFF4040)); // Lunge = forehand, Flurry = backhand
				Anims.play(p, n % 2 == 0 ? Anim.LUNGE : Anim.FLURRY);
				p.swing(InteractionHand.MAIN_HAND, true);
				hit(p, e, dmg * 1.4f);
				Fx.sound(level, e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.2f + n * 0.08f);
				Fx.impact(p, Fx.IMPACT_WHITE, 0.4f);
			});
		}
		Fx.later(48, () -> {
			p.teleportTo(level, home.x, home.y, home.z, Set.of(), p.getYRot(), 0);
			hover(p, 0.6);
			Anims.play(p, Anim.OVERHEAD);
			Fx.sound(level, home, SoundEvents.BEACON_POWER_SELECT, 1.2f, 0.5f);
			Vfx.flare(level, home.add(0, 2, 0), 3, 0xFFE0A0, 10);
			Vfx.burst(level, home.add(0, 2, 0), 14, 1.0, 1.4, 0xFFE0A0);
		});
		Fx.later(60, () -> {
			Vec3 dir = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z);
			dir = dir.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : dir.normalize();
			Vec3 start = p.position();
			p.swing(InteractionHand.MAIN_HAND, true);
			Fx.arc(level, start.add(0, 1.5, 0).add(dir.scale(2)), dir, 4.5, Math.PI / 2, 0xFFFFFF, 0xFFB060);
			for (int s = 0; s < 28; s += 2) {
				Vec3 at = start.add(dir.scale(s));
				Vfx.flare(level, at.add(0, 0.8, 0), 2.2, 0xFFB060, 6);
				Vfx.wave(level, at, 2.6, 0xFFB060, 9);
				
			}
			Vfx.wave(level, start, 8, 0xFFFFFF, 14);
			Fx.sound(level, start, SoundEvents.GENERIC_EXPLODE, 1.5f, 0.5f);
			Fx.shake(level, start, 40, 2.5f);
			Fx.impact(p, Fx.IMPACT_WHITE, 1.0f);
			TimeFx.hitStop(p); // 2.29 a short hit-stop on the finisher's big hit
			Set<LivingEntity> done = new HashSet<>();
			for (int s = 0; s <= 28; s += 2) {
				for (LivingEntity e : Combat.enemiesNear(p, start.add(dir.scale(s)), 3.0)) if (done.add(e)) hit(p, e, dmg * 6f);
			}
			for (LivingEntity e : Combat.enemiesNear(p, start, 8)) if (done.add(e)) hit(p, e, dmg * 3f);
		});
	}

	// Mage: rise into the sky, a rain of meteors on everything near, then one enormous Final Star.
	private static void mageFinisher(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		float dmg = Formulas.magicPower(d);
		Vec3 home = p.position();
		Anims.play(p, Anim.SKY_CAST);
		hover(p, 0.9);
		for (int i = 0; i < 20; i += 2) {
			final double r = 2 + i * 0.6;
			Fx.later(i, () -> Vfx.wave(level, home, r, 0x7AA8FF, 10));
		}
		for (int k = 0; k < 8; k++) {
			final int n = k;
			Fx.later(18 + k * 5, () -> {
				List<LivingEntity> list = targets(p, 18);
				Vec3 at = list.isEmpty()
						? home.add(level.random.nextGaussian() * 6, 0, level.random.nextGaussian() * 6)
						: list.get(n % list.size()).position();
				meteor(p, level, at, dmg * 2.2f, 3.5, 10);
			});
		}
		Fx.later(58, () -> {
			Anims.play(p, Anim.CAST);
			Fx.sound(level, home, SoundEvents.BEACON_ACTIVATE, 2f, 0.4f);
		});
		Fx.later(62, () -> {
			Vec3 target = Combat.lookBlock(p, 30);
			meteor(p, level, target, dmg * 8f, 8, 14);
			Fx.later(14, () -> {
				Fx.impact(p, Fx.IMPACT_WHITE, 1.0f);
				TimeFx.hitStop(p); // 2.29 a short hit-stop on the finisher's big hit
				Vfx.wave(level, target, 10, 0xFF7A20, 16);
				Vfx.flare(level, target.add(0, 1, 0), 7, 0xFFB040, 10);
			});
		});
	}

	private static void meteor(ServerPlayer p, ServerLevel level, Vec3 target, float damage, double radius, int fall) {
		Vfx.warn(level, target, radius * 0.8, 0xFF6020, fall + 4);
		Vfx.orb(level, target.add(0, 20, 0), new Vec3(0, -20.0 / fall, 0), 1.6 + radius * 0.12, 0xFF6A20, fall);
		for (int i = 0; i < fall; i += 2) {
			final int step = i;
			Fx.later(i, () -> {
				Vec3 rock = target.add(0, 20 - step * (20.0 / fall), 0);
				Fx.particles(level, ParticleTypes.LARGE_SMOKE, rock, 6, 0.6, 0.02);
				
			});
		}
		Fx.later(fall, () -> {
			level.explode(p, target.x, target.y, target.z, (float) Math.min(4, radius * 0.6), Level.ExplosionInteraction.NONE);
			Fx.particles(level, ParticleTypes.LAVA, target, 10, radius * 0.4, 0.3);
			Vfx.flare(level, target.add(0, 1, 0), radius * 0.6, 0xFFB040, 8);
			Vfx.wave(level, target, radius, 0xFF6A20, 12);
			Fx.shake(level, target, 24, 1.2f);
			for (LivingEntity e : Combat.enemiesNear(p, target, radius)) {
				hit(p, e, damage);
				e.igniteForSeconds(4f);
			}
		});
	}

	// Assassin: vanish and blink through every enemy... reappear... and everything you passed is cut at once.
	private static void assassinFinisher(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		float dmg = Formulas.physPower(d);
		Vec3 home = p.position();
		List<LivingEntity> marked = new ArrayList<>();
		Combat.give(p, MobEffects.INVISIBILITY, 60, 0);
		Fx.particles(level, ParticleTypes.LARGE_SMOKE, home.add(0, 1, 0), 20, 0.5, 0.05);
		Vfx.wave(level, home, 3, 0x8A5CFF, 10);
		for (int k = 0; k < 12; k++) {
			final int n = k;
			Fx.later(6 + k * 3, () -> {
				List<LivingEntity> list = targets(p, 16);
				if (list.isEmpty()) return;
				LivingEntity e = list.get(n % list.size());
				if (!marked.contains(e)) marked.add(e);
				Vec3 from = p.position();
				double ang = n * 2.4;
				Vec3 to = e.position().add(Math.cos(ang) * 1.5, 0, Math.sin(ang) * 1.5);
				Fx.afterimage(level, from, p.getYRot(), 0xB07CFF, 16);
				p.teleportTo(level, to.x, e.getY(), to.z, Set.of(), (float) Math.toDegrees(Math.atan2(-(e.getX() - to.x), e.getZ() - to.z)), 0);
				Vfx.beam(level, from.add(0, 1, 0), to.add(0, 1, 0), 0.3, 0x8A5CFF, 6);
				Vfx.hit(level, e.position().add(0, e.getBbHeight() * 0.6, 0), 0xC8A8FF, 1.0);
				Vec3 cut = e.position().subtract(to);
				Fx.later(2, () -> Fx.arc(level, e.position().add(0, 1, 0), cut, 1.4, n % 3 == 0 ? 0.0 : 0.6, 0xFFFFFF, 0xB07CFF));
				Anims.play(p, n % 3 == 0 ? Anim.SPIN : Anim.LUNGE);
				p.swing(InteractionHand.MAIN_HAND, true);
				hit(p, e, dmg * 0.8f);
				Fx.sound(level, e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.6f);
			});
		}
		Fx.later(46, () -> {
			p.teleportTo(level, home.x, home.y, home.z, Set.of(), p.getYRot(), 0);
			p.removeEffect(MobEffects.INVISIBILITY);
			Anims.play(p, Anim.SNAP);
			Fx.sound(level, home, SoundEvents.ENDERMAN_TELEPORT, 1f, 0.6f);
			Skills.shout(p, "...It's already over.", 0xFFB07CFF);
		});
		Fx.later(58, () -> {
			Fx.impact(p, Fx.IMPACT_VIOLET, 1.0f);
			TimeFx.hitStop(p); // 2.29 a short hit-stop on the finisher's big hit
			Fx.sound(level, home, SoundEvents.GENERIC_EXPLODE, 1f, 1.4f);
			for (LivingEntity e : marked) {
				if (!e.isAlive()) continue;
				Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
				Fx.arc(level, c, new Vec3(1, 0, 0), 1.6, 0.8, 0xFFFFFF, 0xB07CFF);
				Fx.arc(level, c, new Vec3(1, 0, 0), 1.6, -0.8, 0xFFFFFF, 0xB07CFF);
				Vfx.flare(level, c, 1.4, 0xC8A8FF, 5);
				hit(p, e, dmg * 5f);
			}
		});
	}

	// Shadow Sovereign: the ground turns black, shadow spikes erupt under every enemy, then the Monarch lifts
	// them all into the air and slams them down.
	private static void shadowFinisher(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		float dmg = Math.max(Formulas.physPower(d), Formulas.magicPower(d));
		Vec3 home = p.position();
		Anims.play(p, Anim.ARISE);
		for (int i = 0; i < 16; i += 2) {
			final double r = 1.5 + i * 0.8;
			Fx.later(i, () -> Vfx.wave(level, home, r, 0x5A2CC0, 12));
		}
		Shadows.domain(p, d);
		for (int k = 0; k < 8; k++) {
			final int n = k;
			Fx.later(14 + k * 4, () -> {
				List<LivingEntity> list = targets(p, 14);
				if (list.isEmpty()) return;
				LivingEntity e = list.get(n % list.size());
				Vec3 at = e.position();
				for (int y = 0; y < 6; y++) level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + y * 0.5, at.z, 6, 0.25, 0.1, 0.25, 0.02);
				level.sendParticles(Fx.dust(0x8A5CFF, 1.4f), at.x, at.y + 1.5, at.z, 20, 0.3, 1.2, 0.3, 0);
				e.setDeltaMovement(e.getDeltaMovement().add(0, 0.7, 0));
				e.hurtMarked = true;
				hit(p, e, dmg * 1.5f);
				Fx.sound(level, at, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.4f, 1.6f);
			});
		}
		Fx.later(48, () -> {
			Anims.play(p, Anim.DOMAIN);
			Skills.shout(p, "Kneel.", 0xFF8A5CFF);
			for (LivingEntity e : Combat.enemiesNear(p, home, 12)) Combat.give(e, MobEffects.LEVITATION, 12, 3);
			Fx.sound(level, home, SoundEvents.EVOKER_CAST_SPELL, 1.5f, 0.6f);
		});
		Fx.later(62, () -> {
			Anims.play(p, Anim.SLAM);
			for (LivingEntity e : Combat.enemiesNear(p, home, 14)) {
				e.removeEffect(MobEffects.LEVITATION);
				e.setDeltaMovement(0, -2.5, 0);
				e.hurtMarked = true;
			}
		});
		Fx.later(68, () -> {
			Fx.impact(p, Fx.IMPACT_VIOLET, 1.0f);
			TimeFx.hitStop(p); // 2.29 a short hit-stop on the finisher's big hit
			Fx.shake(level, home, 40, 2.4f);
			Vfx.wave(level, home, 10, 0x6A2CFF, 16);
			Fx.sound(level, home, SoundEvents.GENERIC_EXPLODE, 1.4f, 0.5f);
			for (LivingEntity e : Combat.enemiesNear(p, home, 14)) hit(p, e, dmg * 6f);
		});
	}
}

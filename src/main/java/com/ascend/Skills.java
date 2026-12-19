package com.ascend;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Skill keys arrive here. Shared skills (Overdrive, Ruler's Authority, Limit Break) live in this file;
 * class skills are in BladeSkills, MageSkills, AssassinSkills and Shadows.
 */
public final class Skills {
	private Skills() {}

	public static void use(ServerPlayer p, int slot) {
		if (slot < 0 || slot >= Formulas.SLOTS || p.isSpectator() || !p.isAlive()) return;
		PlayerData d = Progress.data(p);

		if (!Formulas.unlocked(d, slot)) {
			if (slot >= Formulas.SKILL_A && slot <= Formulas.ULTIMATE && d.job() == Job.NONE && d.level >= Formulas.JOB_CHANGE_LEVEL) {
				Fx.system(p, "[System]", "Choose a class first: Status (V) > Job Change.", Fx.RED);
			} else {
				Fx.bar(p, Formulas.skillName(d, slot) + " unlocks at Level " + Formulas.unlockLevel(slot), Fx.RED);
			}
			return;
		}
		if (slot == Formulas.ULTIMATE) { // gauge-based, no cooldown or mana
			Ultimates.use(p, d);
			Progress.sync(p);
			return;
		}
		if (d.cinematic > 0) return;
		if (d.cooldown[slot] > 0) {
			Fx.bar(p, Formulas.skillName(d, slot) + " is on cooldown: " + Formulas.seconds(d.cooldown[slot]), Fx.RED);
			return;
		}
		int cost = Ultimates.freeMana(d) ? 0 : Formulas.manaCost(d, slot);
		if (d.mana < cost) {
			Fx.bar(p, "Not enough mana (" + cost + " MP needed)", Fx.RED);
			return;
		}

		boolean used = switch (slot) {
			case Formulas.OVERDRIVE -> overdrive(p, d);
			case Formulas.AUTHORITY -> rulersAuthority(p, d);
			default -> switch (d.job()) {
				case BLADE -> BladeSkills.use(p, d, slot);
				case MAGE -> MageSkills.use(p, d, slot);
				case ASSASSIN -> AssassinSkills.use(p, d, slot);
				case SHADOW -> Shadows.use(p, d, slot);
				default -> false;
			};
		};

		if (used) {
			Anims.play(p, Anims.forSkill(d, slot));
			p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); // first-person arm swing too
			d.mana -= cost;
			d.cooldown[slot] = Formulas.cooldownTicks(d, slot);
			if (slot == Formulas.SKILL_A || slot == Formulas.SKILL_B) Tutorial.event(p, Tutorial.Ev.SKILL_CLASS);
			Passives.afterSkill(p, d, slot); // 2.29 Spell Echo
			d.skillCasts++; // 2.36
			Progress.sync(p);
		}
	}

	// ================================================================ 2.25 dodge dash (Left Alt, every class)

	public static final int DASH = 100;
	public static final int DASH_COST = 5, DASH_COOLDOWN = 30, DASH_IFRAMES = 6;

	/** A quick dash in the direction you're moving (degrees, world space): brief invincibility, no fall damage. */
	public static void dash(ServerPlayer p, int angleDeg) {
		PlayerData d = Progress.data(p);
		if (p.isSpectator() || !p.isAlive() || d.cinematic > 0 || p.isPassenger() || p.isFallFlying()) return;
		if (d.dashCooldown > 0) return;
		if (d.mana < DASH_COST) {
			Fx.bar(p, "Not enough mana to dash (" + DASH_COST + " MP)", Fx.RED);
			return;
		}
		double a = Math.toRadians(angleDeg);
		Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
		double power = 1.45 + Math.min(0.5, Formulas.eff(Formulas.stat(d, 1)) * 0.005); // a little further with Agility
		p.setDeltaMovement(dir.x * power, p.onGround() ? 0.18 : 0.05, dir.z * power);
		p.hurtMarked = true;
		d.mana -= DASH_COST;
		d.dashCooldown = DASH_COOLDOWN;
		d.untouchable = Math.max(d.untouchable, DASH_IFRAMES);
		d.dodgeWindow = DASH_IFRAMES; // 2.27: a hit blocked by these i-frames is a Perfect Dodge
		d.noFall = Math.max(d.noFall, 20);
		ServerLevel level = p.serverLevel();
		int col = d.job() == Job.NONE ? 0x9FE8FF : d.job().color & 0xFFFFFF;
		Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 1.8f);
		Fx.sound(p, SoundEvents.BREEZE_JUMP, 0.6f, 1.4f);
		Vfx.wave(level, p.position(), 1.3, 0xFFFFFF, 7);
		Fx.afterimage(level, p.position(), p.getYRot(), col, 20);
		for (int i = 0; i < 4; i++) {
			Vec3 at = p.position().add((level.random.nextDouble() - 0.5) * 0.8, 0.3 + level.random.nextDouble() * 1.4, (level.random.nextDouble() - 0.5) * 0.8);
			Vfx.streak(level, at, dir.scale(-0.6), 1.4, col, 6);
		}
		Fx.trail(level, p, col, 5, 2);
		Anims.play(p, Anim.DASH);
		Fx.screen(p, Fx.SCREEN_DODGE, 1f);
		Tutorial.event(p, Tutorial.Ev.DASH);
		Progress.sync(p);
	}

	/** Shout the skill name anime-style. */
	public static void shout(ServerPlayer p, String skill, int color) {
		Fx.bar(p, "「" + skill + "!」", color);
	}

	// ================================================================ Overdrive

	private static final java.util.Map<java.util.UUID, double[]> OD_LAST = new java.util.HashMap<>();

	private static boolean overdrive(ServerPlayer p, PlayerData d) {
		if (d.overdrive > 0) return false;
		int tier = Formulas.overdriveTier(d.level);
		int duration = Formulas.overdriveDuration(d);
		d.overdrive = duration;
		d.overdriveUses++;

		Combat.give(p, MobEffects.MOVEMENT_SPEED, duration, tier);
		if (tier >= 2) Combat.give(p, MobEffects.JUMP, duration, tier >= 3 ? 1 : 0);
		if (tier >= 3) Combat.give(p, MobEffects.DIG_SPEED, duration, tier >= 4 ? 1 : 0);
		if (tier >= 4) Combat.give(p, MobEffects.DAMAGE_RESISTANCE, duration, 0);

		ServerLevel level = p.serverLevel();
		Fx.sound(p, SoundEvents.BEACON_POWER_SELECT, 1f, 1.8f);
		Fx.sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.7f, 1.5f);
		Fx.later(4, () -> { // the burst comes as the arms fling out (Power Up pose)
			Vfx.wave(level, p.position(), 3.2, 0x7FE8FF, 12);
			Vfx.pillar(level, p.position(), 3.5, 0.8, 0x7FE8FF, 10);
			Vfx.burst(level, p.position().add(0, 1, 0), 10, 0.8, 1.2, 0xBFF4FF);
		});
		Fx.impact(p, Fx.IMPACT_WHITE, 0.35f);
		shout(p, "Overdrive " + Formulas.roman(tier) + ": " + Formulas.seconds(duration), Fx.GREEN);
		Progress.checkTitles(p);
		return true;
	}

	// ================================================================ Ruler's Authority

	private static boolean rulersAuthority(ServerPlayer p, PlayerData d) {
		List<LivingEntity> targets = Combat.enemiesNear(p, p.position(), 10);
		if (targets.isEmpty()) {
			Fx.bar(p, "No enemies nearby", Fx.RED);
			return false;
		}
		ServerLevel level = p.serverLevel();
		float damage = Formulas.physPower(d) * 2f;
		shout(p, "Ruler's Authority", Fx.PURPLE);
		Fx.sound(p, SoundEvents.EVOKER_CAST_SPELL, 1f, 0.6f);
		Vfx.wave(level, p.position(), 10, 0xB07CFF, 16);
		Vfx.warn(level, p.position(), 10, 0x8A5CFF, 26);
		for (LivingEntity e : targets) {
			Combat.give(e, MobEffects.LEVITATION, 22, 3);
			Vfx.pillar(level, e.position(), 3, 0.6, 0xB07CFF, 20);
		}
		Fx.later(24, () -> {
			if (!p.isAlive()) return;
			Fx.sound(level, p.position(), SoundEvents.GENERIC_EXPLODE, 0.8f, 0.7f);
			Fx.shake(level, p.position(), 24, 1.2f);
			Fx.impact(p, Fx.IMPACT_VIOLET, 0.7f);
			Vfx.wave(level, p.position(), 6, 0xB07CFF, 12);
			for (LivingEntity e : targets) {
				if (!e.isAlive()) continue;
				e.removeEffect(MobEffects.LEVITATION);
				e.setDeltaMovement(0, -3, 0);
				e.hurtMarked = true;
				Fx.later(6, () -> {
					if (!e.isAlive()) return;
					Vfx.flare(level, e.position().add(0, 0.5, 0), 2.2, 0xC8A8FF, 6);
					Vfx.wave(level, e.position(), 2.8, 0xB07CFF, 10);
					Combat.skillDamage(p, e, damage);
				});
			}
		});
		return true;
	}

	// ================================================================ Limit Break (passive)

	public static void checkLimitBreak(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (d.level < Formulas.LIMIT_BREAK_LEVEL || d.limitBreak > 0 || d.limitCooldown > 0) return;
		if (!p.isAlive() || p.getHealth() > p.getMaxHealth() * 0.25f) return;

		d.limitBreak = 240;     // 12 s
		d.limitCooldown = 3600; // 3 min
		Combat.give(p, MobEffects.DAMAGE_BOOST, 240, 1);
		Combat.give(p, MobEffects.MOVEMENT_SPEED, 240, 1);
		Combat.give(p, MobEffects.REGENERATION, 240, 1);
		Combat.give(p, MobEffects.DAMAGE_RESISTANCE, 240, 0);
		ServerLevel level = p.serverLevel();
		Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.6f, 1.6f);
		Fx.particles(level, ParticleTypes.FLAME, p.position().add(0, 1, 0), 60, 0.6, 0.15);
		Fx.shake(level, p.position(), 8, 1.0f);
		Fx.system(p, "[Limit Break]", "Your will refuses to break. Strength, speed and regeneration surge!", Fx.RED);
		Progress.sync(p);
	}

	// ================================================================ every tick

	public static void tick(ServerPlayer p, PlayerData d, long tick) {
		float max = d.maxMana();
		if (d.mana < max) d.mana = Math.min(max, d.mana + Formulas.manaRegenPerSec(d) / 20f);
		for (int i = 0; i < d.cooldown.length; i++) if (d.cooldown[i] > 0) d.cooldown[i]--;
		if (d.dashCooldown > 0) d.dashCooldown--;
		if (d.noFall > 0) d.noFall--;
		if (d.sureCrit > 0) d.sureCrit--;
		if (d.untouchable > 0) d.untouchable--;
		if (d.dodgeWindow > 0) d.dodgeWindow--;
		if (d.limitCooldown > 0) d.limitCooldown--;
		if (!p.isAlive()) d.awaken = 0;
		Ultimates.tick(p, d, tick);

		ServerLevel level = p.serverLevel();
		if (p.isShiftKeyDown() && d.level >= Formulas.RANK_LEVEL[4] && tick % 3 == 0 && !p.isSpectator()) {
			// anime power aura: hold sneak to charge up (A-Rank and above)
			int c = Formulas.rankColor(d.level);
			net.minecraft.core.particles.DustParticleOptions dust = new net.minecraft.core.particles.DustParticleOptions(
					new org.joml.Vector3f(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f), 1.2f);
			double a = tick * 0.3;
			for (int i = 0; i < 3; i++) {
				double ang = a + i * Math.PI * 2 / 3;
				level.sendParticles(dust, p.getX() + Math.cos(ang) * 0.7, p.getY() + 0.1 + (tick % 20) * 0.09, p.getZ() + Math.sin(ang) * 0.7, 1, 0, 0, 0, 0);
			}
			if (d.level >= Formulas.RANK_LEVEL[5] && tick % 9 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 4, 0.4, 0.6, 0.4, 0.1);
		}
		if (d.overdrive > 0) {
			d.overdrive--;
			level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 2, 0.2, 0.0, 0.2, 0.01);
			if (tick % 2 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 3, 0.3, 0.5, 0.3, 0.05);
			if (tick % 3 == 0) { // afterimages while running (server-side player velocity isn't reliable, so compare positions)
				double[] last = OD_LAST.put(p.getUUID(), new double[]{p.getX(), p.getZ()});
				if (last != null) {
					double moved = Math.hypot(p.getX() - last[0], p.getZ() - last[1]);
					if (moved > 0.6 && moved < 6) Fx.afterimage(level, new net.minecraft.world.phys.Vec3(last[0], p.getY(), last[1]), p.getYRot(), 0x7FE8FF, 14);
				}
			}
			if (d.overdrive == 0) Fx.bar(p, "Overdrive faded", Fx.BLUE);
		}
		if (d.limitBreak > 0) {
			d.limitBreak--;
			if (tick % 3 == 0) level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 0.8, p.getZ(), 2, 0.3, 0.5, 0.3, 0.02);
		}
		if (d.stealth > 0) {
			d.stealth--;
			if (tick % 10 == 0) {
				// monsters lose track of you
				for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(32), m -> m.getTarget() == p)) {
					m.setTarget(null);
				}
				level.sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 0.5, p.getZ(), 3, 0.3, 0.4, 0.3, 0.01);
			}
			if (d.stealth == 0) {
				p.removeEffect(MobEffects.INVISIBILITY);
				Fx.bar(p, "Stealth ended", Fx.PURPLE);
			}
		}
		if (d.domain > 0) {
			d.domain--;
			if (tick % 20 == 0) Vfx.warn(level, p.position(), 10, 0x5A2CC0, 22); // the Domain's edge
			if (tick % 20 == 0) {
				for (LivingEntity e : Combat.enemiesNear(p, p.position(), 10)) Combat.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
			}
		}
	}
}

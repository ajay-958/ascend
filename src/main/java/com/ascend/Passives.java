package com.ascend;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 2.29: class passives at A-Rank (Lv 40), S-Rank (Lv 60) and National Level (Lv 80). Three per class, each one
 * changes how the class plays rather than adding a flat number. Hooks are called from Combat and Skills.
 */
public final class Passives {
	private Passives() {}

	public static final int[] LEVELS = {40, 60, 80};

	private static final String[][] NAMES = {
			{"Sword Intent", "Unbroken Edge", "Sword Saint"},
			{"Spell Echo", "Mana Shield", "Arcane Mastery"},
			{"Shadow Rush", "Bleed", "Death's Shadow"},
			{"Monarch's Command", "Shadow Guard", "Sovereign"},
	};
	private static final String[][] DESCS = {
			{"Every 4th hit on the same enemy releases a free slash for +60% damage.",
					"Kills cut Dash Slash and Thousand Cuts cooldowns by 1.5 s and give 4 MP.",
					"Crits deal +100% (instead of +50%) and cleave enemies within 3 blocks for 40%."},
			{"20% chance that Flame Lance or Chain Lightning casts again for free.",
					"While you have over 20% MP, 30% of the damage you take is paid with MP instead (2 MP each).",
					"Skills deal +25% damage and their cooldowns are 20% shorter."},
			{"Kills give Speed II for 3 s and reset your dash.",
					"Crits make the enemy bleed for 3 s.",
					"Once a minute, a blow that would kill you misses: you vanish into Stealth instead."},
			{"Your shadows deal +25% damage.",
					"25% of the damage you take goes to your nearest shadow instead (within 8 blocks).",
					"+2% damage for each shadow you have summoned (up to +40%)."},
	};

	private static int row(Job j) {
		return switch (j) {
			case BLADE -> 0;
			case MAGE -> 1;
			case ASSASSIN -> 2;
			case SHADOW -> 3;
			default -> -1;
		};
	}

	public static String name(Job j, int i) {
		int r = row(j);
		return r < 0 ? "-" : NAMES[r][i];
	}

	public static String desc(Job j, int i) {
		int r = row(j);
		return r < 0 ? "Pick a class at the Job Change trial (Lv 10)." : DESCS[r][i];
	}

	public static boolean has(PlayerData d, Job j, int i) {
		return d.job() == j && d.level >= LEVELS[i];
	}

	/** Level-up announcements. */
	public static void onLevelUp(ServerPlayer p, PlayerData d, int from) {
		if (d.job() == Job.NONE) return;
		for (int i = 0; i < 3; i++) {
			if (from < LEVELS[i] && d.level >= LEVELS[i])
				Fx.system(p, "[Passive Unlocked] " + name(d.job(), i), desc(d.job(), i), Fx.GOLD);
		}
	}

	// ================================================================ hooks

	private static final Map<UUID, UUID> INTENT_TARGET = new HashMap<>();
	private static final Map<UUID, Integer> INTENT_COUNT = new HashMap<>();
	private static final Map<UUID, Long> BLEEDING = new HashMap<>(); // target -> game time the bleed ends
	private static final Map<UUID, Long> DEATHS_SHADOW = new HashMap<>(); // player -> game time it's ready again

	/** True while a passive's own extra hit is landing (so it doesn't crit, cleave or bleed again). */
	public static boolean passiveHit;

	private static void extraHit(ServerPlayer p, LivingEntity target, float amount, String label) {
		if (!target.isAlive() || amount <= 0) return;
		boolean was = passiveHit;
		passiveHit = true;
		try {
			target.invulnerableTime = 0;
			target.hurt(p.damageSources().playerAttack(p), amount);
		} finally {
			passiveHit = was;
		}
		Combat.damageNumber(p.serverLevel(), target, amount, true, label);
	}

	/** Extra damage multiplier on a player's hit (added to Combat's bonus): Sword Intent, Sovereign. */
	public static float onHitBonus(ServerPlayer p, PlayerData d, LivingEntity target, DamageSource source) {
		float bonus = 0;
		if (has(d, Job.BLADE, 0) && source.getDirectEntity() == p && !Combat.inSkill) { // melee swings only
			UUID last = INTENT_TARGET.get(p.getUUID());
			int n = target.getUUID().equals(last) ? INTENT_COUNT.getOrDefault(p.getUUID(), 0) + 1 : 1;
			INTENT_TARGET.put(p.getUUID(), target.getUUID());
			if (n >= 4) {
				n = 0;
				bonus += 0.6f;
				ServerLevel level = p.serverLevel();
				Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0);
				Vfx.slash(level, at, target.position().subtract(p.position()), 2.4, 0.2, 0xFF9A9A);
				Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.4f);
			}
			INTENT_COUNT.put(p.getUUID(), n);
		}
		if (has(d, Job.SHADOW, 2)) bonus += Math.min(0.4f, 0.02f * Shadows.activeShadows(p).size());
		return bonus;
	}

	/** Crit bonus: +50% normally, +100% for a Sword Saint. */
	public static float critBonus(PlayerData d) {
		return has(d, Job.BLADE, 2) ? 1.0f : 0.5f;
	}

	/** After a player's crit lands: Sword Saint cleave, Assassin bleed. */
	public static void onCrit(ServerPlayer p, PlayerData d, LivingEntity target, float total) {
		if (passiveHit) return;
		ServerLevel level = p.serverLevel();
		if (has(d, Job.BLADE, 2)) {
			for (LivingEntity e : Combat.enemiesNear(p, target.position(), 3)) {
				if (e == target) continue;
				extraHit(p, e, total * 0.4f, "CLEAVE ");
			}
			Vfx.wave(level, target.position().add(0, 0.2, 0), 3, 0xFF6B6B, 8);
		}
		if (has(d, Job.ASSASSIN, 1)) {
			long now = level.getGameTime();
			Long until = BLEEDING.get(target.getUUID());
			if (until != null && until > now) return;
			if (BLEEDING.size() > 256) BLEEDING.values().removeIf(t -> t < now);
			BLEEDING.put(target.getUUID(), now + 60);
			float perSecond = Math.min(target.getMaxHealth() * 0.04f, 6 + d.level * 0.4f);
			for (int s = 1; s <= 3; s++) {
				Fx.later(s * 20, () -> {
					if (!target.isAlive() || !p.isAlive()) return;
					extraHit(p, target, perSecond, "BLEED ");
					level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.7f, 0f, 0.05f), 1.2f),
							target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 10, 0.25, 0.3, 0.25, 0);
				});
			}
		}
	}

	/** A shadow's hit: Monarch's Command adds 25%. Returns the extra damage multiplier. */
	public static float shadowHitBonus(ServerPlayer owner) {
		return owner != null && has(Progress.data(owner), Job.SHADOW, 0) ? 0.25f : 0f;
	}

	/** After a player takes damage: Mana Shield, Shadow Guard (both give part of the damage back as health). */
	public static void onTaken(ServerPlayer p, PlayerData d, float taken) {
		if (taken <= 0 || !p.isAlive()) return;
		if (has(d, Job.MAGE, 1) && d.mana > d.maxMana() * 0.2f) {
			float absorb = Math.min(taken * 0.3f, (d.mana - d.maxMana() * 0.2f) / 2f);
			if (absorb > 0.2f) {
				d.mana -= absorb * 2;
				p.heal(absorb);
				p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 12, 0.4, 0.6, 0.4, 0.5);
				Progress.sync(p);
			}
		}
		if (has(d, Job.SHADOW, 1)) {
			Mob guard = null;
			double best = 64;
			for (Mob s : Shadows.activeShadows(p)) {
				double dist = s.distanceToSqr(p);
				if (dist < best && s.isAlive()) {
					best = dist;
					guard = s;
				}
			}
			if (guard != null) {
				float share = taken * 0.25f;
				p.heal(share);
				guard.hurt(p.damageSources().magic(), share);
				Vfx.beam(p.serverLevel(), p.position().add(0, 1, 0), guard.position().add(0, 1, 0), 0.25, 0x8A5CFF, 6);
			}
		}
	}

	/** Before damage: Death's Shadow (Assassin Lv 80). Returns false to cancel the blow. */
	public static boolean allowFatal(ServerPlayer p, PlayerData d, float amount) {
		if (!has(d, Job.ASSASSIN, 2) || p.isCreative() || amount < p.getHealth() + p.getAbsorptionAmount()) return true;
		long now = p.serverLevel().getGameTime();
		Long ready = DEATHS_SHADOW.get(p.getUUID());
		if (ready != null && ready > now) return true;
		DEATHS_SHADOW.put(p.getUUID(), now + 1200);
		d.untouchable = Math.max(d.untouchable, 20);
		d.stealth = 100;
		Combat.give(p, MobEffects.INVISIBILITY, 100, 0);
		Fx.afterimage(p.serverLevel(), p.position(), p.getYRot(), 0xB07CFF, 30);
		Fx.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 0.8f);
		Fx.system(p, "[Death's Shadow]", "The killing blow passes through your shadow. Back in 60 s.", Fx.PURPLE);
		Progress.sync(p);
		return false;
	}

	/** On a kill: Unbroken Edge, Shadow Rush. */
	public static void onKill(ServerPlayer p, PlayerData d) {
		if (has(d, Job.BLADE, 1)) {
			d.cooldown[Formulas.SKILL_A] = Math.max(0, d.cooldown[Formulas.SKILL_A] - 30);
			d.cooldown[Formulas.SKILL_B] = Math.max(0, d.cooldown[Formulas.SKILL_B] - 30);
			d.mana = Math.min(d.maxMana(), d.mana + 4);
		}
		if (has(d, Job.ASSASSIN, 0)) {
			Combat.give(p, MobEffects.MOVEMENT_SPEED, 60, 1);
			d.dashCooldown = 0;
		}
	}

	/** Spell Echo (Archmage Lv 40): maybe cast the same spell again, free, half a second later. */
	public static void afterSkill(ServerPlayer p, PlayerData d, int slot) {
		if (!has(d, Job.MAGE, 0) || (slot != Formulas.SKILL_A && slot != Formulas.SKILL_B) || p.getRandom().nextFloat() >= 0.2f) return;
		Fx.later(10, () -> {
			if (!p.isAlive() || p.isRemoved()) return;
			if (MageSkills.use(p, Progress.data(p), slot)) {
				Fx.bar(p, "Spell Echo!", 0xFF7AA8FF);
				Anims.play(p, Anims.forSkill(Progress.data(p), slot));
			}
		});
	}

	/** Arcane Mastery (Archmage Lv 80). */
	public static float skillDamageMult(ServerPlayer p) {
		return has(Progress.data(p), Job.MAGE, 2) ? 1.25f : 1f;
	}

	public static float cooldownMult(PlayerData d) {
		return has(d, Job.MAGE, 2) ? 0.8f : 1f;
	}

	public static void forget(ServerPlayer p) {
		INTENT_TARGET.remove(p.getUUID());
		INTENT_COUNT.remove(p.getUUID());
		DEATHS_SHADOW.remove(p.getUUID());
	}
}

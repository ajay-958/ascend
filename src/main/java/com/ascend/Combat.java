package com.ascend;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Damage rules, crits, backstabs, Limit Break, kill rewards and floating damage numbers. */
public final class Combat {
	private Combat() {}

	private static boolean applyingBonus = false;

	/** Kill combos: kills less than 5 seconds apart chain together for bonus XP and Gold. */
	private static final java.util.Map<java.util.UUID, int[]> COMBO = new java.util.HashMap<>();

	public static int combo(ServerPlayer p) {
		int[] c = COMBO.get(p.getUUID());
		return c == null || p.server.getTickCount() - c[0] > 100 ? 0 : c[1];
	}

	/** Last hit each player landed on a target, so killing blows can show a damage number too. */
	private static final java.util.WeakHashMap<LivingEntity, Float> LAST_HIT = new java.util.WeakHashMap<>();

	// ================================================================ damage rules

	/** Return false to cancel the damage. */
	public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
		Entity attacker = source.getEntity();
		if (DomainGuardians.blocks(victim, source)) return false; // the Infernal Champion's Bulwark
		if (MobStyles.blocks(victim, source)) return false;       // the Skeleton Warrior's shield
		if (victim instanceof ServerPlayer p) {
			PlayerData d = Progress.data(p);
			if (d.untouchable > 0) {
				if (d.dodgeWindow > 0 && attacker != p && (attacker == null || !Shadows.isShadow(attacker))
						&& (attacker instanceof LivingEntity || source.getDirectEntity() != null)) perfectDodge(p, d, attacker);
				return false;
			}
			if (source.is(DamageTypeTags.IS_FALL) && (d.overdrive > 0 || d.noFall > 0)) return false;
			if (attacker == p) return false;                       // your own Meteor etc.
			if (attacker != null && Shadows.isShadow(attacker)) return false; // shadows never hurt players
			if (attacker instanceof ServerPlayer && Party.together(p, attacker)) return false; // 2.32 no friendly fire
			if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile pr && Party.together(p, pr.getOwner())) return false;
			if (!Passives.allowFatal(p, d, amount)) return false;          // 2.29 Death's Shadow
		}
		if (Shadows.isShadow(victim)) {
			if (attacker instanceof Player) return false;          // players can't hurt shadows
			if (attacker != null && Shadows.isShadow(attacker)) return false;
		}
		if (attacker instanceof ServerPlayer && victim != attacker && !applyingBonus) LAST_HIT.put(victim, amount);
		return true;
	}

	/**
	 * 2.27 Perfect Dodge: an attack would have hit you during your dash's i-frames. Time slows for a moment (when that
	 * bothers nobody), the dash's mana comes back, and your next hit within 3 seconds is a guaranteed crit.
	 */
	private static void perfectDodge(ServerPlayer p, PlayerData d, Entity attacker) {
		d.dodgeWindow = 0; // once per dash
		d.perfectDodges++; // 2.36
		d.sureCrit = Math.max(d.sureCrit, 60);
		d.mana = Math.min(d.maxMana(), d.mana + Skills.DASH_COST);
		ServerLevel level = p.serverLevel();
		Fx.screen(p, Fx.SCREEN_PERFECT_DODGE, 1f);
		Fx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.6f);
		Fx.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.7f, 1.3f);
		Fx.afterimage(level, p.position(), p.getYRot(), 0x9FE8FF, 24);
		Vfx.ring(level, p.position().add(0, 0.1, 0), 2.2, 0x9FE8FF, 10);
		if (d.fxLevel == 0) Fx.bar(p, "PERFECT DODGE  -  next hit is a sure crit", 0xFF9FE8FF);
		TimeFx.slow(level, p.position(), p, 9f, 450, 350, 4000);
		Progress.sync(p);
	}

	/** Bosses for the 2.27 boss-kill moment (white flash, slow motion, letterbox). */
	public static boolean isBoss(LivingEntity e) {
		if (e instanceof EnderDragon || e instanceof net.minecraft.world.entity.boss.wither.WitherBoss) return true;
		Set<String> tags = e.getTags();
		return tags.contains(Monarchs.BOSS_TAG) || tags.contains(AbyssLairs.TAG) || tags.contains(HiddenBosses.TAG) || tags.contains(Rival.TAG)
				|| tags.contains("ascend_boss") || RealmBosses.isBoss(e) || Structures.isGuardian(e);
	}

	private static void bossKilled(ServerLevel level, LivingEntity dead) {
		Vec3 at = dead.position();
		ServerPlayer slowFor = null;
		for (ServerPlayer p : level.players()) {
			if (p.position().distanceTo(at) > 64) continue;
			Fx.screen(p, Fx.SCREEN_BOSS_KILL, 1f);
			Fx.letterbox(p, 36);
			if (slowFor == null) slowFor = p;
		}
		if (slowFor != null) TimeFx.slow(level, at, null, 6f, 1100, 500, 0);
	}

	public static void afterDamage(LivingEntity target, DamageSource source, float baseDamage, float taken, boolean blocked) {
		if (applyingBonus) return;
		// 2.26: a boss's melee swing draws a slash through its target (lands with the swing clip's hit frame)
		if (taken > 0 && source.getDirectEntity() instanceof net.minecraft.world.entity.Mob boss && source.getDirectEntity() == source.getEntity()
				&& boss.getMaxHealth() >= 300 && !Shadows.isShadow(boss) && target.level() instanceof ServerLevel bl) {
			Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0);
			Vec3 dir = target.position().subtract(boss.position());
			Vfx.slash(bl, at.subtract(dir.normalize().scale(0.6)), dir, 1.6 + boss.getBbWidth() * 0.4, 0.3 + bl.random.nextDouble() * 0.5, 0xFF7A5A);
			Vfx.hit(bl, at, 0xFFB090, 0.9);
		}
		// 2.24: the Ender Dragon's hits grow with the strength of the hunters it fights
		if (taken > 0 && target instanceof ServerPlayer && source.getEntity() instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon && !target.isDeadOrDying()) {
			float extra = taken * (DragonFight.damageMult(dragon) - 1f);
			if (extra > 0) {
				applyingBonus = true;
				try {
					target.invulnerableTime = 0;
					target.hurt(source, extra);
				} finally {
					applyingBonus = false;
				}
			}
		}
		if (taken > 0) { // mob fighting styles (on-hit and on-hurt tricks)
			if (source.getEntity() instanceof net.minecraft.world.entity.Mob attacker && attacker != target) MobStyles.onHit(attacker, target, source);
			if (target instanceof net.minecraft.world.entity.Mob mob) MobStyles.onHurt(mob, source);
			HiddenBosses.onHurt(target, source);
		}

		// 2.29 Monarch's Command: shadows hit 25% harder
		if (taken > 0 && !Passives.passiveHit && source.getEntity() != null && Shadows.isShadow(source.getEntity()) && !target.isDeadOrDying()) {
			float m = Passives.shadowHitBonus(Shadows.owner(source.getEntity()));
			if (m > 0) {
				applyingBonus = true;
				try {
					target.invulnerableTime = 0;
					target.hurt(source, taken * m);
				} finally {
					applyingBonus = false;
				}
			}
		}

		// 2.31 battle music: a boss hit a player, or a player hit a boss
		if (taken > 0) {
			if (target instanceof ServerPlayer pv && source.getEntity() instanceof LivingEntity att && !(att instanceof Player) && isBoss(att)) Music.bossContact(pv, att);
			if (source.getEntity() instanceof ServerPlayer pa && !(target instanceof Player) && isBoss(target)) Music.bossContact(pa, target);
			// 2.32 world boss damage shares (a shadow's damage counts for its owner)
			if (target.getTags().contains(WorldBoss.TAG)) {
				ServerPlayer who = source.getEntity() instanceof ServerPlayer sp ? sp : source.getEntity() != null && Shadows.isShadow(source.getEntity()) ? Shadows.owner(source.getEntity()) : null;
				if (who != null) WorldBoss.recordDamage(who, target, taken);
			}
		}

		if (target instanceof ServerPlayer victim && taken > 0) {
			Passives.onTaken(victim, Progress.data(victim), taken); // 2.29 Mana Shield, Shadow Guard
			Skills.checkLimitBreak(victim);
			if (!(source.getEntity() instanceof ServerPlayer)) Ultimates.onTaken(victim, Progress.data(victim), taken);
		}

		if (!(source.getEntity() instanceof ServerPlayer p) || target == p || taken <= 0 || Passives.passiveHit) return;
		PlayerData d = Progress.data(p);
		float bonus = 0;
		String label = "";
		boolean crit = false;

		if (d.stealth > 0) {
			bonus += 2.0f; // triple damage
			label = "AMBUSH ";
			d.stealth = 0;
			p.removeEffect(MobEffects.INVISIBILITY);
		}
		if (d.job() == Job.ASSASSIN && (isBehind(p, target) || d.awaken > 0)) {
			bonus += 0.8f;
			if (label.isEmpty()) label = "BACKSTAB ";
		}
		if (d.sureCrit > 0 || p.getRandom().nextFloat() < Formulas.critChance(Formulas.stat(d, 4)) + Ultimates.bonusCrit(d)) {
			bonus += Passives.critBonus(d) + Formulas.critDamage(Formulas.stat(d, 4)); // +50% (Sword Saint +100%), + Sense
			crit = true;
			d.sureCrit = 0;
			if (label.isEmpty()) label = "CRIT ";
		}
		bonus += Passives.onHitBonus(p, d, target, source); // 2.29 Sword Intent, Sovereign
		if (crit) Fx.screen(p, Fx.SCREEN_CRIT, Math.min(1f, 0.45f + taken * 1.5f / Math.max(1f, target.getMaxHealth())));

		float total = taken;
		if (bonus > 0 && !target.isDeadOrDying()) {
			float extra = taken * bonus;
			applyingBonus = true;
			try {
				target.invulnerableTime = 0;
				target.hurt(source, extra);
			} finally {
				applyingBonus = false;
			}
			total += extra;
			p.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 15, 0.3, 0.3, 0.3, 0.2);
		}
		damageNumber(p.serverLevel(), target, total, crit || !label.isEmpty(), label);
		if (crit) {
			Passives.onCrit(p, d, target, total);
			d.critsLanded++; // 2.36
		}
		Ultimates.onDealt(p, d, total);
		Ultimates.onMelee(p, d, target, total);
	}

	private static boolean isBehind(Entity attacker, LivingEntity target) {
		Vec3 look = target.getLookAngle();
		Vec3 toAttacker = attacker.position().subtract(target.position()).normalize();
		return look.x * toAttacker.x + look.z * toAttacker.z < -0.3;
	}

	// ================================================================ kills

	public static void afterDeath(LivingEntity dead, DamageSource source) {
		Instances.onDeath(dead);
		Rival.onDeath(dead, source);
		Monarchs.onDeath(dead, source);
		RealmBosses.onDeath(dead, source);
		DragonFight.onDeath(dead);
		WorldBoss.onDeath(dead);
		HunterParties.onDeath(dead, source);
		if (!(dead instanceof Player) && !Shadows.isShadow(dead) && isBoss(dead) && dead.level() instanceof ServerLevel bl) bossKilled(bl, dead);
		Float lastHit = LAST_HIT.remove(dead);
		if (lastHit != null && !applyingBonus && source.getEntity() instanceof ServerPlayer && dead.level() instanceof ServerLevel level) {
			damageNumber(level, dead, lastHit, true, "KO ");
		}

		if (dead instanceof ServerPlayer p) {
			Shadows.recallAll(p, false);
			Difficulty.onPlayerDeath(p); // 2.39 Hardcore
			return;
		}

		Entity src = source.getEntity();
		ServerPlayer killer = null;
		float share = 1f;
		if (src instanceof ServerPlayer sp) killer = sp;
		else if (src != null && Shadows.isShadow(src)) {
			killer = Shadows.owner(src);
			share = 0.6f;
			if (!Shadows.isShadow(dead) && !(dead instanceof Player)) Shadows.onShadowKill(src, dead, killer); // 2.25: shadow XP
		}
		if (killer == null || Shadows.isShadow(dead) || dead instanceof Player) return;

		PlayerData d = Progress.data(killer);
		boolean monster = dead instanceof Enemy;
		float mult = share;
		if (dead.getTags().contains(Elites.TAG)) {
			mult *= 3;
			d.eliteKills++; // 2.36
		}
		if (dead.getTags().contains(GateTouched.TAG)) {
			mult *= 1.5f; // 2.30
			d.touchedKills++;
			if (dead instanceof net.minecraft.world.entity.Mob m) GateTouched.onDeath(m);
		}
		if (dead.getTags().contains(Instances.MOB_TAG)) mult *= 2;
		if (dead.getTags().contains(Abyss.TAG)) mult *= 3;
		if (dead.getTags().contains(Monarchs.TAG)) mult *= 5;
		mult *= Gear.xpMult(d, Abyss.isAbyss(dead.level()));
		mult *= RedMoon.onKill(killer, dead);
		mult *= Difficulty.rewards(killer); // 2.39
		boolean vanillaDim = !Abyss.isAbyss(dead.level()) && !Monarchs.isRealm(dead.level()) && !Instances.isDungeon(dead.level());
		if (vanillaDim) mult *= Math.max(Formulas.vanillaXpFactor(d.level), dead.getTags().contains(Elites.TAG) ? 0.5f : 0f);

		int now = killer.server.getTickCount();
		int[] combo = COMBO.computeIfAbsent(killer.getUUID(), k -> new int[]{0, 0});
		combo[1] = now - combo[0] <= 100 ? combo[1] + 1 : 1;
		combo[0] = now;
		if (combo[1] > d.bestCombo) d.bestCombo = combo[1];
		mult *= 1 + Math.min(0.5f, (combo[1] - 1) * 0.03f);

		int xp = Math.round(Formulas.killXp(dead.getMaxHealth(), monster) * mult);
		int gold = Math.round(Formulas.killGold(dead.getMaxHealth()) * mult);
		if (monster) {
			d.kills++;
			Quests.onKill(killer);
			Tutorial.event(killer, Tutorial.Ev.KILL);
			Passives.onKill(killer, d);
			HunterAssociation.onKill(killer, dead);
		}
		if (dead instanceof EnderDragon) d.dragonSlain = true;
		if (d.job() == Job.SHADOW) Shadows.recordCorpse(killer, dead);
		Ultimates.onKill(killer, d);
		Abyss.onKill(killer, dead);
		Monarchs.onKill(killer, dead);
		Drops.onKill(killer, dead);

		Progress.giveGold(killer, gold);
		Fx.bar(killer, "+" + xp + " XP  +" + gold + " Gold" + (combo[1] >= 2 ? "   COMBO x" + combo[1] : ""), combo[1] >= 10 ? Fx.RED : Fx.GOLD);
		if (combo[1] == 10 || combo[1] == 20 || combo[1] == 50) {
			Fx.sound(killer, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.8f);
			Fx.system(killer, "[" + combo[1] + " KILL COMBO]", "XP and Gold bonus +" + Math.round(Math.min(0.5f, (combo[1] - 1) * 0.03f) * 100) + "%", Fx.RED);
		}
		Progress.giveXp(killer, xp);
		Party.shareKill(killer, xp, gold); // 2.32
		Progress.checkTitles(killer);
	}

	// ================================================================ targeting helpers for skills

	/** Area skills only hit monsters, plus anything that is currently attacking you (so your farm animals are safe). */
	public static boolean isHostile(ServerPlayer p, Entity e) {
		if (isFriendly(p, e)) return false;
		if (e instanceof Enemy) return true;
		return e instanceof net.minecraft.world.entity.Mob m && m.getTarget() == p;
	}

	/** Things skills should never hit. */
	public static boolean isFriendly(ServerPlayer p, Entity e) {
		if (e == p || !e.isAlive()) return true;
		if (e instanceof Player) return true;
		if (Shadows.isShadow(e)) return true;
		if (e instanceof TamableAnimal t && t.isTame()) return true;
		if (e instanceof AbstractVillager || e instanceof IronGolem || e instanceof ArmorStand) return true;
		return false;
	}

	public static List<LivingEntity> enemiesNear(ServerPlayer p, Vec3 center, double radius) {
		AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius, center.x + radius, center.y + radius, center.z + radius);
		List<LivingEntity> list = p.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
				e -> isHostile(p, e) && e.position().distanceTo(center) <= radius);
		list.sort(Comparator.comparingDouble(e -> e.position().distanceTo(center)));
		return list;
	}

	/** The enemy the player is looking at, up to range blocks away (walls block it). */
	public static LivingEntity lookTarget(ServerPlayer p, double range) {
		Vec3 start = p.getEyePosition();
		Vec3 end = lookBlock(p, range);
		AABB box = new AABB(start, end).inflate(1.5);
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, box, e -> !isFriendly(p, e))) {
			Optional<Vec3> hit = e.getBoundingBox().inflate(0.4).clip(start, end);
			if (hit.isPresent()) {
				double dist = start.distanceTo(hit.get());
				if (dist < bestDist) {
					bestDist = dist;
					best = e;
				}
			}
		}
		return best;
	}

	/** Where the player's view ray hits a block (or the max range point). */
	public static Vec3 lookBlock(ServerPlayer p, double range) {
		Vec3 start = p.getEyePosition();
		Vec3 end = start.add(p.getLookAngle().scale(range));
		HitResult hit = p.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
	}

	/** Deal skill damage credited to the player (triggers crits, numbers and kill rewards). */
	/** True while a skill (not a plain sword swing) is dealing damage. */
	public static boolean inSkill;

	public static void skillDamage(ServerPlayer p, LivingEntity target, float amount) {
		if (!target.isAlive()) return;
		target.invulnerableTime = 0;
		boolean was = inSkill;
		inSkill = true;
		try {
			target.hurt(p.damageSources().playerAttack(p), amount * Passives.skillDamageMult(p)); // 2.29 Arcane Mastery
		} finally {
			inSkill = was;
		}
	}

	public static void give(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int amplifier) {
		e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true));
	}

	// ================================================================ floating damage numbers

	public static final String NUMBER_TAG = "ascend_dmg";
	private static final List<Display.TextDisplay> NUMBERS = new ArrayList<>();
	private static final List<int[]> NUMBER_AGE = new ArrayList<>();
	private static final Set<Entity> LIVE = Collections.newSetFromMap(new IdentityHashMap<>());

	public static void damageNumber(ServerLevel level, LivingEntity target, float amount, boolean special, String label) {
		Display.TextDisplay td = EntityType.TEXT_DISPLAY.create(level);
		if (td == null) return;
		String number = amount >= 10 ? String.valueOf(Math.round(amount)) : String.format("%.1f", amount);
		String color = special ? "#FFC94A" : "#FFFFFF";

		CompoundTag tag = new CompoundTag();
		tag.putString("text", "{\"text\":\"" + label + number + "\",\"color\":\"" + color + "\",\"bold\":true}");
		tag.putString("billboard", "center");
		tag.putString("alignment", "center"); // always set: vanilla logs an error when it's missing
		tag.putInt("background", 0);
		tag.putBoolean("shadow", true);
		tag.putInt("teleport_duration", 2);
		float scale = special ? 1.6f : 1.2f;
		CompoundTag transform = new CompoundTag();
		transform.put("translation", floats(0, 0, 0));
		transform.put("left_rotation", floats(0, 0, 0, 1));
		transform.put("right_rotation", floats(0, 0, 0, 1));
		transform.put("scale", floats(scale, scale, scale));
		tag.put("transformation", transform);
		td.load(tag);

		double jx = (level.random.nextDouble() - 0.5) * 0.6, jz = (level.random.nextDouble() - 0.5) * 0.6;
		td.setPos(target.getX() + jx, target.getY() + target.getBbHeight() + 0.3, target.getZ() + jz);
		td.addTag(NUMBER_TAG);
		LIVE.add(td);
		NUMBERS.add(td);
		NUMBER_AGE.add(new int[]{0});
		level.addFreshEntity(td);
	}

	private static ListTag floats(float... values) {
		ListTag list = new ListTag();
		for (float v : values) list.add(FloatTag.valueOf(v));
		return list;
	}

	static void tickNumbers() {
		Iterator<Display.TextDisplay> it = NUMBERS.iterator();
		Iterator<int[]> ages = NUMBER_AGE.iterator();
		while (it.hasNext()) {
			Display.TextDisplay td = it.next();
			int[] age = ages.next();
			age[0]++;
			if (age[0] > 20 || td.isRemoved()) {
				td.discard();
				LIVE.remove(td);
				it.remove();
				ages.remove();
			} else {
				td.setPos(td.getX(), td.getY() + 0.06, td.getZ());
			}
		}
	}

	/** Damage numbers left over from a crash or quit are removed when their chunk loads. */
	static boolean isStrayNumber(Entity e) {
		return e instanceof Display.TextDisplay && e.getTags().contains(NUMBER_TAG) && !LIVE.contains(e);
	}

	static void playHitSound(ServerPlayer p) {
		Fx.sound(p, SoundEvents.PLAYER_ATTACK_CRIT, 0.6f, 1.2f);
	}
}

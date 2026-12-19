package com.ascend;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.39: difficulty, chosen per player. Monsters near you (and in your Gates; in a party, the leader's choice) get
 * more or less health, the damage monsters deal to you is scaled, and rewards follow your choice. Hardcore is
 * Monarch with one life: dying resets your System.
 */
public final class Difficulty {
	private Difficulty() {}

	public static final String[] NAMES = {"Easy", "Normal", "Hard", "Monarch"};
	public static final int[] COLORS = {0xFF6BFF8E, 0xFF4FC3F7, 0xFFFFA040, 0xFFFF3C5A};
	static final float[] HP = {0.7f, 1f, 1.5f, 2.2f};
	static final float[] DMG = {0.6f, 1f, 1.4f, 1.9f};
	static final float[] REWARD = {0.8f, 1f, 1.3f, 1.7f};
	static final float[] ELITE = {0.6f, 1f, 1.4f, 1.8f};
	static final float[] RED = {0.6f, 1f, 1.5f, 2f};
	static final String DONE = "ascend_diff";
	/** The source of the hit being processed (set by LivingHurtMixin). */
	public static net.minecraft.world.damagesource.DamageSource lastSource;

	/** Not chosen yet counts as Normal. */
	public static int of(ServerPlayer p) {
		int d = Progress.data(p).difficulty;
		return d < 0 ? 1 : Math.min(3, d);
	}

	public static float damageTaken(ServerPlayer p) {
		return DMG[of(p)];
	}

	public static float rewards(ServerPlayer p) {
		return REWARD[of(p)];
	}

	public static float eliteChance(ServerPlayer p) {
		return p == null ? 1f : ELITE[of(p)];
	}

	public static float redGateChance(ServerPlayer p) {
		return RED[of(p)];
	}

	public static boolean keepsInventory(ServerPlayer p) {
		return Progress.data(p).difficulty == 0;
	}

	// ------------------------------------------------------------------ choosing

	/** From the client: value = level (0-3), +8 for Hardcore (first choice only). */
	public static void choose(ServerPlayer p, int value) {
		PlayerData d = Progress.data(p);
		int level = Math.max(0, Math.min(3, value & 7));
		boolean hardcore = (value & 8) != 0;
		long day = p.server.overworld().getDayTime() / 24000L;
		if (d.difficulty < 0) {
			d.difficulty = hardcore ? 3 : level;
			d.hardcore = hardcore;
			d.difficultyDay = day;
			String name = hardcore ? "Hardcore (Monarch, one life)" : NAMES[d.difficulty];
			Fx.system(p, "[System] Difficulty set: " + name, hardcore ? "If you die, your System resets. Good luck, Hunter."
					: "You can change it in Settings, once per in-game day.", COLORS[d.difficulty]);
		} else if (d.hardcore) {
			Fx.chat(p, "[System] Hardcore is locked. It can't be changed.", Fx.RED);
		} else if (level != d.difficulty) {
			if (day <= d.difficultyDay && p.server.overworld().getDayTime() >= 0) {
				long left = 24000L - p.server.overworld().getDayTime() % 24000L;
				Fx.chat(p, "[System] You can change difficulty again in " + (left / 1200 + 1) + " min (once per in-game day).", Fx.RED);
			} else {
				d.difficulty = level;
				d.difficultyDay = day;
				Fx.chat(p, "[System] Difficulty changed to " + NAMES[level] + ". Monsters that spawn from now on follow it.", COLORS[level]);
			}
		}
		Progress.sync(p);
	}

	// ------------------------------------------------------------------ monsters

	private static final List<Mob> PENDING = new ArrayList<>();

	/** On spawn/load: scaled one tick later, once whatever spawned it has finished setting its health. */
	public static void onLoad(Entity e, ServerLevel level) {
		if (!(e instanceof Mob mob) || e.getTags().contains(DONE) || Shadows.isShadow(e)) return;
		if (!(e instanceof Enemy) && !Combat.isBoss(mob)) return;
		PENDING.add(mob);
	}

	public static void tick(net.minecraft.server.MinecraftServer server) {
		if (server.getTickCount() % 100 == 0) {   // monsters that loaded while nobody was near get scaled once someone arrives
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48),
						m -> !m.getTags().contains(DONE) && (m instanceof Enemy || Combat.isBoss(m)) && !Shadows.isShadow(m))) {
					if (!PENDING.contains(m)) PENDING.add(m);
				}
			}
		}
		if (PENDING.isEmpty()) return;
		List<Mob> now = new ArrayList<>(PENDING);
		PENDING.clear();
		for (Mob mob : now) {
			if (!mob.isAlive() || mob.getTags().contains(DONE) || !(mob.level() instanceof ServerLevel level)) continue;
			ServerPlayer ref = reference(level, mob);
			if (ref == null) continue;   // nobody near: decided the next time it loads near someone
			mob.addTag(DONE);
			int diff = of(ref);
			float before = mob.getMaxHealth(), ratio = mob.getHealth() / Math.max(1f, before);
			// 2.40: level scaling. Content is made for its zone's level; past that, it grows with yours.
			float lvl = levelScale(mob, level, Progress.data(ref).level);
			if (lvl > 1.001f) {
				Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("lvl_hp"), lvl - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				mob.addTag(LVL_TAG + Math.round(lvl * 100));
			}
			if (diff != 1)
				Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("diff_hp"), HP[diff] - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			else {
				mob.setHealth(mob.getMaxHealth() * Math.min(1f, ratio));
				continue;
			}
			if (diff == 3 && Combat.isBoss(mob)) {   // Monarch: bosses are also quicker and harder to push around
				Progress.set(mob, Attributes.MOVEMENT_SPEED, Ascend.id("diff_speed"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
				Progress.set(mob, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("diff_kb"), 0.3, AttributeModifier.Operation.ADD_VALUE);
			}
			mob.setHealth(mob.getMaxHealth() * Math.min(1f, ratio));
		}
	}

	// ------------------------------------------------------------------ 2.40 level scaling

	static final String LVL_TAG = "ascend_lvl_";

	/** Strength for a level: x1 up to Lv 10, then +5% per level (Lv 30 x2, Lv 60 x3.5, Lv 100 x5.5). */
	public static float curve(int level) {
		return Math.max(1f, 0.5f + 0.05f * level);
	}

	/** The level each place is made for (its floor). Gate/Red Moon/camp monsters already follow your rank up to S. */
	static int zoneFloor(Mob mob, ServerLevel level) {
		var hp = mob.getAttribute(Attributes.MAX_HEALTH);
		if (Instances.isDungeon(level) || hp != null && (hp.getModifier(Ascend.id("break_hp")) != null
				|| hp.getModifier(Ascend.id("camp_hp")) != null || hp.getModifier(Ascend.id("redmoon_hp")) != null)) return 60;
		if (Monarchs.isRealm(level)) return 70;
		if (Abyss.isAbyss(level)) return 40;
		if (level.dimension() == net.minecraft.world.level.Level.END) return 35;
		if (level.dimension() == net.minecraft.world.level.Level.NETHER) return 20;
		return 1;
	}

	/** HP multiplier for a monster near a player of this level. 1 while you're at or below the zone's level. */
	static float levelScale(Mob mob, ServerLevel level, int playerLevel) {
		if (mob.getTags().contains(WorldBoss.TAG) || mob.getTags().contains(Rival.TAG) || RiftThrone.isThrone(level)) return 1f;
		int floor = zoneFloor(mob, level);
		return curve(Math.max(playerLevel, floor)) / curve(floor);
	}

	/** The damage side of level scaling: about half as steep as the HP side (x2.25 at x3.5 HP). */
	public static float levelDamage(Entity attacker) {
		for (String t : attacker.getTags()) {
			if (t.startsWith(LVL_TAG)) {
				try {
					float hp = Integer.parseInt(t.substring(LVL_TAG.length())) / 100f;
					return 1f + (hp - 1f) * 0.5f;
				} catch (NumberFormatException ignored) {
					return 1f;
				}
			}
		}
		return 1f;
	}

	/** Whose difficulty a monster follows: the nearest player; in a Gate, that player's party leader. */
	static ServerPlayer reference(ServerLevel level, Mob mob) {
		ServerPlayer best = null;
		double bestD = 96 * 96;
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator()) continue;
			double dd = p.distanceToSqr(mob);
			if (dd < bestD) {
				bestD = dd;
				best = p;
			}
		}
		if (best != null && Instances.isDungeon(level)) {
			ServerPlayer leader = Party.leader(best);
			if (leader != null) return leader;
		}
		return best;
	}

	/** Called from Combat.allowDamage: a monster's hit on a player, scaled to that player's difficulty. */
	public static float scaleHit(ServerPlayer victim, Entity attacker) {
		if (!(attacker instanceof LivingEntity) || attacker instanceof Player || Shadows.isShadow(attacker)) return 1f;
		return damageTaken(victim) * levelDamage(attacker);
	}

	// ------------------------------------------------------------------ hardcore

	/** Hardcore death: the System resets (achievements stay). Called when a player dies. */
	public static void onPlayerDeath(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (!d.hardcore) return;
		PlayerData fresh = new PlayerData();
		fresh.difficulty = 3;
		fresh.hardcore = true;
		fresh.difficultyDay = d.difficultyDay;
		fresh.achievements.addAll(d.achievements);
		fresh.fxLevel = d.fxLevel;
		fresh.options = d.options;
		fresh.tutStep = Tutorial.DONE;
		fresh.tutSkipped = true;
		fresh.hardcoreDeaths = d.hardcoreDeaths + 1;
		p.setAttached(Ascend.DATA, fresh);
		Component msg = Component.literal("[System] " + p.getName().getString() + " fell on Hardcore at Lv " + d.level + ". Their System has been reset.")
				.withStyle(ChatFormatting.DARK_RED);
		p.server.getPlayerList().broadcastSystemMessage(msg, false);
	}
}

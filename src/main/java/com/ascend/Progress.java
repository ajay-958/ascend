package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** XP, levels, stat points, titles and syncing the player's status to their client. */
public final class Progress {
	private Progress() {}

	public static PlayerData data(ServerPlayer p) {
		return p.getAttachedOrCreate(Ascend.DATA);
	}

	// ================================================================ XP and levels

	public static void giveXp(ServerPlayer p, int amount) {
		if (amount <= 0) return;
		PlayerData d = data(p);
		d.xp += amount;
		int startLevel = d.level;
		while (d.xp >= Formulas.xpToNext(d.level)) {
			d.xp -= Formulas.xpToNext(d.level);
			d.level++;
			d.points += Formulas.POINTS_PER_LEVEL;
		}
		if (d.level > startLevel) onLevelUp(p, d, startLevel);
		sync(p);
	}

	public static void giveGold(ServerPlayer p, int amount) {
		data(p).gold += Math.max(0, amount);
	}

	private static void onLevelUp(ServerPlayer p, PlayerData d, int from) {
		applyStats(p);
		p.setHealth(p.getMaxHealth()); // anime rule: leveling up fully restores you
		d.mana = d.maxMana();

		Fx.sound(p, SoundEvents.PLAYER_LEVELUP, 1f, 1f);
		Fx.particles(p.serverLevel(), ParticleTypes.TOTEM_OF_UNDYING, p.position().add(0, 1, 0), 60, 0.6, 0.4);
		int gained = d.level - from;
		Fx.system(p, "[Level Up!]", "You have reached Level " + d.level + ". +" + gained * Formulas.POINTS_PER_LEVEL + " stat points.", Fx.GOLD);

		int oldRank = Formulas.rankIndex(from), newRank = Formulas.rankIndex(d.level);
		if (newRank > oldRank) {
			String rank = Formulas.RANKS[newRank];
			Fx.system(p, "[Rank Up]", "You are now a " + rank + " Hunter.", Formulas.RANK_COLOR[newRank]);
			bigTitle(p, rank, "The System acknowledges your growth", Formulas.RANK_COLOR[newRank]);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
		}

		// every 10 levels past the base, bosses reawaken a star stronger (and the Monarchs' thrones reopen)
		int oldM = Formulas.awakening(from, Formulas.MONARCH_BASE_LEVEL), newM = Formulas.awakening(d.level, Formulas.MONARCH_BASE_LEVEL);
		if (newM > oldM) {
			AscendWorld w = AscendWorld.get(p.server);
			for (int i = 0; i < 3; i++) w.throne(i).nextSpawn = 0;
			w.setDirty();
			Fx.system(p, "[Reawakening \u2605" + newM + "]", "Your power grew, and so did theirs. The three Monarchs return at \u2605" + newM + ".", 0xFFFFD27A);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.4f, 1.4f);
		}
		int oldG = Formulas.awakening(from, Formulas.GATE_S_BASE_LEVEL), newG = Formulas.awakening(d.level, Formulas.GATE_S_BASE_LEVEL);
		if (newG > oldG) Fx.system(p, "[Reawakening]", "S-Rank Gates now open at \u2605" + newG + ". Bigger bosses, bigger rewards.", 0xFFFF6B6B);
		if (d.level >= Formulas.RIVAL_BASE_LEVEL + 10 && d.level / 10 > from / 10)
			Fx.chat(p, "[Hunter News] Ren Kurogane has grown stronger. He will come for you again.", Fx.BLUE);

		if (crossed(from, d.level, Formulas.OVERWORLD_XP_LEVEL + 1))
			Fx.system(p, "[System] The Overworld can no longer challenge you",
					"XP from Overworld, Nether and End monsters now drops quickly. Grind in The Abyss and Gates.", Fx.PURPLE);
		if (crossed(from, d.level, Formulas.OVERDRIVE_LEVEL))
			Fx.system(p, "[New Skill Acquired]", "Overdrive: press R for a burst of speed.", Fx.GREEN);
		int oldTier = Formulas.overdriveTier(from), newTier = Formulas.overdriveTier(d.level);
		if (oldTier > 0 && newTier > oldTier)
			Fx.system(p, "[Skill Upgraded]", "Overdrive " + Formulas.roman(newTier) + ": " + Formulas.overdriveEffects(newTier) + ".", Fx.GREEN);
		if (crossed(from, d.level, Formulas.JOB_CHANGE_LEVEL) && d.job() == Job.NONE)
			Fx.system(p, "[Job Change Quest]", "You are ready to choose a class. Open Status (V) and press Job Change.", Fx.PURPLE);
		if (crossed(from, d.level, Formulas.SKILL_B_LEVEL) && d.job() != Job.NONE)
			Fx.system(p, "[New Skill Acquired]", d.job().skillNames[1] + " (X key).", Fx.GREEN);
		if (crossed(from, d.level, Formulas.LIMIT_BREAK_LEVEL))
			Fx.system(p, "[Passive Unlocked] Limit Break", "Below 25% health you awaken: Strength II, Speed II, Regeneration.", Fx.RED);
		if (crossed(from, d.level, Formulas.ULTIMATE_LEVEL) && d.job() != Job.NONE)
			Fx.system(p, "[Ultimate Unlocked]", d.job().skillNames[2] + " (C key).", Fx.GOLD);
		if (crossed(from, d.level, Formulas.AUTHORITY_LEVEL))
			Fx.system(p, "[New Skill Acquired]", "Ruler's Authority (B key): lift and slam your enemies.", Fx.GREEN);

		Passives.onLevelUp(p, d, from);
		WorldBoss.checkCycle(p, d); // 2.35: the Calamity returns every few levels
		Abyss.giveKeyIfEarned(p);
		Monarchs.giveKeyIfEarned(p);
		checkTitles(p);
	}

	private static boolean crossed(int from, int to, int level) {
		return from < level && to >= level;
	}

	public static void bigTitle(ServerPlayer p, String title, String subtitle, int color) {
		p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 15));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title).withStyle(s -> s.withColor(color & 0xFFFFFF).withBold(true))));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
	}

	// ================================================================ titles

	public static void checkTitles(ServerPlayer p) {
		PlayerData d = data(p);
		boolean changed = false;
		for (Titles.Title t : Titles.ALL) {
			if (!d.titles.contains(t.id()) && t.earned().test(d)) {
				d.titles.add(t.id());
				Fx.system(p, "[Title Acquired] " + t.name(), Titles.bonusText(t) + ". Equip it in Status > Titles.", Fx.GOLD);
				Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.3f);
				if (d.title.isEmpty()) d.title = t.id();
				changed = true;
			}
		}
		if (changed) {
			applyStats(p);
			sync(p);
		}
	}

	public static void equipTitle(ServerPlayer p, String id) {
		PlayerData d = data(p);
		if (!id.isEmpty() && !d.titles.contains(id)) return;
		d.title = id;
		applyStats(p);
		sync(p);
	}

	// ================================================================ stats

	/** 2.28: the Settings screen and tutorial events (see Payloads.SetOption). */
	public static void setOption(ServerPlayer p, int key, int value) {
		PlayerData d = data(p);
		switch (key) {
			case 0 -> d.fxLevel = Math.max(0, Math.min(3, value));
			case 1 -> d.options = value & 63;
			case 2 -> Tutorial.control(p, value);
			case 3 -> Tutorial.event(p, value == 0 ? Tutorial.Ev.OPEN_STATUS : Tutorial.Ev.OPEN_GUIDE);
			case 4 -> {
				Difficulty.choose(p, value); // 2.39
				return;
			}
			default -> { }
		}
		sync(p);
	}

	public static void spendPoints(ServerPlayer p, int stat, int amount) {
		PlayerData d = data(p);
		if (stat < 0 || stat > 4 || amount <= 0) return;
		int spend = Math.min(amount, d.points);
		if (spend == 0) return;
		d.points -= spend;
		d.addStat(stat, spend);
		applyStats(p);
		Fx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.2f);
		sync(p);
	}

	/** Spend all points on a build that suits your class (stat order cycles: 0 STR, 1 AGI, 2 VIT, 3 INT, 4 SENSE). */
	public static void autoAssign(ServerPlayer p) {
		PlayerData d = data(p);
		if (d.points <= 0) return;
		int[] pattern = switch (d.job()) {
			case BLADE -> new int[]{0, 0, 1, 2, 0, 1, 4, 2, 0, 1};
			case MAGE -> new int[]{3, 3, 2, 3, 4, 3, 2, 3, 1, 3};
			case ASSASSIN -> new int[]{1, 4, 0, 1, 4, 1, 0, 2, 1, 4};
			case SHADOW -> new int[]{3, 2, 0, 3, 2, 3, 0, 2, 3, 1};
			default -> new int[]{0, 1, 2, 3, 4};
		};
		int start = d.spentPoints();
		int n = d.points;
		for (int i = 0; i < n; i++) d.addStat(pattern[(start + i) % pattern.length], 1);
		d.points = 0;
		applyStats(p);
		Fx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.4f);
		Fx.bar(p, "Auto-assigned " + n + " points for a " + (d.job() == Job.NONE ? "balanced" : d.job().displayName) + " build", Fx.BLUE);
		sync(p);
	}

	public static void respec(ServerPlayer p) {
		PlayerData d = data(p);
		d.points += d.spentPoints();
		d.str = d.agi = d.vit = d.intel = d.sense = 0;
		applyStats(p);
		Fx.system(p, "[System]", "All stat points have been refunded.", Fx.BLUE);
		sync(p);
	}

	private static final ResourceLocation STR_ID = Ascend.id("strength");
	private static final ResourceLocation AGI_ID = Ascend.id("agility_speed");
	private static final ResourceLocation AGI_ATK_ID = Ascend.id("agility_attack_speed");
	static final ResourceLocation VIT_ID = Ascend.id("vitality");
	private static final ResourceLocation SENSE_ID = Ascend.id("sense");
	private static final ResourceLocation JOB_DMG_ID = Ascend.id("job_damage");
	private static final ResourceLocation JOB_ATK_ID = Ascend.id("job_attack_speed");
	private static final ResourceLocation JOB_SPD_ID = Ascend.id("job_speed");

	/** Turn stats into real attribute bonuses. Saved with the player so health isn't lost when rejoining. */
	public static void applyStats(ServerPlayer p) {
		PlayerData d = data(p);
		int str = Formulas.stat(d, 0), agi = Formulas.stat(d, 1), vit = Formulas.stat(d, 2), sense = Formulas.stat(d, 4);
		Job job = d.job();
		set(p, Attributes.ATTACK_DAMAGE, STR_ID, Formulas.strDamage(str), AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.MOVEMENT_SPEED, AGI_ID, Formulas.agiSpeed(agi), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(p, Attributes.ATTACK_SPEED, AGI_ATK_ID, Formulas.agiAttackSpeed(agi), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(p, Attributes.MAX_HEALTH, VIT_ID, Formulas.vitHealth(vit, d.level), AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.LUCK, SENSE_ID, sense * 0.1, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.ATTACK_DAMAGE, JOB_DMG_ID, job == Job.BLADE ? 0.15 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		set(p, Attributes.ATTACK_SPEED, JOB_ATK_ID, job == Job.BLADE ? 0.10 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(p, Attributes.MOVEMENT_SPEED, JOB_SPD_ID, job == Job.ASSASSIN ? 0.10 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
		if (d.mana > d.maxMana()) d.mana = d.maxMana();
	}

	public static void set(net.minecraft.world.entity.LivingEntity e, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation op) {
		AttributeInstance inst = e.getAttribute(attribute);
		if (inst == null) return;
		inst.removeModifier(id);
		if (amount != 0) inst.addPermanentModifier(new AttributeModifier(id, amount, op));
	}

	// ================================================================ sync

	public static void sync(ServerPlayer p) {
		CompoundTag tag = new CompoundTag();
		tag.put("data", data(p).toTag());
		CompoundTag gate = Gates.nearestInfo(p);
		if (gate != null) tag.put("gate", gate);
		CompoundTag inst = Instances.info(p);
		if (inst != null) tag.put("inst", inst);
		CompoundTag realm = Monarchs.info(p);
		if (realm != null) tag.put("realm", realm);
		tag.putLong("dayTime", p.server.overworld().getDayTime());
		tag.putBoolean("penalty", AscendWorld.get(p.server).penaltyEnabled);
		tag.putBoolean("redMoon", RedMoon.active(p.server));
		ServerPlayNetworking.send(p, new Payloads.Sync(tag));
	}
}

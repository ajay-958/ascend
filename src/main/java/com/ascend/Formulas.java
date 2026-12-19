package com.ascend;

/**
 * Every number in the mod lives here, shared by the server (which applies it)
 * and the client (which shows it). Tweak these to rebalance the game.
 *
 * Progression is tuned to be fast and fun: roughly Lv 10 in your first hour,
 * Lv 25 in an evening or two, and S-Rank without months of grinding.
 */
public final class Formulas {
	private Formulas() {}

	public static final int POINTS_PER_LEVEL = 5;

	// unlock levels
	public static final int OVERDRIVE_LEVEL = 5;
	public static final int JOB_CHANGE_LEVEL = 10;
	public static final int SKILL_B_LEVEL = 15;
	public static final int LIMIT_BREAK_LEVEL = 20;
	public static final int ULTIMATE_LEVEL = 25;
	public static final int AUTHORITY_LEVEL = 30;

	// skill slots
	public static final int OVERDRIVE = 0, SKILL_A = 1, SKILL_B = 2, ULTIMATE = 3, AUTHORITY = 4;
	public static final int SLOTS = 5;

	// ================================================================ leveling

	public static int xpToNext(int level) {
		return (int) Math.round(20 + 8 * level + 0.8 * level * level);
	}

	public static int killXp(float maxHealth, boolean monster) {
		double xp = 5 + maxHealth * 0.8;
		if (monster) xp *= 1.5;
		return Math.max(1, (int) Math.round(xp));
	}

	/** Past Lv 20 the vanilla dimensions stop paying: grind in The Abyss and Gates instead. */
	public static final int OVERWORLD_XP_LEVEL = 20;

	public static float vanillaXpFactor(int level) {
		if (level <= OVERWORLD_XP_LEVEL) return 1f;
		return (float) Math.max(0.1, Math.pow(0.85, level - OVERWORLD_XP_LEVEL));
	}

	public static int killGold(float maxHealth) {
		return Math.max(1, Math.round(maxHealth / 5f));
	}

	// ================================================================ Awakening (endless scaling)
	//
	// There is no level cap. Every 10 levels past a boss's base level, that boss "reawakens" one star
	// stronger (★2, ★3, ...): more health and damage, faster attacks, and bigger rewards.

	public static final int MONARCH_BASE_LEVEL = 50, GATE_S_BASE_LEVEL = 60, RIVAL_BASE_LEVEL = 60;

	/** 1 at the base level, +1 every 10 levels after it. */
	public static int awakening(int level, int baseLevel) {
		return 1 + Math.max(0, (level - baseLevel) / 10);
	}

	public static double tierHp(int tier) {
		return 1 + 0.4 * (tier - 1);
	}

	public static double tierDmg(int tier) {
		return 1 + 0.22 * (tier - 1);
	}

	public static double tierReward(int tier) {
		return 1 + 0.5 * (tier - 1);
	}

	/** " ★3" (nothing for ★1). */
	public static String stars(int tier) {
		return tier <= 1 ? "" : " \u2605" + tier;
	}

	public static String gateName(int rank, int tier) {
		return GATE_LETTER[rank] + "-Rank" + stars(tier);
	}

	// ================================================================ ranks

	public static final String[] RANKS = {"E-Rank", "D-Rank", "C-Rank", "B-Rank", "A-Rank", "S-Rank", "National Level"};
	public static final int[] RANK_LEVEL = {1, 8, 15, 25, 40, 60, 80};
	public static final int[] RANK_COLOR = {0xFFAAAAAA, 0xFF55FF55, 0xFF55AAFF, 0xFFAA55FF, 0xFFFF5555, 0xFFFFAA00, 0xFFFF55FF};

	public static int rankIndex(int level) {
		for (int i = RANKS.length - 1; i >= 0; i--) if (level >= RANK_LEVEL[i]) return i;
		return 0;
	}

	public static String rank(int level) {
		return RANKS[rankIndex(level)];
	}

	public static int rankColor(int level) {
		return RANK_COLOR[rankIndex(level)];
	}

	/** Gate ranks only go E..S (0..5). */
	public static final String[] GATE_LETTER = {"E", "D", "C", "B", "A", "S"};

	public static int gateColor(int rank, boolean red) {
		return red ? 0xFFFF3030 : RANK_COLOR[rank];
	}

	// ================================================================ stats
	// stat index: 0 STR, 1 AGI, 2 VIT, 3 INT, 4 SENSE

	public static final String[] STAT_NAMES = {"Strength", "Agility", "Vitality", "Intelligence", "Sense"};

	/** Stat including title bonus. */
	public static int stat(PlayerData d, int i) {
		return d.base(i) + Titles.bonus(d.title, i) + Gear.accessoryBonus(d, i) + d.weaponStats[i];
	}

	/**
	 * 2.40: diminishing returns for every stat. Points turn into "effective points" that grow a bit slower the more
	 * you have (50 -> 37.5, 100 -> 60, 150 -> 75, 300 -> 100), so no point is ever wasted and there are no hidden caps,
	 * but spreading points pays off.
	 */
	public static double eff(int raw) {
		return raw <= 0 ? 0 : raw / (1 + raw / 150.0);
	}

	public static double strDamage(int str) {
		return eff(str) * 0.5;
	}

	/** % move speed, slowly approaching +40% (70 AGI is about +28%; a Speed II potion is +40%). */
	public static double agiSpeed(int agi) {
		return 0.4 * (1 - Math.exp(-eff(agi) / 40.0));
	}

	/** % attack speed, slowly approaching +80%. */
	public static double agiAttackSpeed(int agi) {
		return 0.8 * (1 - Math.exp(-eff(agi) / 50.0));
	}

	public static double vitHealth(int vit, int level) {
		return eff(vit) * 2 + (level / 2);
	}

	/** % cooldown reduction from Intelligence, slowly approaching 40%. */
	public static double intCooldownCut(int intel) {
		return 0.4 * (1 - Math.exp(-eff(intel) / 40.0));
	}

	public static float maxMana(PlayerData d) {
		float m = (float) (50 + eff(stat(d, 3)) * 5 + d.level * 3);
		if (d.job() == Job.MAGE) m *= 1.3f;
		return m;
	}

	public static float manaRegenPerSec(PlayerData d) {
		float r = (float) (1.5f + eff(stat(d, 3)) * 0.12f);
		if (d.job() == Job.MAGE) r *= 1.25f;
		return r;
	}

	/** Crit chance slowly approaching 60% (50 Sense ~39%, 100 ~49%, 300 ~56%). */
	public static float critChance(int sense) {
		return (float) (0.6 * (1 - Math.exp(-eff(sense) / 35.0)));
	}

	/** Extra crit damage from Sense (on top of the base +50%): +0.6% per effective point. */
	public static float critDamage(int sense) {
		return (float) (eff(sense) * 0.006);
	}

	/** Base damage for physical skills. */
	public static float physPower(PlayerData d) {
		return (float) (3 + d.level * 0.35f + eff(stat(d, 0)) * 0.6f) * Ultimates.physMult(d) * Gear.skillMult(d);
	}

	/** Base damage for magic skills. */
	public static float magicPower(PlayerData d) {
		return (float) (3 + d.level * 0.35f + eff(stat(d, 3)) * 0.7f) * Ultimates.magicMult(d) * Gear.skillMult(d);
	}

	// ================================================================ skills

	public static int overdriveTier(int level) {
		if (level >= 40) return 4;
		if (level >= 25) return 3;
		if (level >= 12) return 2;
		if (level >= OVERDRIVE_LEVEL) return 1;
		return 0;
	}

	private static final int[] OD_DURATION = {0, 100, 130, 160, 200};
	private static final int[] OD_COOLDOWN = {0, 30, 25, 20, 15};
	private static final int[] OD_COST = {0, 20, 25, 30, 35};

	public static int overdriveDuration(PlayerData d) {
		return OD_DURATION[overdriveTier(d.level)] + (int) Math.min(40, eff(stat(d, 1)) * 0.6);
	}

	public static String overdriveEffects(int tier) {
		return switch (tier) {
			case 1 -> "Speed II";
			case 2 -> "Speed III, Jump I";
			case 3 -> "Speed IV, Jump II, Haste I";
			case 4 -> "Speed V, Jump II, Haste II, Resistance I";
			default -> "Locked";
		};
	}

	public static int unlockLevel(int slot) {
		return switch (slot) {
			case OVERDRIVE -> OVERDRIVE_LEVEL;
			case SKILL_A -> JOB_CHANGE_LEVEL;
			case SKILL_B -> SKILL_B_LEVEL;
			case ULTIMATE -> ULTIMATE_LEVEL;
			default -> AUTHORITY_LEVEL;
		};
	}

	public static boolean unlocked(PlayerData d, int slot) {
		if (d.level < unlockLevel(slot)) return false;
		if (slot >= SKILL_A && slot <= ULTIMATE) return d.job() != Job.NONE;
		return true;
	}

	public static String skillName(PlayerData d, int slot) {
		return switch (slot) {
			case OVERDRIVE -> "Overdrive " + roman(Math.max(1, overdriveTier(d.level)));
			case AUTHORITY -> "Ruler's Authority";
			default -> d.job() == Job.NONE ? "Class skill" : d.job().skillNames[slot - 1];
		};
	}

	public static String skillDescription(PlayerData d, int slot) {
		return switch (slot) {
			case OVERDRIVE -> overdriveEffects(Math.max(1, overdriveTier(d.level))) + " for " + seconds(overdriveDuration(d)) + ". No fall damage.";
			case AUTHORITY -> "Lift every enemy around you into the air, then slam them down.";
			default -> d.job() == Job.NONE ? "Pick a class at the Job Change trial (Lv 10)." : d.job().skillDescriptions[slot - 1];
		};
	}

	/** Cooldown in ticks. Intelligence cuts all cooldowns by 1% per point, up to 40%. */
	public static int cooldownTicks(PlayerData d, int slot) {
		int seconds = switch (slot) {
			case OVERDRIVE -> OD_COOLDOWN[Math.max(1, overdriveTier(d.level))];
			case AUTHORITY -> 25;
			default -> d.job().cooldownSeconds[slot - 1];
		};
		double cut = intCooldownCut(stat(d, 3));
		return (int) Math.round(seconds * 20 * (1 - cut) * (slot == OVERDRIVE || slot == AUTHORITY ? 1f : Passives.cooldownMult(d)));
	}

	public static int manaCost(PlayerData d, int slot) {
		return switch (slot) {
			case OVERDRIVE -> OD_COST[Math.max(1, overdriveTier(d.level))];
			case AUTHORITY -> 40;
			default -> d.job().manaCosts[slot - 1];
		};
	}

	/** Max shadow soldiers for the Shadow Sovereign. */
	public static int shadowCapacity(int level) {
		return Math.min(15, 3 + level / 8);
	}

	// ================================================================ gates and dungeons

	public static final int[] GATE_MIN_LEVEL = {1, 8, 15, 25, 40, 60};
	public static final double[] GATE_HP_MULT = {1.0, 1.5, 2.2, 3.2, 4.5, 6.5};
	/** Max health of ordinary dungeon monsters and of the boss, per rank (E..S). */
	public static final double[] GATE_MOB_HP = {20, 30, 45, 70, 100, 150};
	public static final double[] GATE_BOSS_HP = {120, 220, 380, 650, 1000, 1700};
	public static final double[] GATE_DMG_ADD = {0, 1, 2, 4, 6, 9};
	public static final int[] GATE_XP = {150, 400, 900, 2000, 4500, 9000};
	public static final int[] GATE_GOLD = {100, 250, 600, 1500, 3500, 8000};
	public static final int[] GATE_ROOMS = {2, 3, 3, 4, 4, 5};
	public static final int[] GATE_MOBS_PER_ROOM = {4, 5, 6, 7, 8, 9};

	// ================================================================ daily quest

	public static int questKills(int level) {
		return Math.min(40, 10 + level / 2);
	}

	public static int questMeters(int level) {
		return Math.min(2500, 1000 + level * 10);
	}

	public static int questBlocks(int level) {
		return Math.min(128, 48 + level);
	}

	// ================================================================ helpers

	public static String roman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> "";
		};
	}

	public static String seconds(int ticks) {
		return String.format("%.1fs", ticks / 20.0);
	}
}

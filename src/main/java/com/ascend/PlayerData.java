package com.ascend;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Everything the System knows about one player. Saved with the player and kept on death.
 * The same class is used on the client (rebuilt from the sync packet) to draw the UI.
 */
public class PlayerData {
	// core
	public int level = 1, xp = 0, points = 0, gold = 0;
	public int str, agi, vit, intel, sense;
	public float mana = 50;
	public String jobId = "none";
	public boolean welcomed = false;

	// skills: cooldown ticks per slot, plus buff timers
	public int[] cooldown = new int[Formulas.SLOTS];
	public int overdrive;        // Overdrive ticks left
	public int noFall;           // fall-damage immunity ticks (dash etc.)
	public int dashCooldown;     // 2.25: dodge dash (not saved)
	public int shadowOrder;      // 2.25: 0 follow, 1 guard, 2 hunt
	public int fxLevel = 2;      // 2.27: screen effects 0 off, 1 low, 2 medium, 3 high (saved, synced)
	public int dodgeWindow;      // 2.27: ticks left in which a blocked hit counts as a Perfect Dodge (not saved)
	// 2.28 System Tutorial and per-player settings
	public int tutStep, tutCount;
	public boolean tutStarted, tutSkipped, tutCompassGiven;
	public int difficulty = -1;       // 2.39: 0 Easy, 1 Normal, 2 Hard, 3 Monarch; -1 = not chosen yet
	public boolean hardcore;          // 2.39: Monarch with one life
	public long difficultyDay = -100; // 2.39: in-game day of the last change (one change per day)
	public int hardcoreDeaths;
	/** Settings flags (bit set = turned off): see OPT_*. */
	public int options;
	public int worldBossKills; // 2.32
	// 2.35 the Final Quest and the Calamity cycle
	public boolean sRankCleared, calamityUnlocked, calamityKeyGiven, throneConquered, calamityPending;
	public int calamityTier, nextCalamityLevel;
	// 2.36 achievements and the counters behind them
	public Set<String> achievements = new LinkedHashSet<>();
	public int critsLanded, perfectDodges, skillCasts, eliteKills, touchedKills, awakenings, finishers;
	public String throneReturnDim = "";
	public double throneReturnX, throneReturnY, throneReturnZ;
	public static final int OPT_NO_HEARTBEAT = 1, OPT_NO_SHAKE = 2, OPT_HIDE_TUTORIAL = 4, OPT_HIDE_SKILLBAR = 8, OPT_NO_SLOWMO = 16, OPT_NO_MUSIC = 32;

	public boolean option(int flag) {
		return (options & flag) == 0;
	}
	public int stealth;          // Assassin stealth ticks left
	public int sureCrit;         // Assassin: next hit is a guaranteed crit while > 0
	public int untouchable;      // ignore all damage while > 0 (Phantom Dance)
	public int domain;           // Sovereign's Domain ticks left
	public float ult, burst;     // Ultimate gauge (0-100) and Burst gauge while awakened
	public int awaken;           // Awakening ticks left
	public int cinematic;        // finisher ticks left
	public int limitBreak;       // Limit Break ticks left
	public int limitCooldown;    // Limit Break cooldown ticks

	// daily quest
	public long questDay = -1;
	public int questKills, questBlocks, questOnline;
	public float questMeters;
	public boolean questDone;

	// counters for titles
	public int kills, overdriveUses, gatesCleared, redGatesCleared, bossKills, penaltiesSurvived, questsCompleted, rivalWins;
	public int redMoons; // 2.22: Red Moon nights survived (10+ kills)
	public int templesCleared; // 2.22: Double Dungeons survived
	public int demonKings, echoesSlain, echoesAbsorbed; // 2.23
	public int roguesBeaten; // 2.24: rogue parties wiped out
	public boolean dragonSlain;
	public int bestCombo;

	// titles
	public Set<String> titles = new LinkedHashSet<>();
	public String title = "";

	// equipment
	public String ring = "", amulet = "";
	public int xpBoost;          // XP Scroll ticks left
	public float weaponBonus;    // class weapon skill bonus (recomputed every second)
	public int[] weaponStats = new int[5]; // class weapon stat bonus (only for its own class)
	public int setBonus;         // full armor set worn: 0 none, else the Gear tier (1 Hunter ... 5 Monarch)

	// shadow army: entity type ids, e.g. "minecraft:zombie"
	public List<String> shadows = new ArrayList<>();

	// rival
	public int rivalStage;
	public long rivalNext;

	// where to send the player back after a dungeon
	public String returnDim = "";
	public double returnX, returnY, returnZ;

	// The Abyss
	public String abyssReturnDim = "";
	public double abyssReturnX, abyssReturnY, abyssReturnZ;
	public boolean abyssKeyGiven, abyssVisited;

	// Monarchs' Domain
	public String monarchReturnDim = "";
	public double monarchReturnX, monarchReturnY, monarchReturnZ;
	public boolean monarchKeyGiven, monarchVisited;
	public int keptAbyssKeys, keptMonarchKeys; // keys survive death: held here until respawn
	public int monarchBestTier, gateBestTier; // highest Awakening star beaten
	public int monarchsSlain; // bit 0 Demon, 1 Frozen, 2 Celestial
	public CompoundTag assoc = new CompoundTag(); // 2.21 Hunter Association: bounties (day, b0..b2) and certified rank
	public int guardiansSlain; // Domain structure guardians: bit per DomainGuardians.Kind (first kill gives the trophy)
	public int lairsSlain; // Abyss lair bosses: bit per AbyssLairs.Lair (first kill gives the trophy)

	public Job job() {
		return Job.byId(jobId);
	}

	public int base(int stat) {
		return switch (stat) {
			case 0 -> str;
			case 1 -> agi;
			case 2 -> vit;
			case 3 -> intel;
			default -> sense;
		};
	}

	public void addStat(int stat, int amount) {
		switch (stat) {
			case 0 -> str += amount;
			case 1 -> agi += amount;
			case 2 -> vit += amount;
			case 3 -> intel += amount;
			case 4 -> sense += amount;
			default -> { }
		}
	}

	public int spentPoints() {
		return str + agi + vit + intel + sense;
	}

	public float maxMana() {
		return Formulas.maxMana(this);
	}

	// ---------------------------------------------------------------- saving

	public CompoundTag toTag() {
		CompoundTag t = new CompoundTag();
		t.putInt("level", level);
		t.putInt("xp", xp);
		t.putInt("points", points);
		t.putInt("gold", gold);
		t.putInt("str", str);
		t.putInt("agi", agi);
		t.putInt("vit", vit);
		t.putInt("int", intel);
		t.putInt("sense", sense);
		t.putFloat("mana", mana);
		t.putString("job", jobId);
		t.putBoolean("welcomed", welcomed);
		t.putIntArray("cooldown", cooldown);
		t.putInt("overdrive", overdrive);
		t.putInt("noFall", noFall);
		t.putInt("stealth", stealth);
		t.putInt("sureCrit", sureCrit);
		t.putInt("untouchable", untouchable);
		t.putInt("domain", domain);
		t.putFloat("ult", ult);
		t.putString("ring", ring);
		t.putString("amulet", amulet);
		t.putInt("xpBoost", xpBoost);
		t.putFloat("weaponBonus", weaponBonus);
		t.putIntArray("weaponStats", weaponStats);
		t.putInt("setBonus", setBonus);
		t.putFloat("burst", burst);
		t.putInt("awaken", awaken);
		t.putInt("cinematic", cinematic);
		t.putInt("limitBreak", limitBreak);
		t.putInt("limitCooldown", limitCooldown);
		t.putLong("questDay", questDay);
		t.putInt("questKills", questKills);
		t.putInt("questBlocks", questBlocks);
		t.putInt("questOnline", questOnline);
		t.putFloat("questMeters", questMeters);
		t.putBoolean("questDone", questDone);
		t.putInt("kills", kills);
		t.putInt("overdriveUses", overdriveUses);
		t.putInt("gatesCleared", gatesCleared);
		t.putInt("redGatesCleared", redGatesCleared);
		t.putInt("bossKills", bossKills);
		t.putInt("penaltiesSurvived", penaltiesSurvived);
		t.putInt("questsCompleted", questsCompleted);
		t.putInt("rivalWins", rivalWins);
		t.putInt("redMoons", redMoons);
		t.putInt("templesCleared", templesCleared);
		t.putInt("demonKings", demonKings);
		t.putInt("echoesSlain", echoesSlain);
		t.putInt("echoesAbsorbed", echoesAbsorbed);
		t.putInt("roguesBeaten", roguesBeaten);
		t.putInt("shadowOrder", shadowOrder);
		t.putInt("fxLevel", fxLevel);
		t.putInt("tutStep", tutStep);
		t.putInt("tutCount", tutCount);
		t.putBoolean("tutStarted", tutStarted);
		t.putBoolean("tutSkipped", tutSkipped);
		t.putInt("difficulty", difficulty);
		t.putBoolean("hardcore", hardcore);
		t.putLong("difficultyDay", difficultyDay);
		t.putInt("hardcoreDeaths", hardcoreDeaths);
		t.putBoolean("tutCompassGiven", tutCompassGiven);
		t.putInt("options", options);
		t.putInt("worldBossKills", worldBossKills);
		t.putBoolean("sRankCleared", sRankCleared);
		t.putBoolean("calamityUnlocked", calamityUnlocked);
		t.putBoolean("calamityKeyGiven", calamityKeyGiven);
		t.putBoolean("throneConquered", throneConquered);
		t.putBoolean("calamityPending", calamityPending);
		t.putInt("calamityTier", calamityTier);
		t.put("achievements", strings(achievements));
		t.putIntArray("achCounters", new int[]{critsLanded, perfectDodges, skillCasts, eliteKills, touchedKills, awakenings, finishers});
		t.putInt("nextCalamityLevel", nextCalamityLevel);
		t.putString("throneReturnDim", throneReturnDim);
		t.putDouble("throneReturnX", throneReturnX);
		t.putDouble("throneReturnY", throneReturnY);
		t.putDouble("throneReturnZ", throneReturnZ);
		t.putBoolean("dragonSlain", dragonSlain);
		t.putInt("bestCombo", bestCombo);
		t.put("titles", strings(titles));
		t.putString("title", title);
		t.put("shadows", strings(shadows));
		t.putInt("rivalStage", rivalStage);
		t.putLong("rivalNext", rivalNext);
		t.putString("returnDim", returnDim);
		t.putDouble("returnX", returnX);
		t.putDouble("returnY", returnY);
		t.putDouble("returnZ", returnZ);
		t.putString("abyssReturnDim", abyssReturnDim);
		t.putDouble("abyssReturnX", abyssReturnX);
		t.putDouble("abyssReturnY", abyssReturnY);
		t.putDouble("abyssReturnZ", abyssReturnZ);
		t.putBoolean("abyssKeyGiven", abyssKeyGiven);
		t.putBoolean("abyssVisited", abyssVisited);
		t.putString("monarchReturnDim", monarchReturnDim);
		t.putDouble("monarchReturnX", monarchReturnX);
		t.putDouble("monarchReturnY", monarchReturnY);
		t.putDouble("monarchReturnZ", monarchReturnZ);
		t.putBoolean("monarchKeyGiven", monarchKeyGiven);
		t.putInt("keptAbyssKeys", keptAbyssKeys);
		t.putInt("keptMonarchKeys", keptMonarchKeys);
		t.putBoolean("monarchVisited", monarchVisited);
		t.putInt("monarchBestTier", monarchBestTier);
		t.putInt("gateBestTier", gateBestTier);
		t.putInt("monarchsSlain", monarchsSlain);
		t.putInt("lairsSlain", lairsSlain);
		t.putInt("guardiansSlain", guardiansSlain);
		t.put("assoc", assoc.copy());
		return t;
	}

	public static PlayerData fromTag(CompoundTag t) {
		PlayerData d = new PlayerData();
		if (t.contains("level")) d.level = Math.max(1, t.getInt("level"));
		d.xp = t.getInt("xp");
		d.points = t.getInt("points");
		d.gold = t.getInt("gold");
		d.str = t.getInt("str");
		d.agi = t.getInt("agi");
		d.vit = t.getInt("vit");
		d.intel = t.getInt("int");
		d.sense = t.getInt("sense");
		if (t.contains("mana")) d.mana = t.getFloat("mana");
		if (t.contains("job")) d.jobId = t.getString("job");
		d.welcomed = t.getBoolean("welcomed");
		int[] cd = t.getIntArray("cooldown");
		for (int i = 0; i < Math.min(cd.length, d.cooldown.length); i++) d.cooldown[i] = cd[i];
		d.overdrive = t.getInt("overdrive");
		d.noFall = t.getInt("noFall");
		d.stealth = t.getInt("stealth");
		d.sureCrit = t.getInt("sureCrit");
		d.untouchable = t.getInt("untouchable");
		d.domain = t.getInt("domain");
		d.ult = t.getFloat("ult");
		d.ring = t.getString("ring");
		d.amulet = t.getString("amulet");
		d.xpBoost = t.getInt("xpBoost");
		d.weaponBonus = t.getFloat("weaponBonus");
		int[] ws = t.getIntArray("weaponStats");
		d.weaponStats = ws.length == 5 ? ws : new int[5];
		d.setBonus = t.getInt("setBonus");
		d.burst = t.getFloat("burst");
		d.awaken = t.getInt("awaken");
		d.cinematic = t.getInt("cinematic");
		d.limitBreak = t.getInt("limitBreak");
		d.limitCooldown = t.getInt("limitCooldown");
		d.questDay = t.contains("questDay") ? t.getLong("questDay") : -1;
		d.questKills = t.getInt("questKills");
		d.questBlocks = t.getInt("questBlocks");
		d.questOnline = t.getInt("questOnline");
		d.questMeters = t.getFloat("questMeters");
		d.questDone = t.getBoolean("questDone");
		d.kills = t.getInt("kills");
		d.overdriveUses = t.getInt("overdriveUses");
		d.gatesCleared = t.getInt("gatesCleared");
		d.redGatesCleared = t.getInt("redGatesCleared");
		d.bossKills = t.getInt("bossKills");
		d.penaltiesSurvived = t.getInt("penaltiesSurvived");
		d.questsCompleted = t.getInt("questsCompleted");
		d.rivalWins = t.getInt("rivalWins");
		d.redMoons = t.getInt("redMoons");
		d.templesCleared = t.getInt("templesCleared");
		d.demonKings = t.getInt("demonKings");
		d.echoesSlain = t.getInt("echoesSlain");
		d.echoesAbsorbed = t.getInt("echoesAbsorbed");
		d.roguesBeaten = t.getInt("roguesBeaten");
		d.shadowOrder = t.getInt("shadowOrder");
		d.fxLevel = t.contains("fxLevel") ? Math.max(0, Math.min(3, t.getInt("fxLevel"))) : 2;
		d.tutStep = t.getInt("tutStep");
		d.tutCount = t.getInt("tutCount");
		d.tutStarted = t.getBoolean("tutStarted");
		d.tutSkipped = t.getBoolean("tutSkipped");
		d.difficulty = t.contains("difficulty") ? t.getInt("difficulty") : -1;
		d.hardcore = t.getBoolean("hardcore");
		d.difficultyDay = t.contains("difficultyDay") ? t.getLong("difficultyDay") : -100;
		d.hardcoreDeaths = t.getInt("hardcoreDeaths");
		d.tutCompassGiven = t.getBoolean("tutCompassGiven");
		d.options = t.getInt("options");
		d.worldBossKills = t.getInt("worldBossKills");
		d.sRankCleared = t.getBoolean("sRankCleared");
		d.calamityUnlocked = t.getBoolean("calamityUnlocked");
		d.calamityKeyGiven = t.getBoolean("calamityKeyGiven");
		d.throneConquered = t.getBoolean("throneConquered");
		d.calamityPending = t.getBoolean("calamityPending");
		d.calamityTier = t.getInt("calamityTier");
		d.achievements = new LinkedHashSet<>(readStrings(t, "achievements"));
		int[] ac = t.getIntArray("achCounters");
		if (ac.length >= 7) {
			d.critsLanded = ac[0];
			d.perfectDodges = ac[1];
			d.skillCasts = ac[2];
			d.eliteKills = ac[3];
			d.touchedKills = ac[4];
			d.awakenings = ac[5];
			d.finishers = ac[6];
		}
		d.nextCalamityLevel = t.getInt("nextCalamityLevel");
		d.throneReturnDim = t.getString("throneReturnDim");
		d.throneReturnX = t.getDouble("throneReturnX");
		d.throneReturnY = t.getDouble("throneReturnY");
		d.throneReturnZ = t.getDouble("throneReturnZ");
		d.dragonSlain = t.getBoolean("dragonSlain");
		d.bestCombo = t.getInt("bestCombo");
		d.titles = new LinkedHashSet<>(readStrings(t, "titles"));
		d.title = t.getString("title");
		d.shadows = new ArrayList<>(readStrings(t, "shadows"));
		d.rivalStage = t.getInt("rivalStage");
		d.rivalNext = t.getLong("rivalNext");
		d.returnDim = t.getString("returnDim");
		d.returnX = t.getDouble("returnX");
		d.returnY = t.getDouble("returnY");
		d.returnZ = t.getDouble("returnZ");
		d.abyssReturnDim = t.getString("abyssReturnDim");
		d.abyssReturnX = t.getDouble("abyssReturnX");
		d.abyssReturnY = t.getDouble("abyssReturnY");
		d.abyssReturnZ = t.getDouble("abyssReturnZ");
		d.abyssKeyGiven = t.getBoolean("abyssKeyGiven");
		d.abyssVisited = t.getBoolean("abyssVisited");
		d.monarchReturnDim = t.getString("monarchReturnDim");
		d.monarchReturnX = t.getDouble("monarchReturnX");
		d.monarchReturnY = t.getDouble("monarchReturnY");
		d.monarchReturnZ = t.getDouble("monarchReturnZ");
		d.monarchKeyGiven = t.getBoolean("monarchKeyGiven");
		d.keptAbyssKeys = t.getInt("keptAbyssKeys");
		d.keptMonarchKeys = t.getInt("keptMonarchKeys");
		d.monarchVisited = t.getBoolean("monarchVisited");
		d.monarchBestTier = t.getInt("monarchBestTier");
		d.gateBestTier = t.getInt("gateBestTier");
		d.monarchsSlain = t.getInt("monarchsSlain");
		d.lairsSlain = t.getInt("lairsSlain");
		d.guardiansSlain = t.getInt("guardiansSlain");
		d.assoc = t.getCompound("assoc");
		return d;
	}

	/** Used by the Fabric data attachment to save this with the player. */
	public static final Codec<PlayerData> CODEC = CompoundTag.CODEC.xmap(PlayerData::fromTag, PlayerData::toTag);

	private static ListTag strings(Iterable<String> values) {
		ListTag list = new ListTag();
		for (String s : values) list.add(StringTag.valueOf(s));
		return list;
	}

	private static List<String> readStrings(CompoundTag t, String key) {
		List<String> out = new ArrayList<>();
		ListTag list = t.getList(key, Tag.TAG_STRING);
		for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
		return out;
	}
}

package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * 2.36: Ascend achievements (the Achievements window, O). Each one is a counter against a target, so the window can
 * show progress. Rarities from Common to Mythic; every unlock pops up a toast (and pays a little Gold and XP by
 * rarity). Legendary and Mythic unlocks are announced to the whole server.
 */
public final class Achievements {
	private Achievements() {}

	public enum Rarity {
		COMMON("Common", 0xFFC8CCD4, 50, 40), UNCOMMON("Uncommon", 0xFF6BFF8E, 150, 120), RARE("Rare", 0xFF4FC3F7, 400, 400),
		EPIC("Epic", 0xFFB07CFF, 1000, 1500), LEGENDARY("Legendary", 0xFFFFC94A, 3000, 6000), MYTHIC("Mythic", 0xFFFF3CC8, 8000, 20000);

		public final String label;
		public final int color, gold, xp;

		Rarity(String label, int color, int gold, int xp) {
			this.label = label;
			this.color = color;
			this.gold = gold;
			this.xp = xp;
		}
	}

	public enum Category { PROGRESS("Progress"), COMBAT("Combat"), GATES("Gates"), BOSSES("Bosses"), WORLD("World"), CLASS("Class & Gear");
		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public record Ach(String id, String name, String desc, Rarity rarity, Category cat, ToIntFunction<PlayerData> value, int target) {
		public int progress(PlayerData d) {
			return Math.min(target, Math.max(0, value.applyAsInt(d)));
		}

		public boolean done(PlayerData d) {
			return d.achievements.contains(id);
		}
	}

	public static final List<Ach> ALL = new ArrayList<>();
	public static final Map<String, Ach> BY_ID = new LinkedHashMap<>();

	private static void a(String id, String name, String desc, Rarity r, Category c, ToIntFunction<PlayerData> v, int target) {
		Ach x = new Ach(id, name, desc, r, c, v, target);
		ALL.add(x);
		BY_ID.put(id, x);
	}

	private static int b(boolean v) {
		return v ? 1 : 0;
	}

	static {
		Rarity C = Rarity.COMMON, U = Rarity.UNCOMMON, R = Rarity.RARE, E = Rarity.EPIC, L = Rarity.LEGENDARY, M = Rarity.MYTHIC;
		Category P = Category.PROGRESS, CB = Category.COMBAT, G = Category.GATES, B = Category.BOSSES, W = Category.WORLD, K = Category.CLASS;
		// ---- progress
		a("chosen", "Chosen by the System", "Reach Level 2", C, P, d -> d.level, 2);
		a("rank_d", "D-Rank Hunter", "Reach Level 8", C, P, d -> d.level, 8);
		a("rank_c", "C-Rank Hunter", "Reach Level 15", U, P, d -> d.level, 15);
		a("rank_b", "B-Rank Hunter", "Reach Level 25", U, P, d -> d.level, 25);
		a("rank_a", "A-Rank Hunter", "Reach Level 40", R, P, d -> d.level, 40);
		a("rank_s", "S-Rank Hunter", "Reach Level 60", E, P, d -> d.level, 60);
		a("rank_national", "National Level", "Reach Level 80", L, P, d -> d.level, 80);
		a("beyond", "Beyond the Limit", "Reach Level 100", M, P, d -> d.level, 100);
		a("graduate", "System Graduate", "Finish the System Tutorial", C, P, d -> b(d.tutStep >= Tutorial.DONE && !d.tutSkipped), 1);
		a("daily_1", "Training to Become Strong", "Complete a Daily Quest", C, P, d -> d.questsCompleted, 1);
		a("daily_10", "Discipline", "Complete 10 Daily Quests", R, P, d -> d.questsCompleted, 10);
		a("daily_30", "Iron Will", "Complete 30 Daily Quests", E, P, d -> d.questsCompleted, 30);
		a("penalty", "It Can't Be Helped", "Survive the Penalty Zone", U, P, d -> d.penaltiesSurvived, 1);
		a("gold_10k", "Gold Rush", "Hold 10,000 Gold", R, P, d -> d.gold, 10000);
		a("gold_100k", "Hunter Tycoon", "Hold 100,000 Gold", E, P, d -> d.gold, 100000);
		a("titles_5", "Many Names", "Earn 5 titles", U, P, d -> d.titles.size(), 5);
		a("titles_15", "Legend in the Making", "Earn 15 titles", E, P, d -> d.titles.size(), 15);
		a("final_quest", "The Final Quest", "Unlock the Final Quest's reward: the way to the Rift Throne", L, P, d -> b(d.calamityUnlocked), 1);
		// ---- combat
		a("kills_100", "Monster Hunter", "Defeat 100 monsters", C, CB, d -> d.kills, 100);
		a("kills_1000", "Monster Slayer", "Defeat 1,000 monsters", U, CB, d -> d.kills, 1000);
		a("kills_5000", "Army of One", "Defeat 5,000 monsters", R, CB, d -> d.kills, 5000);
		a("kills_20000", "Calamity Walking", "Defeat 20,000 monsters", E, CB, d -> d.kills, 20000);
		a("combo_10", "Chain Reaction", "Reach a 10-kill combo", U, CB, d -> d.bestCombo, 10);
		a("combo_25", "Unstoppable", "Reach a 25-kill combo", R, CB, d -> d.bestCombo, 25);
		a("combo_50", "Massacre", "Reach a 50-kill combo", E, CB, d -> d.bestCombo, 50);
		a("crit_100", "Precision", "Land 100 critical hits", U, CB, d -> d.critsLanded, 100);
		a("crit_1000", "Weak Point", "Land 1,000 critical hits", R, CB, d -> d.critsLanded, 1000);
		a("dodge_1", "Untouchable", "Pull off a Perfect Dodge", U, CB, d -> d.perfectDodges, 1);
		a("dodge_50", "Dancing on the Edge", "Pull off 50 Perfect Dodges", R, CB, d -> d.perfectDodges, 50);
		a("dodge_250", "Ghost", "Pull off 250 Perfect Dodges", E, CB, d -> d.perfectDodges, 250);
		a("skills_100", "Skilled", "Use skills 100 times", C, CB, d -> d.skillCasts, 100);
		a("skills_1000", "Mana Overflowing", "Use skills 1,000 times", R, CB, d -> d.skillCasts, 1000);
		a("elites_25", "Elite Hunter", "Defeat 25 Elite monsters", U, CB, d -> d.eliteKills, 25);
		a("elites_250", "Bane of Elites", "Defeat 250 Elite monsters", E, CB, d -> d.eliteKills, 250);
		a("touched_50", "Rift Cleaner", "Defeat 50 Gate-touched monsters", U, CB, d -> d.touchedKills, 50);
		a("awaken_1", "Awakening", "Awaken for the first time", R, CB, d -> d.awakenings, 1);
		a("finisher_10", "Final Form", "Land 10 Awakening finishers", E, CB, d -> d.finishers, 10);
		a("overdrive_50", "Flash", "Use Overdrive 50 times", U, CB, d -> d.overdriveUses, 50);
		// ---- gates
		a("gate_1", "Gatebreaker", "Clear a Gate", C, G, d -> d.gatesCleared, 1);
		a("gate_10", "Raid Regular", "Clear 10 Gates", U, G, d -> d.gatesCleared, 10);
		a("gate_50", "Gate Hunter", "Clear 50 Gates", R, G, d -> d.gatesCleared, 50);
		a("gate_200", "The Gate Closer", "Clear 200 Gates", E, G, d -> d.gatesCleared, 200);
		a("red_1", "Red Gate Survivor", "Clear a Red Gate", R, G, d -> d.redGatesCleared, 1);
		a("red_10", "Frozen Hell Veteran", "Clear 10 Red Gates", E, G, d -> d.redGatesCleared, 10);
		a("s_gate", "S-Rank Raid", "Clear an S-Rank Gate", E, G, d -> b(d.sRankCleared || d.gateBestTier > 0), 1);
		a("s_gate_5", "Beyond S-Rank", "Clear a ★5 S-Rank Gate", L, G, d -> d.gateBestTier, 5);
		// ---- bosses
		a("rival_1", "Rivalry", "Beat Ren Kurogane once", U, B, d -> d.rivalWins, 1);
		a("rival_4", "No Longer a Rival", "Beat Ren Kurogane all four times", E, B, d -> d.rivalWins, 4);
		a("dragon", "Dragon Slayer", "Slay the Ender Dragon", E, B, d -> b(d.dragonSlain), 1);
		a("demon_king", "Regicide", "Defeat the Demon King", E, B, d -> d.demonKings, 1);
		a("shadow_echo", "Heir of Shadows", "Defeat the Shadow Echo", E, B, d -> d.echoesSlain, 1);
		a("lair_1", "Lair Delver", "Defeat an Abyss lair boss", R, B, d -> Integer.bitCount(d.lairsSlain), 1);
		a("lair_5", "Ruler of the Abyss", "Defeat all five Abyss lair bosses", L, B, d -> Integer.bitCount(d.lairsSlain), 5);
		a("guardian_1", "Guardian Breaker", "Defeat a Domain guardian", R, B, d -> Integer.bitCount(d.guardiansSlain), 1);
		a("guardian_3", "Wardens Fallen", "Defeat all three Domain guardians", L, B, d -> Integer.bitCount(d.guardiansSlain), 3);
		a("monarch_1", "Monarch Slayer", "Slay a Monarch", E, B, d -> Integer.bitCount(d.monarchsSlain), 1);
		a("monarch_3", "King of Monarchs", "Slay all three Monarchs", L, B, d -> Integer.bitCount(d.monarchsSlain), 3);
		a("monarch_5", "Above the Monarchs", "Slay a ★5 Monarch", M, B, d -> d.monarchBestTier, 5);
		a("temple", "Commandments Obeyed", "Survive the Double Dungeon", E, B, d -> d.templesCleared, 1);
		a("kamish", "Calamity Breaker", "Defeat Kamish", L, B, d -> d.worldBossKills, 1);
		a("throne", "Conqueror of the Rift Throne", "Defeat Kamish on the Rift Throne", M, B, d -> b(d.throneConquered), 1);
		a("calamity_3", "The Calamity Ends Here", "Face Kamish's third return (Tier 4)", M, B, d -> d.calamityTier, 3);
		// ---- world
		a("abyss", "Into the Abyss", "Enter The Abyss", U, W, d -> b(d.abyssVisited), 1);
		a("domain", "Realm Walker", "Enter the Monarchs' Domain", R, W, d -> b(d.monarchVisited), 1);
		a("red_moon_1", "Under the Red Moon", "Survive a Red Moon night", R, W, d -> d.redMoons, 1);
		a("red_moon_5", "Blood Moon Veteran", "Survive 5 Red Moon nights", E, W, d -> d.redMoons, 5);
		a("rogues_1", "Hunter Hunter", "Wipe out a rogue hunter party", R, W, d -> d.roguesBeaten, 1);
		a("rogues_3", "Bane of Rogues", "Wipe out 3 rogue hunter parties", E, W, d -> d.roguesBeaten, 3);
		// ---- class & gear
		a("job", "A New Job", "Choose your class", C, K, d -> b(d.job() != Job.NONE), 1);
		a("army_10", "A Small Army", "Command 10 shadow soldiers", R, K, d -> d.shadows.size(), 10);
		a("army_30", "Army of the Dead", "Command 30 shadow soldiers", E, K, d -> d.shadows.size(), 30);
		a("set_any", "Suited Up", "Wear a full Ascend armour set", U, K, d -> b(d.setBonus > 0), 1);
		a("set_monarch", "Monarch's Regalia", "Wear the full Monarch armour set", L, K, d -> b(d.setBonus >= 5), 1);
		a("stats_500", "Peak Human", "Have 500 stat points spent", E, K, d -> d.spentPoints(), 500);
	}

	public static int doneCount(PlayerData d) {
		int n = 0;
		for (Ach x : ALL) if (x.done(d)) n++;
		return n;
	}

	/** Every second: unlock everything that's newly reached. */
	public static void tickSecond(ServerPlayer p, PlayerData d) {
		boolean any = false;
		for (Ach x : ALL) {
			if (d.achievements.contains(x.id()) || x.value().applyAsInt(d) < x.target()) continue;
			d.achievements.add(x.id());
			any = true;
			Progress.giveGold(p, x.rarity().gold);
			Progress.giveXp(p, x.rarity().xp);
			ServerPlayNetworking.send(p, new Payloads.AchievementUnlocked(x.id()));
			Fx.chat(p, "[Achievement] " + x.name() + " (" + x.rarity().label + ") - " + x.desc(), x.rarity().color);
			if (x.rarity().ordinal() >= Rarity.LEGENDARY.ordinal())
				for (ServerPlayer o : p.server.getPlayerList().getPlayers())
					if (o != p) Fx.chat(o, "[System] " + p.getName().getString() + " earned the " + x.rarity().label + " achievement \"" + x.name() + "\"!", x.rarity().color);
		}
		if (any) Progress.sync(p);
	}
}

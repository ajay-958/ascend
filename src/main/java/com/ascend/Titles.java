package com.ascend;

import java.util.List;
import java.util.function.Predicate;

/**
 * Titles are earned by doing things. You can equip one at a time (Status window, Titles tab)
 * and it adds bonus stats. Bonus order: STR, AGI, VIT, INT, SENSE.
 */
public final class Titles {
	private Titles() {}

	public record Title(String id, String name, String howToEarn, int[] bonus, Predicate<PlayerData> earned) {}

	public static final List<Title> ALL = List.of(
			new Title("awakened", "The Awakened", "Reach Level 5", new int[]{0, 2, 2, 0, 0}, d -> d.level >= 5),
			new Title("calamity", "Calamity Breaker", "Help defeat a world boss", new int[]{4, 4, 4, 4, 4}, d -> d.worldBossKills >= 1),
			new Title("graduate", "System Graduate", "Finish the System Tutorial", new int[]{1, 1, 1, 1, 1}, d -> d.tutStep >= Tutorial.DONE && !d.tutSkipped),
			new Title("hunter", "Monster Hunter", "Kill 250 monsters", new int[]{3, 0, 0, 0, 2}, d -> d.kills >= 250),
			new Title("flash", "Flash", "Use Overdrive 50 times", new int[]{0, 5, 0, 0, 0}, d -> d.overdriveUses >= 50),
			new Title("gatebreaker", "Gatebreaker", "Clear your first Gate", new int[]{2, 0, 2, 0, 0}, d -> d.gatesCleared >= 1),
			new Title("giant_slayer", "Giant Slayer", "Defeat 5 dungeon bosses", new int[]{5, 0, 0, 0, 0}, d -> d.bossKills >= 5),
			new Title("red_gate", "Survivor of the Red Gate", "Clear a Red Gate", new int[]{0, 0, 5, 0, 0}, d -> d.redGatesCleared >= 1),
			new Title("unbreakable", "Unbreakable Will", "Survive the Penalty Zone", new int[]{0, 0, 5, 2, 0}, d -> d.penaltiesSurvived >= 1),
			new Title("diligent", "Diligent Trainee", "Complete 7 Daily Quests", new int[]{3, 3, 3, 3, 3}, d -> d.questsCompleted >= 7),
			new Title("unstoppable", "Unstoppable", "Reach a 20-kill combo", new int[]{3, 3, 0, 0, 0}, d -> d.bestCombo >= 20),
			new Title("rival", "Rival's Equal", "Defeat Ren Kurogane", new int[]{0, 3, 0, 0, 3}, d -> d.rivalWins >= 1),
			new Title("peak", "Peak Hunter", "Defeat Ren Kurogane 4 times", new int[]{5, 5, 5, 5, 5}, d -> d.rivalWins >= 4),
			new Title("s_rank", "S-Rank Hunter", "Reach S-Rank (Lv 60)", new int[]{4, 4, 4, 4, 4}, d -> d.level >= 60),
			new Title("dragon", "Dragon Slayer", "Defeat the Ender Dragon", new int[]{8, 8, 8, 8, 8}, d -> d.dragonSlain),
			new Title("realm_walker", "Realm Walker", "Enter the Monarchs' Domain", new int[]{2, 2, 2, 2, 2}, d -> d.monarchVisited),
			new Title("slayer_of_flames", "Slayer of Flames", "Defeat Azgaroth, Monarch of Flames", new int[]{8, 0, 2, 0, 2}, d -> (d.monarchsSlain & 1) != 0),
			new Title("frostbreaker", "Frostbreaker", "Defeat Sylvara, Monarch of Frost", new int[]{0, 2, 8, 0, 2}, d -> (d.monarchsSlain & 2) != 0),
			new Title("heavens_challenger", "Heaven's Challenger", "Defeat Aurelion, Monarch of Light", new int[]{0, 2, 0, 8, 2}, d -> (d.monarchsSlain & 4) != 0),
			new Title("king_of_monarchs", "King of Monarchs", "Defeat all three Monarchs", new int[]{15, 15, 15, 15, 15}, d -> d.monarchsSlain == 7),
			new Title("sovereign", "Sovereign", "Reach National Level (Lv 80)", new int[]{10, 10, 10, 10, 10}, d -> d.level >= 80),
			new Title("reawakened", "Reawakened Conqueror", "Defeat a \u26052 Monarch", new int[]{6, 6, 6, 6, 6}, d -> d.monarchBestTier >= 2),
			new Title("beyond_s", "Beyond S-Rank", "Clear an S-Rank \u26053 Gate", new int[]{8, 6, 6, 4, 6}, d -> d.gateBestTier >= 3),
			new Title("endless", "The Endless", "Defeat a \u26055 Monarch", new int[]{20, 20, 20, 20, 20}, d -> d.monarchBestTier >= 5),
			new Title("licensed", "Licensed Hunter", "Get certified by a Hunter Association Rank Examiner", new int[]{2, 2, 2, 2, 2}, d -> d.assoc.contains("cert")),
			new Title("red_moon", "Red Moon Survivor", "Survive a Red Moon night (slay 10+ monsters)", new int[]{4, 2, 4, 0, 2}, d -> d.redMoons >= 1),
			new Title("pilgrim", "Pilgrim of the System", "Receive the blessing of 10 System shrines", new int[]{3, 3, 3, 3, 3}, d -> d.assoc.getLongArray("shrines").length >= 10),
			new Title("double_dungeon", "Survivor of the Double Dungeon", "Survive the Commandments of a Double Dungeon", new int[]{6, 6, 6, 6, 6}, d -> d.templesCleared >= 1),
			new Title("demon_slayer", "Conqueror of the Demon Castle", "Defeat the Demon King", new int[]{8, 4, 4, 4, 4}, d -> d.demonKings >= 1),
			new Title("heir_of_shadows", "Heir of Shadows", "Defeat the Shadow Echo", new int[]{4, 8, 4, 4, 4}, d -> d.echoesSlain >= 1),
			new Title("rogue_hunter_bane", "Bane of Rogues", "Wipe out 3 rogue hunter parties", new int[]{4, 4, 2, 0, 4}, d -> d.roguesBeaten >= 3),
			new Title("bounty_hunter", "Bounty Hunter", "Complete 15 Association bounties", new int[]{4, 4, 0, 0, 4}, d -> d.assoc.getInt("done") >= 15)
	);

	public static Title byId(String id) {
		for (Title t : ALL) if (t.id().equals(id)) return t;
		return null;
	}

	public static int bonus(String titleId, int stat) {
		if (titleId == null || titleId.isEmpty()) return 0;
		Title t = byId(titleId);
		return t == null ? 0 : t.bonus()[stat];
	}

	public static String bonusText(Title t) {
		StringBuilder sb = new StringBuilder();
		String[] short_ = {"STR", "AGI", "VIT", "INT", "SEN"};
		for (int i = 0; i < 5; i++) {
			if (t.bonus()[i] == 0) continue;
			if (sb.length() > 0) sb.append(" ");
			sb.append("+").append(t.bonus()[i]).append(" ").append(short_[i]);
		}
		return sb.toString();
	}
}

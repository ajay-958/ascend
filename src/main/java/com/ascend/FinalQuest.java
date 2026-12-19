package com.ascend;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * 2.35: the Final Quest, "The Rift Calamity". Clear every great challenge of the world (an S-Rank Gate, a Red Gate,
 * the three Monarchs, the Ender Dragon, the Demon King, the Shadow Echo, the five Abyss lair bosses and the three
 * Domain guardians) and the System opens the way to the Rift Throne, where Kamish waits. No hurry: the quest stays
 * in Status > Quest > Final Quest, and the Calamity Key works whenever you are ready.
 */
public final class FinalQuest {
	private FinalQuest() {}

	public record Req(String label, Predicate<PlayerData> done, java.util.function.Function<PlayerData, String> progress) {}

	public static final Req[] REQS = {
			new Req("Clear an S-Rank Gate", d -> d.sRankCleared || d.gateBestTier > 0, d -> ""),
			new Req("Clear a Red Gate", d -> d.redGatesCleared >= 1, d -> ""),
			new Req("Slay the three Monarchs", d -> Integer.bitCount(d.monarchsSlain) >= 3, d -> Integer.bitCount(d.monarchsSlain) + "/3"),
			new Req("Slay the Ender Dragon", d -> d.dragonSlain, d -> ""),
			new Req("Defeat the Demon King (Nether)", d -> d.demonKings >= 1, d -> ""),
			new Req("Defeat the Shadow Echo (End)", d -> d.echoesSlain >= 1, d -> ""),
			new Req("Defeat the five Abyss lair bosses", d -> Integer.bitCount(d.lairsSlain) >= 5, d -> Integer.bitCount(d.lairsSlain) + "/5"),
			new Req("Defeat the three Domain guardians", d -> Integer.bitCount(d.guardiansSlain) >= 3, d -> Integer.bitCount(d.guardiansSlain) + "/3"),
	};

	public static int done(PlayerData d) {
		int n = 0;
		for (Req r : REQS) if (r.done().test(d)) n++;
		return n;
	}

	/** Every second. */
	public static void tickSecond(ServerPlayer p, PlayerData d) {
		if (!d.calamityUnlocked && done(d) == REQS.length) {
			d.calamityUnlocked = true;
			Progress.bigTitle(p, "FINAL QUEST", "The Rift Calamity", 0xFFFF3CC8);
			Fx.system(p, "[Final Quest] The Rift Calamity",
					"Every great threat of this world has fallen to you. Something on the other side of the rifts has noticed. "
							+ "Right-click the Calamity Key when you are ready; there is no time limit.", 0xFFFF3CC8);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.6f, 0.5f);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 0.8f);
			Progress.sync(p);
		}
		if (d.calamityUnlocked && !d.calamityKeyGiven) giveKey(p, d);
	}

	public static void giveKey(ServerPlayer p, PlayerData d) {
		d.calamityKeyGiven = true;
		ItemStack key = new ItemStack(Content.CALAMITY_KEY);
		if (!p.getInventory().add(key)) p.drop(key, false);
		Fx.chat(p, "[System] You received the Calamity Key.", 0xFFFF3CC8);
	}

	/** The Calamity Key: opens a Calamity Gate nearby (or takes you home from the Rift Throne). */
	public static void useKey(ServerPlayer p, ItemStack stack) {
		PlayerData d = Progress.data(p);
		if (RiftThrone.isThrone(p.level())) {
			RiftThrone.leave(p);
			return;
		}
		if (!d.calamityUnlocked) {
			Fx.system(p, "[System]", "The key is cold. Finish the Final Quest first (Status > Quest > Final Quest).", Fx.RED);
			return;
		}
		if (Instances.isInside(p)) {
			Fx.bar(p, "The key does not work inside a dungeon.", Fx.RED);
			return;
		}
		KeyPortals.open(p, KeyPortals.Kind.CALAMITY);
	}
}

package com.ascend;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * 2.28: the System Tutorial. A short chain of steps that teaches a new Player the mod (the Status window, the Guide,
 * stat points, the dodge, mana and skills, Gates, the Job Change and the Hunter Association). Each step gives a little
 * Gold and XP; finishing it gives stat points and the "System Graduate" title. Steps that are already done (a high-level
 * Player, a cleared Gate) tick off by themselves. It can be skipped or restarted from the Settings screen.
 *
 * The current step is shown in a small tracker on the right of the HUD. Hints can name keys as {status}, {guide},
 * {dash}, {overdrive} and {skill_a}: the client swaps in the player's own key bindings, chat uses the defaults.
 */
public final class Tutorial {
	private Tutorial() {}

	public enum Ev { OPEN_STATUS, OPEN_GUIDE, KILL, SPEND, DASH, SKILL_OVERDRIVE, ENTER_GATE, SKILL_CLASS, ASSOC }

	/** need: how many events (KILL counts); done: ticks the step off without an event (checked every second). */
	public record Step(String title, String hint, Ev ev, int need, Predicate<PlayerData> done) {}

	public static final Step[] STEPS = {
			new Step("Open your Status window", "Press {status}. Your level, stats, skills, daily quest, Shop and Forge live there.",
					Ev.OPEN_STATUS, 1, d -> false),
			new Step("Read the Hunter's Guide", "Press {guide}. It explains mana, skills, Gates, classes and everything else.",
					Ev.OPEN_GUIDE, 1, d -> false),
			new Step("Defeat 5 monsters", "Any hostile monster counts. Kills give XP and Gold, and quick kills chain into a combo.",
					Ev.KILL, 5, d -> false),
			new Step("Spend your stat points", "Each level gives 5 points. In the Status window press + next to a stat, or Auto.",
					Ev.SPEND, 1, d -> d.spentPoints() > 0),
			new Step("Dodge with {dash}", "Dash the way you're moving. You can't be hit during the dash; dodge right as a hit lands for a Perfect Dodge.",
					Ev.DASH, 1, d -> false),
			new Step("Use a skill: Overdrive ({overdrive})", "Reach Lv 5 first. Skills cost MP, the blue bar under your health. It refills by itself; Mana Shards refill it too.",
					Ev.SKILL_OVERDRIVE, 1, d -> d.overdriveUses > 0),
			new Step("Enter a Gate", "Gates are portals with a light beam in the sky. Follow the beam, or hold the Gate Compass the System gave you.",
					Ev.ENTER_GATE, 1, d -> d.gatesCleared > 0),
			new Step("Clear a Gate", "Clear every room and beat the boss. An exit portal opens and you get XP, Gold and chests.",
					null, 1, d -> d.gatesCleared > 0),
			new Step("Change your Job", "At Lv 10: Status window > Job Change. Pick a class and survive the Temple of Trials.",
					null, 1, d -> d.job() != Job.NONE),
			new Step("Use your class skill ({skill_a})", "Your class skills are on Z, X and C (X at Lv 15, C at Lv 25). Watch the skill bar for cooldowns and MP.",
					Ev.SKILL_CLASS, 1, d -> false),
			new Step("Visit the Hunter Association", "Some villages have an Association office. Talk to the Clerk for daily bounties.",
					Ev.ASSOC, 1, d -> d.assoc != null && !d.assoc.isEmpty()),
	};

	public static final int DONE = STEPS.length;

	/** Default key names for chat (the HUD tracker uses the player's real bindings). */
	public static String plain(String s) {
		return s.replace("{status}", "V").replace("{guide}", "H").replace("{dash}", "Left Alt")
				.replace("{overdrive}", "R").replace("{skill_a}", "Z");
	}

	public static void event(ServerPlayer p, Ev ev) {
		PlayerData d = Progress.data(p);
		if (d.tutStep < 0 || d.tutStep >= DONE) return;
		Step s = STEPS[d.tutStep];
		if (s.ev() != ev) return;
		d.tutCount++;
		if (d.tutCount >= s.need()) complete(p, d);
		else Progress.sync(p);
	}

	/** Every second: tick off steps that are already done. */
	public static void tickSecond(ServerPlayer p, PlayerData d) {
		if (d.tutStep < 0 || d.tutStep >= DONE) return;
		if (d.tutStep == 0 && !d.tutStarted) start(p, d);
		if (STEPS[d.tutStep].done().test(d)) complete(p, d);
	}

	private static void start(ServerPlayer p, PlayerData d) {
		d.tutStarted = true;
		Fx.system(p, "[System Tutorial]", "Follow the steps on the right of your screen. " + plain(STEPS[0].title()) + ".", Fx.BLUE);
		Progress.sync(p);
	}

	private static void complete(ServerPlayer p, PlayerData d) {
		int step = d.tutStep;
		int gold = 40 + 20 * step, xp = 25 + 15 * step;
		d.tutStep++;
		d.tutCount = 0;
		Progress.giveGold(p, gold);
		Progress.giveXp(p, xp);
		Fx.sound(p, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.6f);
		if (d.tutStep >= DONE) {
			d.points += 5;
			Fx.system(p, "[System Tutorial complete]", "+5 stat points, +" + gold + " Gold. Title earned: System Graduate. The Guide (H) is always there.", Fx.GOLD);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.2f);
			Progress.checkTitles(p);
		} else {
			Fx.bar(p, "Tutorial " + (step + 1) + "/" + DONE + " done: +" + gold + " Gold, +" + xp + " XP", Fx.GOLD);
			onStepStart(p, d);
			// the next steps may already be done: check again next second (not recursively here)
		}
		Progress.sync(p);
	}

	private static void onStepStart(ServerPlayer p, PlayerData d) {
		Step s = STEPS[d.tutStep];
		Fx.chat(p, "[Tutorial] " + plain(s.title()) + ": " + plain(s.hint()), Fx.BLUE);
		if (s.ev() == Ev.ENTER_GATE && !d.tutCompassGiven) { // the System hands out one Gate Compass
			d.tutCompassGiven = true;
			ItemStack compass = new ItemStack(Content.GATE_COMPASS);
			if (!p.getInventory().add(compass)) p.drop(compass, false);
			Fx.chat(p, "[System] You received a Gate Compass. Hold it to see where the nearest Gate is.", Fx.GOLD);
		}
	}

	/** Settings screen: 0 skip, 1 restart. */
	public static void control(ServerPlayer p, int action) {
		PlayerData d = Progress.data(p);
		if (action == 0) {
			if (d.tutStep >= DONE) return;
			d.tutStep = DONE;
			d.tutSkipped = true;
			Fx.chat(p, "[System] Tutorial skipped. You can restart it in Settings; the Guide (H) is always there.", Fx.BLUE);
		} else {
			d.tutStep = 0;
			d.tutCount = 0;
			d.tutStarted = false;
			d.tutSkipped = false;
			Fx.chat(p, "[System] Tutorial restarted.", Fx.BLUE);
		}
		Progress.sync(p);
	}
}

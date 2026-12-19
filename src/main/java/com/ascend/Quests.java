package com.ascend;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Daily Quest: "Training to Become Strong".
 * Every Minecraft day you get three tasks: kill monsters, run, and mine blocks.
 * Finish them for XP, stat points and gold. Ignore them (while playing at least 15 minutes of that day)
 * and the System drags you into the Penalty Zone. Turn that off with /ascend config penalty false.
 */
public final class Quests {
	private Quests() {}

	private static final Map<UUID, double[]> LAST_POS = new HashMap<>();

	public static long today(ServerPlayer p) {
		return p.server.overworld().getDayTime() / 24000L;
	}

	public static void onKill(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (d.questDone) return;
		d.questKills++;
		checkDone(p, d);
	}

	public static void onBlockBroken(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (d.questDone) return;
		d.questBlocks++;
		checkDone(p, d);
	}

	/** Called once a second for each player. */
	public static void tickSecond(ServerPlayer p, PlayerData d) {
		long day = today(p);
		if (d.questDay != day) {
			boolean failed = d.questDay >= 0 && !d.questDone && d.questOnline >= 900; // played 15+ min of that day
			d.questDay = day;
			d.questKills = 0;
			d.questBlocks = 0;
			d.questMeters = 0;
			d.questOnline = 0;
			d.questDone = false;
			if (failed && AscendWorld.get(p.server).penaltyEnabled && !Instances.isInside(p)) {
				Fx.system(p, "[Warning]", "You failed to complete the Daily Quest.", Fx.RED);
				Fx.system(p, "[Penalty Quest]", "You will be moved to the Penalty Zone.", Fx.RED);
				Fx.later(60, () -> Instances.startPenalty(p));
			} else {
				Fx.system(p, "[Daily Quest] Training to Become Strong",
						"Kill " + Formulas.questKills(d.level) + " monsters, run " + Formulas.questMeters(d.level) + " m, mine " + Formulas.questBlocks(d.level) + " blocks.", Fx.BLUE);
			}
		}
		if (!d.questDone) d.questOnline++;
	}

	/** Track running distance (called every tick). */
	public static void trackMovement(ServerPlayer p, PlayerData d) {
		double[] last = LAST_POS.get(p.getUUID());
		double x = p.getX(), z = p.getZ();
		LAST_POS.put(p.getUUID(), new double[]{x, z});
		if (last == null || d.questDone || p.isPassenger() || p.isSpectator() || p.getAbilities().flying) return;
		double dist = Math.hypot(x - last[0], z - last[1]);
		if (dist > 0.05 && dist < 2.5) { // ignore teleports
			d.questMeters += (float) dist;
			if (p.tickCount % 20 == 0) checkDone(p, d);
		}
	}

	public static void forget(ServerPlayer p) {
		LAST_POS.remove(p.getUUID());
	}

	private static void checkDone(ServerPlayer p, PlayerData d) {
		if (d.questDone) return;
		if (d.questKills >= Formulas.questKills(d.level) && d.questMeters >= Formulas.questMeters(d.level)
				&& d.questBlocks >= Formulas.questBlocks(d.level)) {
			d.questDone = true;
			d.questsCompleted++;
			int xp = Formulas.xpToNext(d.level) / 2 + 100;
			d.points += 3;
			d.gold += 100;
			p.setHealth(p.getMaxHealth());
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
			Fx.system(p, "[Daily Quest Complete]", "Rewards: " + xp + " XP, 3 stat points, 100 Gold, full recovery.", Fx.GOLD);
			Progress.giveXp(p, xp);
			Progress.checkTitles(p);
		}
	}
}

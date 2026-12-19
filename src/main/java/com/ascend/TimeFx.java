package com.ascend;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * 2.27: real slow motion for a moment (Perfect Dodge, boss kills), using the game's own tick rate, the same thing
 * /tick rate uses, so the world and your own movement slow down together and the client stays smooth.
 *
 * It only happens when it can't bother anyone: every player on the server must be near the moment (in practice:
 * single player, or a party fighting together) and none of them may have screen effects off. It never touches a tick
 * rate someone set with /tick, and it always comes back to 20 (also when the server stops).
 */
public final class TimeFx {
	private TimeFx() {}

	private static final float NORMAL = 20f;
	private static boolean active;
	private static float ourRate;
	private static long holdUntil, endAt; // real milliseconds
	private static final java.util.Map<java.util.UUID, Long> LAST = new java.util.HashMap<>();

	/**
	 * Slow the game to {@code rate} ticks/second for {@code holdMs} real milliseconds, then ease back to normal over
	 * {@code easeMs}. {@code who} is the player it is for (a per-player cooldown keeps it from repeating too often).
	 */
	public static void slow(ServerLevel level, Vec3 at, ServerPlayer who, float rate, int holdMs, int easeMs, int cooldownMs) {
		MinecraftServer server = level.getServer();
		var trm = server.tickRateManager();
		long now = System.currentTimeMillis();
		if (trm.isSprinting() || trm.isFrozen()) return;
		if (active) {
			if (now + holdMs + easeMs <= endAt) return; // a longer moment is already playing (a longer one takes over)
		} else if (Math.abs(trm.tickrate() - NORMAL) > 0.01f) return; // someone set /tick: leave it alone
		if (who != null) {
			Long last = LAST.get(who.getUUID());
			if (last != null && now - last < cooldownMs) return;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (p.level() != level || p.position().distanceTo(at) > 80) return; // someone elsewhere would be slowed for nothing
			PlayerData pd = Progress.data(p);
			if (pd.fxLevel <= 0 || !pd.option(PlayerData.OPT_NO_SLOWMO)) return;
		}
		if (who != null) LAST.put(who.getUUID(), now);
		active = true;
		ourRate = rate;
		holdUntil = now + holdMs;
		endAt = holdUntil + easeMs;
		trm.setTickRate(rate);
	}

	/** 2.29: a hit-stop for a finisher's big hit: about a sixth of a second at a crawl, then straight back. */
	public static void hitStop(ServerPlayer p) {
		slow(p.serverLevel(), p.position(), null, 6f, 100, 0, 0);
	}

	/** Every server tick (which runs slower while this is active, so it works in real milliseconds). */
	public static void tick(MinecraftServer server) {
		if (!active) return;
		var trm = server.tickRateManager();
		if (Math.abs(trm.tickrate() - ourRate) > 0.01f) { // someone used /tick meanwhile: leave it to them
			active = false;
			return;
		}
		long now = System.currentTimeMillis();
		if (now < holdUntil) return;
		if (now >= endAt) {
			trm.setTickRate(NORMAL);
			active = false;
			return;
		}
		float t = (now - holdUntil) / (float) Math.max(1, endAt - holdUntil);
		float base = ourRate;
		ourRate = Math.min(NORMAL, Math.max(base, base + (NORMAL - base) * t)); // ease back up
		trm.setTickRate(ourRate);
	}

	public static void reset(MinecraftServer server) {
		if (active && Math.abs(server.tickRateManager().tickrate() - ourRate) < 0.01f) server.tickRateManager().setTickRate(NORMAL);
		active = false;
		LAST.clear();
	}
}

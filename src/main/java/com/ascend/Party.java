package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 2.32: hunter parties (up to 4 players). Party members can't hurt each other, share XP and Gold from kills
 * (members within 48 blocks get 60% of what the killer gets, on top: the killer loses nothing), and see each other's
 * health on the HUD. Parties last until the server stops. /ascend party invite|accept|decline|leave|kick|list.
 */
public final class Party {
	private Party() {}

	public static final int MAX = 4;
	private static final Map<UUID, Group> OF = new HashMap<>();
	private static final Map<UUID, UUID> INVITES = new HashMap<>(); // invitee -> inviter
	private static final Map<UUID, Long> INVITE_TIME = new HashMap<>();

	private static final class Group {
		UUID leader;
		final List<UUID> members = new ArrayList<>();
	}

	public static boolean together(net.minecraft.world.entity.Entity a, net.minecraft.world.entity.Entity b) {
		if (a == null || b == null || a == b) return false;
		Group g = OF.get(a.getUUID());
		return g != null && g == OF.get(b.getUUID());
	}

	/** 2.39: the party leader, if online (null when not in a party). */
	public static ServerPlayer leader(ServerPlayer p) {
		Group g = OF.get(p.getUUID());
		return g == null ? null : p.server.getPlayerList().getPlayer(g.leader);
	}

	public static List<ServerPlayer> members(ServerPlayer p) {
		Group g = OF.get(p.getUUID());
		List<ServerPlayer> out = new ArrayList<>();
		if (g == null) return out;
		for (UUID id : g.members) {
			ServerPlayer m = p.server.getPlayerList().getPlayer(id);
			if (m != null) out.add(m);
		}
		return out;
	}

	private static MutableComponent button(String label, String command, String hover, int color) {
		return Component.literal("[" + label + "]").withStyle(s -> s.withColor(color & 0xFFFFFF).withBold(true)
				.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
	}

	public static int invite(ServerPlayer p, ServerPlayer target) {
		if (target == p) return fail(p, "You can't invite yourself.");
		Group g = OF.get(p.getUUID());
		if (g != null && !g.leader.equals(p.getUUID())) return fail(p, "Only the party leader can invite.");
		if (g != null && g.members.size() >= MAX) return fail(p, "Your party is full (" + MAX + ").");
		if (OF.containsKey(target.getUUID())) return fail(p, target.getName().getString() + " is already in a party.");
		INVITES.put(target.getUUID(), p.getUUID());
		INVITE_TIME.put(target.getUUID(), System.currentTimeMillis());
		Fx.chat(p, "Party invite sent to " + target.getName().getString() + ".", Fx.BLUE);
		target.sendSystemMessage(Component.literal("[Party] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
				.append(Component.literal(p.getName().getString() + " invites you to their party. ").withStyle(s -> s.withColor(0xE6E6E6).withBold(false)))
				.append(button("Accept", "/ascend party accept", "Join the party", 0xFF6BFF8E)).append(Component.literal(" "))
				.append(button("Decline", "/ascend party decline", "Say no", 0xFFFF8080)));
		Fx.sound(target, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, 1.4f);
		return 1;
	}

	public static int accept(ServerPlayer p) {
		UUID from = INVITES.remove(p.getUUID());
		Long at = INVITE_TIME.remove(p.getUUID());
		if (from == null || at == null || System.currentTimeMillis() - at > 120_000) return fail(p, "You have no party invite (they last 2 minutes).");
		ServerPlayer leader = p.server.getPlayerList().getPlayer(from);
		if (leader == null) return fail(p, "That hunter has left.");
		Group g = OF.get(from);
		if (g == null) {
			g = new Group();
			g.leader = from;
			g.members.add(from);
			OF.put(from, g);
		}
		if (g.members.size() >= MAX) return fail(p, "That party is full.");
		g.members.add(p.getUUID());
		OF.put(p.getUUID(), g);
		for (ServerPlayer m : members(p)) Fx.chat(m, "[Party] " + p.getName().getString() + " joined the party (" + g.members.size() + "/" + MAX + ").", Fx.GREEN);
		return 1;
	}

	public static int decline(ServerPlayer p) {
		UUID from = INVITES.remove(p.getUUID());
		INVITE_TIME.remove(p.getUUID());
		if (from == null) return fail(p, "You have no party invite.");
		ServerPlayer leader = p.server.getPlayerList().getPlayer(from);
		if (leader != null) Fx.chat(leader, "[Party] " + p.getName().getString() + " declined.", Fx.BLUE);
		Fx.chat(p, "Invite declined.", Fx.BLUE);
		return 1;
	}

	public static int leave(ServerPlayer p) {
		if (!OF.containsKey(p.getUUID())) return fail(p, "You're not in a party.");
		remove(p.server, p.getUUID(), p.getName().getString() + " left the party.");
		Fx.chat(p, "You left the party.", Fx.BLUE);
		sendHud(p);
		return 1;
	}

	public static int kick(ServerPlayer p, ServerPlayer target) {
		Group g = OF.get(p.getUUID());
		if (g == null || !g.leader.equals(p.getUUID())) return fail(p, "Only the party leader can kick.");
		if (OF.get(target.getUUID()) != g || target == p) return fail(p, target.getName().getString() + " isn't in your party.");
		remove(p.server, target.getUUID(), target.getName().getString() + " was removed from the party.");
		Fx.chat(target, "You were removed from the party.", Fx.RED);
		sendHud(target);
		return 1;
	}

	public static int list(ServerPlayer p) {
		Group g = OF.get(p.getUUID());
		if (g == null) {
			Fx.chat(p, "You're not in a party. Invite someone: /ascend party invite <name>", Fx.BLUE);
			return 1;
		}
		StringBuilder sb = new StringBuilder("[Party] ");
		for (UUID id : g.members) {
			ServerPlayer m = p.server.getPlayerList().getPlayer(id);
			String n = m == null ? "(offline)" : m.getName().getString() + " Lv " + Progress.data(m).level;
			sb.append(id.equals(g.leader) ? "★ " : "").append(n).append("   ");
		}
		Fx.chat(p, sb.toString(), Fx.GREEN);
		return 1;
	}

	private static void remove(net.minecraft.server.MinecraftServer server, UUID who, String message) {
		Group g = OF.remove(who);
		if (g == null) return;
		g.members.remove(who);
		if (g.members.size() <= 1) { // a party of one isn't a party
			for (UUID id : g.members) {
				OF.remove(id);
				ServerPlayer m = server.getPlayerList().getPlayer(id);
				if (m != null) {
					Fx.chat(m, "[Party] " + message + " The party has disbanded.", Fx.BLUE);
					sendHud(m);
				}
			}
			return;
		}
		if (g.leader.equals(who)) g.leader = g.members.get(0);
		for (UUID id : g.members) {
			ServerPlayer m = server.getPlayerList().getPlayer(id);
			if (m != null) Fx.chat(m, "[Party] " + message, Fx.BLUE);
		}
	}

	private static int fail(ServerPlayer p, String msg) {
		Fx.chat(p, msg, Fx.RED);
		return 0;
	}

	public static void onLeave(ServerPlayer p) {
		INVITES.remove(p.getUUID());
		if (OF.containsKey(p.getUUID())) remove(p.server, p.getUUID(), p.getName().getString() + " went offline.");
	}

	/** Shared rewards: members near the killer get 60% of the kill's XP and Gold. */
	public static void shareKill(ServerPlayer killer, int xp, int gold) {
		if (!OF.containsKey(killer.getUUID()) || (xp <= 0 && gold <= 0)) return;
		for (ServerPlayer m : members(killer)) {
			if (m == killer || m.level() != killer.level() || m.distanceToSqr(killer) > 48 * 48 || !m.isAlive()) continue;
			int sx = Math.round(xp * 0.6f), sg = Math.round(gold * 0.6f);
			Progress.giveGold(m, sg);
			Progress.giveXp(m, sx);
		}
	}

	/** Every second: party health bars for the HUD ("name|hp|max|level|color;..."). */
	public static void tickSecond(ServerPlayer p) {
		if (OF.containsKey(p.getUUID())) sendHud(p);
	}

	private static final Map<UUID, String> LAST_HUD = new HashMap<>();

	private static void sendHud(ServerPlayer p) {
		StringBuilder sb = new StringBuilder();
		for (ServerPlayer m : members(p)) {
			if (m == p) continue;
			PlayerData d = Progress.data(m);
			sb.append(m.getName().getString()).append('|').append(Math.round(m.getHealth())).append('|').append(Math.round(m.getMaxHealth()))
					.append('|').append(d.level).append('|').append(d.job().color & 0xFFFFFF)
					.append('|').append(m.level() == p.level() ? (int) Math.sqrt(m.distanceToSqr(p)) : -1).append(';');
		}
		String s = sb.toString();
		if (s.equals(LAST_HUD.get(p.getUUID()))) return;
		LAST_HUD.put(p.getUUID(), s);
		ServerPlayNetworking.send(p, new Payloads.PartyHud(s));
	}

	public static void forget(ServerPlayer p) {
		LAST_HUD.remove(p.getUUID());
	}
}

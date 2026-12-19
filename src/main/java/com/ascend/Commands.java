package com.ascend;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Player commands:  /ascend respec, /ascend leave, /ascend job reset
 * Cheat commands (op / cheats on): /ascend level, xp, gold, gate, rival, penalty, reset, config
 */
public final class Commands {
	private Commands() {}

	private static void ok(CommandContext<CommandSourceStack> ctx, String text) {
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
	}

	private static final String[] FX_NAMES = {"Off", "Low", "Medium", "High"};

	private static int fxLevel(ServerPlayer p, int level) {
		PlayerData d = Progress.data(p);
		if (level >= 0) {
			d.fxLevel = level;
			Progress.sync(p);
		}
		Fx.chat(p, "Screen effects: " + FX_NAMES[d.fxLevel] + (level >= 0 ? "" : "   (/ascend fx off | low | medium | high)")
				+ (d.fxLevel == 0 ? "  - no flashes, glows or slow motion" : ""), Fx.BLUE);
		return 1;
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(literal("ascend")
				// ---------------------------------------------------------- everyone
				.then(literal("respec").executes(ctx -> {
					Progress.respec(ctx.getSource().getPlayerOrException());
					return 1;
				}))
				.then(literal("leave").executes(ctx -> Instances.leaveCommand(ctx.getSource().getPlayerOrException()) ? 1 : 0))
				// 2.27 screen effects (dodge/crit flashes, state glows, slow motion): off | low | medium (default) | high
				.then(literal("fx").executes(ctx -> fxLevel(ctx.getSource().getPlayerOrException(), -1))
						.then(literal("off").executes(ctx -> fxLevel(ctx.getSource().getPlayerOrException(), 0)))
						.then(literal("low").executes(ctx -> fxLevel(ctx.getSource().getPlayerOrException(), 1)))
						.then(literal("medium").executes(ctx -> fxLevel(ctx.getSource().getPlayerOrException(), 2)))
						.then(literal("high").executes(ctx -> fxLevel(ctx.getSource().getPlayerOrException(), 3))))
				// 2.21 Hunter Association buttons (clickable chat); each checks that you're at the right staff member
				.then(literal("worldboss")
						.then(literal("where").executes(ctx -> WorldBoss.where(ctx.getSource().getPlayerOrException())))
						.then(literal("start").requires(src -> src.hasPermission(2)).executes(ctx -> WorldBoss.startCommand(ctx.getSource().getPlayerOrException()))))
				.then(literal("party")
						.then(literal("invite").then(argument("player", net.minecraft.commands.arguments.EntityArgument.player())
								.executes(ctx -> Party.invite(ctx.getSource().getPlayerOrException(), net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player")))))
						.then(literal("kick").then(argument("player", net.minecraft.commands.arguments.EntityArgument.player())
								.executes(ctx -> Party.kick(ctx.getSource().getPlayerOrException(), net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player")))))
						.then(literal("accept").executes(ctx -> Party.accept(ctx.getSource().getPlayerOrException())))
						.then(literal("decline").executes(ctx -> Party.decline(ctx.getSource().getPlayerOrException())))
						.then(literal("leave").executes(ctx -> Party.leave(ctx.getSource().getPlayerOrException())))
						.then(literal("list").executes(ctx -> Party.list(ctx.getSource().getPlayerOrException())))
						.then(literal("rumours").executes(ctx -> HunterParties.rumours(ctx.getSource().getPlayerOrException())))
						.then(literal("hire").executes(ctx -> HunterParties.hire(ctx.getSource().getPlayerOrException()))))
				.then(literal("assoc")
						.then(literal("claim").then(argument("bounty", IntegerArgumentType.integer(0, 2))
								.executes(ctx -> HunterAssociation.claim(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "bounty")))))
						.then(literal("sell").then(literal("hand").executes(ctx -> HunterAssociation.sell(ctx.getSource().getPlayerOrException(), false)))
								.then(literal("all").executes(ctx -> HunterAssociation.sell(ctx.getSource().getPlayerOrException(), true))))
						.then(literal("exam").executes(ctx -> HunterAssociation.exam(ctx.getSource().getPlayerOrException()))))
				.then(literal("gates").executes(ctx -> { // every open Gate in the Overworld, nearest first
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					var list = new java.util.ArrayList<>(AscendWorld.get(p.server).gates);
					if (list.isEmpty()) {
						Fx.chat(p, "No Gates are open right now.", Fx.BLUE);
						return 1;
					}
					boolean here = p.level() == p.server.overworld();
					list.sort(java.util.Comparator.comparingDouble(g -> Math.hypot(g.x - p.getX(), g.z - p.getZ())));
					Fx.chat(p, "Open Gates (" + list.size() + "):", Fx.BLUE);
					for (AscendWorld.Gate g : list) {
						String dist = here ? "  " + Math.round(Math.hypot(g.x - p.getX(), g.z - p.getZ())) + "m " + Gates.direction(g.x - p.getX(), g.z - p.getZ()) : "";
						Fx.chat(p, " " + Formulas.gateName(g.rank, g.tier) + (g.red ? " Red" : "") + " Gate at (" + Math.round(g.x) + ", " + Math.round(g.y) + ", " + Math.round(g.z) + ")" + dist,
								Formulas.gateColor(g.rank, g.red));
					}
					return 1;
				}))
				.then(literal("job").then(literal("reset").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					PlayerData d = Progress.data(p);
					Shadows.recallAll(p, false);
					d.jobId = Job.NONE.id;
					Progress.applyStats(p);
					Progress.sync(p);
					Fx.system(p, "[System]", "Your class has been reset. Take the Job Change trial again from Status (V).", Fx.BLUE);
					return 1;
				})))

				// ---------------------------------------------------------- cheats (permission 2)
				.then(literal("level").requires(s -> s.hasPermission(2))
						.then(argument("level", IntegerArgumentType.integer(1, 500)).executes(ctx -> {
							ServerPlayer p = ctx.getSource().getPlayerOrException();
							int target = IntegerArgumentType.getInteger(ctx, "level");
							PlayerData d = Progress.data(p);
							int needed = 0;
							for (int l = d.level; l < target; l++) needed += Formulas.xpToNext(l);
							if (needed > 0) Progress.giveXp(p, needed - d.xp);
							return 1;
						})))
				.then(literal("xp").requires(s -> s.hasPermission(2))
						.then(argument("amount", IntegerArgumentType.integer(1)).executes(ctx -> {
							Progress.giveXp(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "amount"));
							return 1;
						})))
				.then(literal("ult").requires(s -> s.hasPermission(2)).executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					PlayerData d = Progress.data(p);
					if (d.awaken > 0) d.burst = 100;
					else d.ult = 100;
					Progress.sync(p);
					return 1;
				}))
				.then(literal("gold").requires(s -> s.hasPermission(2))
						.then(argument("amount", IntegerArgumentType.integer(1)).executes(ctx -> {
							ServerPlayer p = ctx.getSource().getPlayerOrException();
							Progress.giveGold(p, IntegerArgumentType.getInteger(ctx, "amount"));
							Progress.sync(p);
							return 1;
						})))
				.then(literal("gate").requires(s -> s.hasPermission(2))
						.then(argument("rank", StringArgumentType.word())
								.executes(ctx -> spawnGate(ctx, false))
								.then(literal("red").executes(ctx -> spawnGate(ctx, true)))))
				.then(literal("redmoon").requires(s -> s.hasPermission(2)).executes(ctx -> {
					RedMoon.start(ctx.getSource().getServer());
					return 1;
				}))
				.then(literal("rival").requires(s -> s.hasPermission(2)).executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					int stage = Progress.data(p).rivalStage;
					Rival.challenge(p, stage);
					return 1;
				}))
				.then(literal("penalty").requires(s -> s.hasPermission(2)).executes(ctx -> {
					Instances.startPenalty(ctx.getSource().getPlayerOrException());
					return 1;
				}))
				.then(literal("reset").requires(s -> s.hasPermission(2)).executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					Shadows.recallAll(p, false);
					p.setAttached(Ascend.DATA, new PlayerData());
					Progress.applyStats(p);
					Progress.sync(p);
					ok(ctx, "Ascend data reset.");
					return 1;
				}))
				.then(literal("config").requires(s -> s.hasPermission(2))
						.then(literal("gates").then(argument("on", BoolArgumentType.bool()).executes(ctx -> {
							AscendWorld w = AscendWorld.get(ctx.getSource().getServer());
							w.gatesEnabled = BoolArgumentType.getBool(ctx, "on");
							w.setDirty();
							ok(ctx, "Random gates: " + w.gatesEnabled);
							return 1;
						})))
						.then(literal("gateInterval").then(argument("minutes", IntegerArgumentType.integer(1, 600)).executes(ctx -> {
							AscendWorld w = AscendWorld.get(ctx.getSource().getServer());
							w.gateIntervalMinutes = IntegerArgumentType.getInteger(ctx, "minutes");
							w.setDirty();
							Gates.resetTimer();
							ok(ctx, "A new gate can open every " + w.gateIntervalMinutes + " minutes.");
							return 1;
						})))
						.then(literal("maxGates").then(argument("count", IntegerArgumentType.integer(0, 20)).executes(ctx -> {
							AscendWorld w = AscendWorld.get(ctx.getSource().getServer());
							w.maxGates = IntegerArgumentType.getInteger(ctx, "count");
							w.setDirty();
							ok(ctx, "Max open gates: " + w.maxGates);
							return 1;
						})))
						.then(literal("breakDays").then(argument("days", IntegerArgumentType.integer(1, 100)).executes(ctx -> {
							AscendWorld w = AscendWorld.get(ctx.getSource().getServer());
							w.gateBreakDays = IntegerArgumentType.getInteger(ctx, "days");
							w.setDirty();
							ok(ctx, "Gates break after " + w.gateBreakDays + " Minecraft days.");
							return 1;
						})))
						.then(literal("penalty").then(argument("on", BoolArgumentType.bool()).executes(ctx -> {
							AscendWorld w = AscendWorld.get(ctx.getSource().getServer());
							w.penaltyEnabled = BoolArgumentType.getBool(ctx, "on");
							w.setDirty();
							ok(ctx, "Penalty Zone for skipped daily quests: " + w.penaltyEnabled);
							return 1;
						})))
						.then(literal("rival").then(argument("on", BoolArgumentType.bool()).executes(ctx -> {
							AscendWorld w = AscendWorld.get(ctx.getSource().getServer());
							w.rivalEnabled = BoolArgumentType.getBool(ctx, "on");
							w.setDirty();
							ok(ctx, "Rival encounters: " + w.rivalEnabled);
							return 1;
						})))
						.then(literal("elites").then(argument("on", BoolArgumentType.bool()).executes(ctx -> {
							AscendWorld w = AscendWorld.get(ctx.getSource().getServer());
							w.elitesEnabled = BoolArgumentType.getBool(ctx, "on");
							w.setDirty();
							ok(ctx, "Elite monsters: " + w.elitesEnabled);
							return 1;
						}))))
		);
	}

	private static int spawnGate(CommandContext<CommandSourceStack> ctx, boolean red) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		String letter = StringArgumentType.getString(ctx, "rank").toUpperCase();
		int rank = -1;
		for (int i = 0; i < Formulas.GATE_LETTER.length; i++) if (Formulas.GATE_LETTER[i].equals(letter)) rank = i;
		if (rank < 0) {
			ctx.getSource().sendFailure(Component.literal("Rank must be E, D, C, B, A or S"));
			return 0;
		}
		if (p.level() != p.server.overworld()) {
			ctx.getSource().sendFailure(Component.literal("Gates can only open in the Overworld"));
			return 0;
		}
		Vec3 look = p.getLookAngle();
		Vec3 pos = p.position().add(look.x * 5, 0, look.z * 5);
		Gates.open(p.serverLevel(), pos, rank, red);
		return 1;
	}
}

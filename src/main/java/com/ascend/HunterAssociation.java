package com.ascend;

import com.ascend.entity.HunterNpc;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * 2.21: the Hunter Association. An office in some villages with three staff:
 * <ul>
 *   <li><b>Clerk</b> - the bounty board: three bounties a day (slay Gate monsters, clear a Gate of your rank,
 *       slay any monsters), Gold + XP when done. Claim them back at any Clerk.</li>
 *   <li><b>Appraiser</b> - buys your monster materials for Gold, and appraises the gear in your hand.</li>
 *   <li><b>Rank Examiner</b> - certifies your Hunter rank once you've reached it: a ceremony, a reward per rank,
 *       and the "Licensed Hunter" title.</li>
 * </ul>
 * Everything is talked through in chat with clickable [buttons] (they run /ascend assoc ...).
 */
public final class HunterAssociation {
	private HunterAssociation() {}

	public enum Role {
		CLERK("Association Clerk", 0xFF7FC8FF), APPRAISER("Appraiser", 0xFFFFC94A), EXAMINER("Rank Examiner", 0xFFFF7A7A);
		public final String title;
		public final int color;

		Role(String title, int color) {
			this.title = title;
			this.color = color;
		}
	}

	// ================================================================ villages

	private static final String[] VILLAGES = {"plains", "desert", "savanna", "snowy", "taiga"};
	private static final int WEIGHT = 6; // vanilla house pools total ~60-100, so roughly every other village gets an office

	/** Add the office to each village type's house pool (called when the server starts, before any chunk generates). */
	public static void addToVillages(net.minecraft.server.MinecraftServer server) {
		var pools = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL);
		var element = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.single("ascend:village/hunter_association")
				.apply(net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.RIGID);
		for (String v : VILLAGES) {
			var pool = pools.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("village/" + v + "/houses"));
			if (pool == null) continue;
			var list = ((com.ascend.mixin.StructureTemplatePoolAccessor) pool).ascend$templates();
			for (int i = 0; i < WEIGHT; i++) list.add(element);
		}
	}

	// ================================================================ talking

	public static void talk(ServerPlayer p, HunterNpc npc) {
		Tutorial.event(p, Tutorial.Ev.ASSOC);
		Fx.sound(p, SoundEvents.VILLAGER_AMBIENT, 0.6f, npc.role() == Role.APPRAISER ? 0.8f : 1.1f);
		switch (npc.role()) {
			case CLERK -> clerk(p);
			case APPRAISER -> appraiser(p);
			case EXAMINER -> examiner(p);
		}
	}

	private static void say(ServerPlayer p, Role who, String line) {
		p.sendSystemMessage(Component.literal("[" + who.title + "] ").withStyle(s -> s.withColor(who.color & 0xFFFFFF).withBold(true))
				.append(Component.literal(line).withStyle(s -> s.withColor(0xE6E6E6).withBold(false))));
	}

	private static MutableComponent button(String label, String command, String hover, int color) {
		return Component.literal("[" + label + "]").withStyle(s -> s.withColor(color & 0xFFFFFF).withBold(true)
				.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
	}

	private static boolean nearStaff(ServerPlayer p, Role role) {
		for (HunterNpc n : p.serverLevel().getEntitiesOfClass(HunterNpc.class, p.getBoundingBox().inflate(8)))
			if (n.role() == role) return true;
		if (p.getAbilities().instabuild) return true;
		p.sendSystemMessage(Component.literal("You need to be at a Hunter Association " + role.title + " for that.").withStyle(ChatFormatting.GRAY));
		return false;
	}

	// ================================================================ Clerk: bounties

	private static final String[] KIND_NAME = {"Gate monsters", "Clear a Gate", "Monsters"};

	/** Today's bounties, rolled fresh each Minecraft day. b0..b2: {kind, rank, target, need, have, claimed, gold, xp}. */
	private static CompoundTag board(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		long day = p.server.overworld().getDayTime() / 24000L;
		if (d.assoc.getLong("day") != day || !d.assoc.contains("b0")) {
			d.assoc.putLong("day", day);
			var r = p.getRandom();
			int rank = Math.min(5, Formulas.rankIndex(d.level));
			for (int i = 0; i < 3; i++) {
				CompoundTag b = new CompoundTag();
				b.putInt("kind", i);
				b.putInt("rank", rank);
				if (i == 0) {
					EntityType<?>[] types = Instances.rankTypes(rank);
					EntityType<?> t = types[r.nextInt(types.length)];
					b.putString("target", BuiltInRegistries.ENTITY_TYPE.getKey(t).toString());
					b.putString("name", t.getDescription().getString());
					b.putInt("need", 8 + rank * 2 + r.nextInt(5));
				} else if (i == 1) {
					b.putInt("need", 1);
				} else {
					b.putInt("need", 25 + rank * 5 + r.nextInt(11));
				}
				float scale = i == 1 ? 1.2f : i == 0 ? 0.8f : 0.6f;
				b.putInt("gold", Math.round(Formulas.GATE_GOLD[rank] * scale));
				b.putInt("xp", Math.round(Formulas.GATE_XP[rank] * scale * 0.6f));
				d.assoc.put("b" + i, b);
			}
		}
		return d.assoc;
	}

	private static String describe(CompoundTag b) {
		String rank = Formulas.GATE_LETTER[b.getInt("rank")];
		return switch (b.getInt("kind")) {
			case 0 -> "Slay " + b.getInt("need") + " " + b.getString("name") + "s (" + rank + "-Rank Gates)";
			case 1 -> "Clear a " + rank + "-Rank Gate or higher";
			default -> "Slay " + b.getInt("need") + " monsters anywhere";
		};
	}

	private static void clerk(ServerPlayer p) {
		CompoundTag a = board(p);
		say(p, Role.CLERK, "Welcome, Hunter. Today's bounties for your rank:");
		for (int i = 0; i < 3; i++) {
			CompoundTag b = a.getCompound("b" + i);
			int have = Math.min(b.getInt("have"), b.getInt("need"));
			boolean done = have >= b.getInt("need");
			MutableComponent line = Component.literal("  " + (i + 1) + ". " + describe(b) + "  ").withStyle(ChatFormatting.WHITE)
					.append(Component.literal(have + "/" + b.getInt("need") + "  ").withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY))
					.append(Component.literal(b.getInt("gold") + " G, " + b.getInt("xp") + " XP ").withStyle(ChatFormatting.GOLD));
			if (b.getBoolean("claimed")) line.append(Component.literal("[Claimed]").withStyle(ChatFormatting.DARK_GRAY));
			else if (done) line.append(button("Claim", "/ascend assoc claim " + i, "Collect the reward", Fx.GREEN));
			p.sendSystemMessage(line);
		}
		p.sendSystemMessage(Component.literal("  New bounties every morning. Progress counts from anywhere.").withStyle(ChatFormatting.DARK_GRAY));
	}

	/** Called on every monster kill (Combat). */
	public static void onKill(ServerPlayer p, LivingEntity dead) {
		PlayerData d = Progress.data(p);
		if (!d.assoc.contains("b0")) return;
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).toString();
		bump(p, d, 0, id.equals(d.assoc.getCompound("b0").getString("target")));
		bump(p, d, 2, true);
	}

	/** Called when the player clears a Gate (Instances). */
	public static void onGateCleared(ServerPlayer p, int rank) {
		PlayerData d = Progress.data(p);
		if (!d.assoc.contains("b1")) return;
		bump(p, d, 1, rank >= d.assoc.getCompound("b1").getInt("rank"));
	}

	private static void bump(ServerPlayer p, PlayerData d, int i, boolean counts) {
		if (!counts) return;
		CompoundTag b = d.assoc.getCompound("b" + i);
		if (b.getBoolean("claimed") || b.getInt("have") >= b.getInt("need")) return;
		b.putInt("have", b.getInt("have") + 1);
		if (b.getInt("have") >= b.getInt("need"))
			Fx.system(p, "[Bounty Complete]", describe(b) + ". Claim it at any Association Clerk.", Fx.GREEN);
	}

	public static int claim(ServerPlayer p, int i) {
		if (!nearStaff(p, Role.CLERK)) return 0;
		CompoundTag a = board(p);
		CompoundTag b = a.getCompound("b" + i);
		if (b.getBoolean("claimed") || b.getInt("have") < b.getInt("need")) {
			say(p, Role.CLERK, "That bounty isn't finished yet.");
			return 0;
		}
		b.putBoolean("claimed", true);
		PlayerData d = Progress.data(p);
		a.putInt("done", a.getInt("done") + 1);
		Progress.giveGold(p, b.getInt("gold"));
		Progress.giveXp(p, b.getInt("xp"));
		if (a.getInt("done") % 5 == 0) give(p, new ItemStack(Content.DUNGEON_KEY));
		say(p, Role.CLERK, "Good work. " + b.getInt("gold") + " Gold and " + b.getInt("xp") + " XP, as promised."
				+ (a.getInt("done") % 5 == 0 ? " And for your fifth bounty, a Dungeon Key from the Association." : ""));
		Fx.sound(p, SoundEvents.VILLAGER_YES, 0.8f, 1.1f);
		Progress.checkTitles(p);
		Progress.sync(p);
		return 1;
	}

	// ================================================================ Appraiser: sell materials, appraise gear

	private static int price(ItemStack s) {
		Item item = s.getItem();
		if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Ascend.MOD_ID)) return 0;
		boolean material = item instanceof Content.Material || item == Content.MONSTER_CORE || item == Content.MANA_SHARD || item == Content.ABYSS_SHARD;
		if (!material) return 0;
		Rarity r = s.getRarity();
		return r == Rarity.EPIC ? 150 : r == Rarity.RARE ? 40 : r == Rarity.UNCOMMON ? 12 : 4;
	}

	private static void appraiser(ServerPlayer p) {
		ItemStack hand = p.getMainHandItem();
		int total = 0;
		for (ItemStack s : p.getInventory().items) total += price(s) * s.getCount();
		if (!hand.isEmpty()) {
			String tier = Gear.appraise(hand);
			if (tier != null) say(p, Role.APPRAISER, "Hmm, let me see... " + tier);
			else if (price(hand) > 0) say(p, Role.APPRAISER, hand.getHoverName().getString() + "? I'll pay " + price(hand) + " Gold apiece.");
			else say(p, Role.APPRAISER, "That's not something the Association trades in.");
		} else {
			say(p, Role.APPRAISER, "Monster materials, mana stones, cores... bring them here. Hold gear and I'll appraise it.");
		}
		MutableComponent line = Component.literal("  ");
		if (price(hand) > 0) line.append(button("Sell hand: " + price(hand) * hand.getCount() + " G", "/ascend assoc sell hand", "Sell the stack you're holding", Fx.GOLD)).append("  ");
		if (total > 0) line.append(button("Sell all materials: " + total + " G", "/ascend assoc sell all", "Sells every monster material in your inventory (not gear or keys)", Fx.GOLD));
		else line.append(Component.literal("(you have nothing to sell)").withStyle(ChatFormatting.DARK_GRAY));
		p.sendSystemMessage(line);
	}

	public static int sell(ServerPlayer p, boolean all) {
		if (!nearStaff(p, Role.APPRAISER)) return 0;
		int gold = 0, count = 0;
		if (all) {
			for (ItemStack s : p.getInventory().items) {
				int each = price(s);
				if (each <= 0) continue;
				gold += each * s.getCount();
				count += s.getCount();
				s.setCount(0);
			}
		} else {
			ItemStack s = p.getMainHandItem();
			int each = price(s);
			if (each > 0) {
				gold = each * s.getCount();
				count = s.getCount();
				s.setCount(0);
			}
		}
		if (count == 0) {
			say(p, Role.APPRAISER, "There's nothing there I can buy.");
			return 0;
		}
		Progress.giveGold(p, gold);
		Fx.sound(p, SoundEvents.VILLAGER_TRADE, 0.8f, 0.9f);
		say(p, Role.APPRAISER, "A fair deal: " + count + " item" + (count == 1 ? "" : "s") + " for " + gold + " Gold.");
		Progress.sync(p);
		return 1;
	}

	// ================================================================ Rank Examiner

	private static final int[] RANK_GOLD = {0, 400, 1200, 3000, 8000, 20000, 50000};
	private static final int[] RANK_KEYS = {0, 1, 1, 2, 2, 3, 5};

	private static void examiner(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		int now = Formulas.rankIndex(d.level);
		int cert = d.assoc.contains("cert") ? d.assoc.getInt("cert") : -1;
		if (now > cert) {
			say(p, Role.EXAMINER, cert < 0 ? "An unregistered Hunter? Step onto the scale and let me measure your mana."
					: "Your mana has changed since your last exam. Let me measure you again.");
			p.sendSystemMessage(Component.literal("  ").append(button("Take the Rank Exam", "/ascend assoc exam", "Get certified as " + Formulas.RANKS[now], Fx.RED)));
		} else {
			String next = now + 1 < Formulas.RANKS.length ? " Come back at Level " + Formulas.RANK_LEVEL[now + 1] + " for the " + Formulas.RANKS[now + 1] + " exam." : " There is no rank above yours.";
			say(p, Role.EXAMINER, "You're a certified " + Formulas.RANKS[now] + " Hunter." + next);
		}
	}

	public static int exam(ServerPlayer p) {
		if (!nearStaff(p, Role.EXAMINER)) return 0;
		PlayerData d = Progress.data(p);
		int now = Formulas.rankIndex(d.level);
		int cert = d.assoc.contains("cert") ? d.assoc.getInt("cert") : -1;
		if (now <= cert) {
			say(p, Role.EXAMINER, "You've already been certified at your current rank.");
			return 0;
		}
		d.assoc.putInt("cert", now);
		int gold = 0, keys = 0;
		for (int r = cert + 1; r <= now; r++) { // skipped ranks still pay out
			gold += RANK_GOLD[r];
			keys += RANK_KEYS[r];
		}
		Fx.sound(p, SoundEvents.BEACON_ACTIVATE, 1f, 1.2f);
		Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
		p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 1, 0.4, 0.05);
		Fx.system(p, "[Hunter Association]", "Certified: " + Formulas.RANKS[now] + " Hunter", Formulas.gateColor(Math.min(5, now), false));
		say(p, Role.EXAMINER, "The reading is clear: " + Formulas.RANKS[now] + ". Welcome to the ranks. Your licence fee and equipment allowance:"
				+ (gold > 0 ? " " + gold + " Gold" : "") + (keys > 0 ? ", " + keys + " Dungeon Key" + (keys > 1 ? "s" : "") : "") + ".");
		if (gold > 0) Progress.giveGold(p, gold);
		if (keys > 0) give(p, new ItemStack(Content.DUNGEON_KEY, keys));
		Progress.checkTitles(p);
		Progress.sync(p);
		return 1;
	}

	private static void give(ServerPlayer p, ItemStack s) {
		if (!p.getInventory().add(s)) p.drop(s, false);
	}
}

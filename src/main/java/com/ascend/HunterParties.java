package com.ascend;

import com.ascend.entity.ModEntities;
import com.ascend.entity.WanderingHunter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 2.22 Wandering Hunter parties. Every few minutes a party of 2-4 hunters (around your rank) may show up nearby,
 * roaming and fighting any monster they meet. Right-click one to talk:
 * <ul>
 *   <li>[Rumours]: the nearest open Gate, the nearest System shrine, and (Lv 25+) where a Double Dungeon lies;</li>
 *   <li>[Hire]: the party follows you and fights with you for 10 minutes.</li>
 * </ul>
 * Parties leave after 20 minutes (or when nobody is near). They aren't saved: leftovers vanish when loaded.
 */
public final class HunterParties {
	private HunterParties() {}

	public static final String TAG = "ascend_party", ROGUE = "ascend_rogue";
	private static final String[] FAMILY = {"Han", "Seo", "Kang", "Min", "Yoon", "Baek", "Cha", "Ryu", "Shin", "Ahn", "Jang", "Moon"};
	private static final String[] GIVEN = {"Jiwoo", "Taeho", "Sora", "Haneul", "Dojin", "Yuna", "Minho", "Eunji", "Siwon", "Hyejin", "Joon", "Arin"};
	private static final String[] GUILD = {"White Tiger", "Hunters", "Fiend", "Knight", "Yeon-woo", "Reaper", "Ahjin", "Iron Crow"};

	static final class Party {
		final UUID id = UUID.randomUUID();
		final List<UUID> members = new ArrayList<>();
		final String guild;
		final int rank;
		final long born;
		boolean rogue;
		UUID hiredBy;
		long hiredUntil;

		Party(String guild, int rank, long born) {
			this.guild = guild;
			this.rank = rank;
			this.born = born;
		}
	}

	private static final Map<UUID, Party> PARTIES = new HashMap<>();      // party id -> party
	private static final Map<UUID, UUID> MEMBER = new HashMap<>();        // hunter uuid -> party id

	private static Party partyOf(Entity e) {
		UUID pid = MEMBER.get(e.getUUID());
		return pid == null ? null : PARTIES.get(pid);
	}

	/** Leftovers from an earlier session (no party in memory) are removed when they load. */
	public static boolean isStray(Entity e) {
		return e instanceof WanderingHunter && !MEMBER.containsKey(e.getUUID());
	}

	/** Who this hunter follows: the hiring player, else the party leader (null = nobody). */
	public static Entity anchor(ServerLevel level, WanderingHunter h) {
		Party p = partyOf(h);
		if (p == null) return null;
		if (p.hiredBy != null && level.getGameTime() < p.hiredUntil) {
			ServerPlayer sp = level.getServer().getPlayerList().getPlayer(p.hiredBy);
			if (sp != null && sp.level() == level) return sp;
		}
		for (UUID m : p.members) {
			Entity e = level.getEntity(m);
			if (e != null && e.isAlive()) return e;
		}
		return null;
	}

	public static void tick(MinecraftServer server, long tick) {
		ServerLevel ow = server.overworld();
		if (tick % 100 == 0) cleanup(ow);
		if (tick % 600 != 0) return; // every 30 s
		for (ServerPlayer p : ow.players()) {
			if (p.isSpectator() || Progress.data(p).level < 3) continue;
			boolean near = false;
			for (Party party : PARTIES.values()) {
				for (UUID m : party.members) {
					Entity e = ow.getEntity(m);
					if (e != null && e.distanceToSqr(p) < 128 * 128) near = true;
				}
			}
			if (!near && PARTIES.size() < 4 && ow.random.nextInt(100) < 9) {
				// 2.24: from Lv 30, some parties are rogues - more often at night
				boolean rogue = Progress.data(p).level >= 30 && ow.random.nextInt(100) < (ow.isNight() ? 40 : 15);
				spawnParty(ow, p, rogue);
			}
		}
	}

	private static void cleanup(ServerLevel ow) {
		long now = ow.getGameTime();
		for (Party party : new ArrayList<>(PARTIES.values())) {
			boolean hired = party.hiredBy != null && now < party.hiredUntil;
			if (party.hiredBy != null && !hired) { // contract over
				ServerPlayer sp = ow.getServer().getPlayerList().getPlayer(party.hiredBy);
				if (sp != null) Fx.system(sp, "[" + party.guild + " Guild]", "Our contract's done. Good hunting, Hunter!", 0xFF7FC8FF);
				party.hiredBy = null;
			}
			party.members.removeIf(m -> { // dead, or unloaded (if it loads again later it's removed as a stray)
				Entity e = ow.getEntity(m);
				boolean gone = e == null || !e.isAlive();
				if (gone) MEMBER.remove(m);
				return gone;
			});
			boolean anyoneNear = false;
			for (UUID m : party.members) {
				Entity e = ow.getEntity(m);
				if (e != null && ow.getNearestPlayer(e, 128) != null) anyoneNear = true;
			}
			boolean leave = party.members.isEmpty() || (!hired && (now - party.born > 24000 || (!anyoneNear && now - party.born > 1200)));
			if (leave) {
				for (UUID m : party.members) {
					Entity e = ow.getEntity(m);
					if (e != null) {
						ow.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1, e.getZ(), 10, 0.3, 0.6, 0.3, 0.02);
						e.discard();
					}
					MEMBER.remove(m);
				}
				PARTIES.remove(party.id);
			}
		}
	}

	private static void spawnParty(ServerLevel level, ServerPlayer p, boolean rogue) {
		var r = level.random;
		double a = r.nextDouble() * Math.PI * 2, d = 40 + r.nextDouble() * 20;
		int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		BlockPos ground = new BlockPos(x, y - 1, z);
		if (!level.getFluidState(ground).isEmpty() || !level.getBlockState(ground).isSolid()) return;
		int playerRank = Math.min(5, Formulas.rankIndex(Progress.data(p).level));
		int rank = Math.max(0, Math.min(5, playerRank + r.nextInt(3) - 1));
		if (rogue) rank = Math.min(5, playerRank + r.nextInt(2));
		Party party = new Party(rogue ? "Rogue" : GUILD[r.nextInt(GUILD.length)], rank, level.getGameTime());
		party.rogue = rogue;
		int n = 2 + r.nextInt(3);
		for (int i = 0; i < n; i++) {
			WanderingHunter h = ModEntities.WANDERING_HUNTER.create(level);
			if (h == null) return;
			h.moveTo(x + r.nextDouble() * 3 - 1.5, y, z + r.nextDouble() * 3 - 1.5, r.nextFloat() * 360, 0);
			h.finalizeSpawn(level, level.getCurrentDifficultyAt(ground), MobSpawnType.EVENT, null);
			h.setSkin(r.nextInt(WanderingHunter.SKINS));
			int memberRank = i == 0 ? rank : Math.max(0, rank - r.nextInt(2));
			double scale = 1 + memberRank * 0.9;
			Progress.set(h, Attributes.MAX_HEALTH, Ascend.id("hunter_hp"), scale - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			Progress.set(h, Attributes.ATTACK_DAMAGE, Ascend.id("hunter_dmg"), memberRank * 0.7, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			h.setHealth(h.getMaxHealth());
			h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(memberRank >= 4 ? Items.NETHERITE_SWORD : memberRank >= 2 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
			if (i == 0 || r.nextBoolean()) h.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
			h.setDropChance(EquipmentSlot.MAINHAND, 0f);
			h.setDropChance(EquipmentSlot.OFFHAND, 0f);
			String name = FAMILY[r.nextInt(FAMILY.length)] + " " + GIVEN[r.nextInt(GIVEN.length)];
			h.setCustomName(Component.literal("[" + Formulas.GATE_LETTER[memberRank] + "] ").withStyle(s -> s.withColor(Formulas.gateColor(memberRank, false) & 0xFFFFFF))
					.append(Component.literal(name + (i == 0 ? " ★" : "")).withStyle(ChatFormatting.WHITE)));
			h.addTag(TAG);
			if (rogue) {
				h.addTag(ROGUE);
				h.setCustomName(Component.literal("[" + Formulas.GATE_LETTER[memberRank] + "] Rogue " + name).withStyle(ChatFormatting.RED));
				h.setTarget(p);
			}
			level.addFreshEntity(h);
			party.members.add(h.getUUID());
			MEMBER.put(h.getUUID(), party.id);
		}
		PARTIES.put(party.id, party);
		if (rogue) {
			Fx.system(p, "[WARNING] Rogue Hunters", "A party of rogue hunters has picked you as their target. Fight or run!", Fx.RED);
			Fx.sound(p, SoundEvents.RAID_HORN.value(), 0.6f, 1.2f);
		} else Fx.bar(p, "A party of " + party.guild + " Guild hunters is passing nearby.", 0xFF7FC8FF);
	}

	/** Rogue hunters pay out when they fall: Gold, sometimes a Dungeon Key or Hunter gear. */
	public static void onDeath(net.minecraft.world.entity.LivingEntity dead, net.minecraft.world.damagesource.DamageSource source) {
		if (!(dead instanceof WanderingHunter h) || !h.isRogue() || !(source.getEntity() instanceof ServerPlayer p)) return;
		Party party = partyOf(h);
		int rank = party == null ? 2 : party.rank;
		int gold = 150 * (rank + 1);
		Progress.giveGold(p, gold);
		Fx.bar(p, "Rogue hunter defeated: +" + gold + " Gold", Fx.GOLD);
		var r = p.getRandom();
		if (r.nextFloat() < 0.15f) h.spawnAtLocation(new ItemStack(Content.DUNGEON_KEY));
		Gear.rollGearDrop(p, h, rank >= 4 ? Gear.RIFTBORN : Gear.HUNTER, 0.12f);
		if (party != null) {
			boolean last = true;
			for (UUID m : party.members) {
				Entity e = p.serverLevel().getEntity(m);
				if (e != null && e.isAlive() && e != h) last = false;
			}
			if (last) {
				Progress.data(p).roguesBeaten++;
				Fx.system(p, "[Rogue party defeated]", "The Association will want to hear about this.", Fx.GOLD);
				Progress.checkTitles(p);
			}
		}
	}

	// ---------------------------------------------------------------- talking

	private static MutableComponent button(String label, String command, String hover, int color) {
		return Component.literal("[" + label + "]").withStyle(s -> s.withColor(color & 0xFFFFFF).withBold(true)
				.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
	}

	private static int hirePrice(Party party) {
		return 150 * (party.rank + 1) * party.members.size();
	}

	public static void talk(ServerPlayer p, WanderingHunter h) {
		Party party = partyOf(h);
		if (party == null) return;
		Fx.sound(p, SoundEvents.VILLAGER_AMBIENT, 0.5f, 1.2f);
		String who = h.getCustomName() == null ? "Hunter" : h.getCustomName().getString();
		p.sendSystemMessage(Component.literal("[" + who + ", " + party.guild + " Guild] ").withStyle(s -> s.withColor(0x7FC8FF).withBold(true))
				.append(Component.literal(party.hiredBy != null && p.getUUID().equals(party.hiredBy) ? "We've got your back. Lead the way."
						: "Oh, another hunter! We're clearing monsters around here.").withStyle(s -> s.withColor(0xE6E6E6).withBold(false))));
		MutableComponent line = Component.literal("  ").append(button("Rumours", "/ascend party rumours", "Ask what they've seen", 0xFF7FC8FF));
		if (party.hiredBy == null)
			line.append("  ").append(button("Hire the party: " + hirePrice(party) + " G", "/ascend party hire", "They follow you and fight with you for 10 minutes", Fx.GOLD));
		p.sendSystemMessage(line);
	}

	private static Party nearestParty(ServerPlayer p) {
		Party best = null;
		double bd = 10 * 10;
		for (WanderingHunter h : p.serverLevel().getEntitiesOfClass(WanderingHunter.class, p.getBoundingBox().inflate(10))) {
			Party party = partyOf(h);
			if (party != null && h.distanceToSqr(p) < bd) {
				bd = h.distanceToSqr(p);
				best = party;
			}
		}
		if (best == null) p.sendSystemMessage(Component.literal("There's no hunter party next to you.").withStyle(ChatFormatting.GRAY));
		return best;
	}

	public static int hire(ServerPlayer p) {
		Party party = nearestParty(p);
		if (party == null) return 0;
		if (party.hiredBy != null) {
			p.sendSystemMessage(Component.literal("They're already under contract.").withStyle(ChatFormatting.GRAY));
			return 0;
		}
		PlayerData d = Progress.data(p);
		int price = hirePrice(party);
		if (d.gold < price) {
			Fx.bar(p, "Not enough Gold (" + d.gold + "/" + price + ")", Fx.RED);
			return 0;
		}
		d.gold -= price;
		party.hiredBy = p.getUUID();
		party.hiredUntil = p.serverLevel().getGameTime() + 20 * 600;
		Fx.system(p, "[" + party.guild + " Guild]", "Contract accepted! We'll fight with you for 10 minutes.", 0xFF7FC8FF);
		Fx.sound(p, SoundEvents.VILLAGER_YES, 0.8f, 1f);
		Progress.sync(p);
		return 1;
	}

	public static int rumours(ServerPlayer p) {
		Party party = nearestParty(p);
		if (party == null) return 0;
		ServerLevel level = p.serverLevel();
		List<String> lines = new ArrayList<>();
		var gate = Gates.nearestInfo(p);
		if (gate != null)
			lines.add("There's an open " + Formulas.GATE_LETTER[Math.min(5, gate.getInt("rank"))] + "-Rank Gate " + gate.getInt("dist") + "m " + gate.getString("dir") + " of here. Look for the light beam.");
		BlockPos shrine = locate(level, p.blockPosition(), "shrines", 40);
		if (shrine != null) lines.add("An old System shrine stands about " + dist(p, shrine) + " to the " + dir(p, shrine) + ". The Monolith still answers.");
		BlockPos camp = locate(level, p.blockPosition(), "hunter_camps", 30);
		if (camp != null) lines.add("A party went missing near " + dist(p, camp) + " " + dir(p, camp) + ". Their camp's still there, probably.");
		if (Progress.data(p).level >= 25) {
			BlockPos temple = locate(level, p.blockPosition(), "double_dungeons", 80);
			if (temple != null) lines.add("...Have you heard of the Double Dungeon? A temple under a dungeon, " + dist(p, temple) + " " + dir(p, temple)
					+ ". Nobody who went in came back the same. Read its Commandments carefully.");
		} else lines.add("They say there's a temple where the statues move. Not for low ranks like us, though.");
		if (lines.isEmpty()) lines.add("Quiet around here. Too quiet.");
		for (String s : lines) p.sendSystemMessage(Component.literal("  • " + s).withStyle(ChatFormatting.GRAY));
		return 1;
	}

	private static BlockPos locate(ServerLevel level, BlockPos from, String tag, int radiusChunks) {
		var key = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, Ascend.id(tag));
		var set = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getTag(key);
		if (set.isEmpty()) return null;
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, set.get(), from, radiusChunks, false);
		return found == null ? null : found.getFirst();
	}

	private static String dist(ServerPlayer p, BlockPos b) {
		int d = (int) Math.hypot(b.getX() - p.getX(), b.getZ() - p.getZ());
		return d > 1000 ? (d / 100) / 10.0 + "km" : d + "m";
	}

	private static String dir(ServerPlayer p, BlockPos b) {
		double dx = b.getX() - p.getX(), dz = b.getZ() - p.getZ();
		String[] names = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};
		double ang = Math.toDegrees(Math.atan2(-dx, dz));
		return names[(int) Math.floorMod(Math.round(ang / 45.0), 8)];
	}
}

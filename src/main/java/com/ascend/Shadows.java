package com.ascend;

import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shadow Sovereign: Arise (Z), Shadow Exchange (X), Sovereign's Domain (C).
 *
 * Shadows are normal mobs with two tags: "ascend_shadow" and "ascend_owner:<uuid>".
 * Every tick we point them at the nearest enemy (or make them follow you), and damage
 * rules in Combat stop them hurting players. Your army is saved as a list of mob types,
 * so you can recall them and summon them again anywhere.
 */
public final class Shadows {
	private Shadows() {}

	public static final String TAG = "ascend_shadow";
	public static final String OWNER_PREFIX = "ascend_owner:";

	/** tier: 0 = soldier, 1 = elite (elites / big monsters), 2 = commander (bosses). */
	private record Corpse(String type, Vec3 pos, long tick, String name, int tier, String dim) {}

	// ================================================================ 2.25 army entries: levels, grades, names

	/**
	 * One soldier of the army. Saved as "type|name|tier|xp|id|nick" (older saves "type|name|strong" still load).
	 * Shadows level up from their own kills (capped at half your level, max 50). At Lv 25 a Soldier becomes a
	 * Knight and an Elite an Elite Knight. Commanders come only from bosses and have their own names.
	 */
	public static final class Entry {
		public String type, name, id, nick;
		public int tier, xp;

		public static Entry parse(String s) {
			String[] p = s.split("\\|", -1);
			Entry e = new Entry();
			e.type = p[0];
			e.name = p.length > 1 ? p[1] : "";
			e.tier = p.length > 2 ? parseInt(p[2]) : 0;
			e.xp = p.length > 3 ? parseInt(p[3]) : 0;
			e.id = p.length > 4 && !p[4].isEmpty() ? p[4] : Long.toString(Math.abs(new java.util.Random().nextLong()) % 2176782336L, 36);
			e.nick = p.length > 5 ? p[5] : "";
			return e;
		}

		private static int parseInt(String s) {
			try {
				return Integer.parseInt(s.trim());
			} catch (NumberFormatException ex) {
				return 0;
			}
		}

		public String encode() {
			return type + "|" + name + "|" + tier + "|" + xp + "|" + id + "|" + nick;
		}

		public String baseName() {
			if (!name.isEmpty()) return name;
			EntityType<?> t = EntityType.byString(type).orElse(null);
			return t == null ? type : t.getDescription().getString();
		}

		public int level(int playerLevel) {
			int cap = Math.max(1, Math.min(50, playerLevel / 2));
			return Math.min(cap, 1 + (int) Math.pow(xp / 25.0, 1 / 1.6));
		}

		public String grade(int playerLevel) {
			int lvl = level(playerLevel);
			return tier >= 2 ? "Commander" : tier == 1 ? (lvl >= 25 ? "Elite Knight" : "Elite") : (lvl >= 25 ? "Knight" : "Soldier");
		}

		/** Extra health / damage multipliers from the grade. */
		public double[] gradeBonus(int playerLevel) {
			return switch (grade(playerLevel)) {
				case "Commander" -> new double[]{2.0, 1.0};
				case "Elite Knight" -> new double[]{1.3, 0.7};
				case "Elite" -> new double[]{1.0, 0.5};
				case "Knight" -> new double[]{0.3, 0.3};
				default -> new double[]{0, 0};
			};
		}

		public String title(int playerLevel) {
			String who = nick.isEmpty() ? baseName() : nick + " (" + baseName() + ")";
			return grade(playerLevel) + " " + who + "  Lv " + level(playerLevel);
		}
	}

	static String displayName(String entry) {
		Entry e = Entry.parse(entry);
		return e.nick.isEmpty() ? e.baseName() : e.nick;
	}

	private static final String[] COMMANDER_NAMES = {"Kael", "Varn", "Mourn", "Ashen", "Vesper", "Thorne", "Grimhold", "Raze", "Sorrow", "Nyx", "Calder", "Ebon"};
	public static final String SID = "ascend_sid:";

	public static int commanderLimit(int level) {
		return Math.min(4, 1 + level / 25);
	}

	private static final Map<UUID, List<Corpse>> CORPSES = new HashMap<>();
	private static long now;

	public static boolean isShadow(Entity e) {
		return e.getTags().contains(TAG);
	}

	public static UUID ownerId(Entity e) {
		for (String t : e.getTags()) {
			if (t.startsWith(OWNER_PREFIX)) {
				try {
					return UUID.fromString(t.substring(OWNER_PREFIX.length()));
				} catch (IllegalArgumentException ignored) {
					return null;
				}
			}
		}
		return null;
	}

	public static ServerPlayer owner(Entity e) {
		UUID id = ownerId(e);
		if (id == null || e.getServer() == null) return null;
		return e.getServer().getPlayerList().getPlayer(id);
	}

	public static boolean canExtract(LivingEntity e) {
		return e instanceof Mob && e instanceof Enemy && !(e instanceof Creeper) && !(e instanceof Ghast)
				&& !(e instanceof EnderDragon) && !(e instanceof WitherBoss) && !(e instanceof Warden);
	}

	/** Remember monsters this player killed so Arise can raise them. */
	public static void recordCorpse(ServerPlayer p, LivingEntity dead) {
		if (!canExtract(dead)) return;
		ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
		String name = dead.hasCustomName() ? dead.getCustomName().getString() : dead.getType().getDescription().getString();
		name = name.replace("★ ", "").replace("Abyssal Elite ", "").replace("Elite ", "").replace("Abyssal ", "").replace("|", "");
		boolean boss = dead.getMaxHealth() >= 300 || RealmBosses.isBoss(dead) || Structures.isGuardian(dead) || dead.getTags().contains("ascend_boss");
		boolean strong = dead.getTags().contains(Elites.TAG) || dead.getMaxHealth() >= 100;
		List<Corpse> list = CORPSES.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
		list.add(new Corpse(key.toString(), dead.position(), now, name, boss ? 2 : strong ? 1 : 0, dead.level().dimension().location().toString()));
		while (list.size() > 12) list.remove(0);
	}

	/** Shadows currently out in the world, per owner. */
	private static final Map<UUID, List<Mob>> ACTIVE = new HashMap<>();

	public static List<Mob> activeShadows(ServerPlayer p) {
		List<Mob> list = ACTIVE.get(p.getUUID());
		if (list == null) return new ArrayList<>();
		list.removeIf(m -> m.isRemoved() || !m.isAlive());
		return new ArrayList<>(list);
	}

	/** True if this shadow belongs to a live army (otherwise it is a leftover from a previous session). */
	public static boolean isTracked(Entity e) {
		UUID id = ownerId(e);
		if (id == null) return false;
		List<Mob> list = ACTIVE.get(id);
		return list != null && list.contains(e);
	}

	/** Every tick: control all shadows, and remove any whose owner left or changed dimension. */
	public static void tickAll(net.minecraft.server.MinecraftServer server, long tick) {
		now = tick;
		Iterator<Map.Entry<UUID, List<Mob>>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, List<Mob>> entry = it.next();
			ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
			List<Mob> list = entry.getValue();
			list.removeIf(m -> m.isRemoved() || !m.isAlive());
			if (owner == null) {
				for (Mob m : list) m.discard();
				it.remove();
				continue;
			}
			for (Mob m : new ArrayList<>(list)) tickShadow(m, owner, tick);
			if (list.isEmpty()) it.remove();
		}
	}

	// ================================================================ skills

	public static boolean use(ServerPlayer p, PlayerData d, int slot) {
		return switch (slot) {
			case Formulas.SKILL_A -> arise(p, d);
			case Formulas.SKILL_B -> exchange(p, d);
			case Formulas.ULTIMATE -> domain(p, d);
			default -> false;
		};
	}

	private static boolean arise(ServerPlayer p, PlayerData d) {
		List<Corpse> list = CORPSES.getOrDefault(p.getUUID(), new ArrayList<>());
		String dim = p.level().dimension().location().toString();
		list.removeIf(c -> now - c.tick() > 600 || !c.dim().equals(dim) || c.pos().distanceTo(p.position()) > 24);
		if (list.isEmpty()) {
			Fx.bar(p, "No fallen monsters nearby to raise (kill some first)", Fx.RED);
			return false;
		}
		int capacity = Formulas.shadowCapacity(d.level) + d.echoesAbsorbed * 2; // 2.23: Sovereign's Echoes
		ServerLevel level = p.serverLevel();
		Skills.shout(p, "Arise", Fx.PURPLE);
		Fx.sound(p, SoundEvents.WITHER_AMBIENT, 0.7f, 0.6f);
		int raised = 0;
		Iterator<Corpse> it = list.iterator();
		while (it.hasNext() && raised < 3) {
			Corpse c = it.next();
			it.remove();
			if (d.shadows.size() >= capacity && !releaseOne(p, d)) {
				Fx.bar(p, "Your shadow army is full of elite soldiers (" + capacity + "). Level up for more.", Fx.RED);
				break;
			}
			Entry en = Entry.parse(c.type() + "|" + c.name() + "|" + c.tier());
			if (en.tier == 2) { // a boss becomes a named Commander, if there's room for one
				long commanders = d.shadows.stream().filter(s -> Entry.parse(s).tier >= 2).count();
				if (commanders >= commanderLimit(d.level)) {
					en.tier = 1;
					Fx.chat(p, "[System] You can't command more than " + commanderLimit(d.level) + " Commanders yet. " + c.name() + " rises as an Elite.", 0xFF8888AA);
				} else {
					java.util.Set<String> used = new java.util.HashSet<>();
					for (String s : d.shadows) used.add(Entry.parse(s).nick);
					for (String n : COMMANDER_NAMES) if (!used.contains(n)) {
						en.nick = n;
						break;
					}
				}
			}
			String entry = en.encode();
			// the shadow climbs out of the ground as the hand rises (Arise pose: palm up at ~9 ticks):
			// a dark pool, a violet column, black smoke
			Vec3 at = c.pos();
			Fx.particles(level, ParticleTypes.SQUID_INK, at.add(0, 0.2, 0), 10, 0.5, 0.02);
			Fx.later(9, () -> {
				Vfx.wave(level, at, 1.8, 0x6A2CFF, 12);
				Vfx.pillar(level, at, 3.2, 0.9, 0x7A4CFF, 16);
				Fx.particles(level, ParticleTypes.SQUID_INK, at.add(0, 0.5, 0), 20, 0.5, 0.05);
			});
			if (summon(p, entry, c.pos(), 9) != null) {
				d.shadows.add(entry);
				raised++;
				Fx.chat(p, "[System] " + c.name() + " has become your " + (en.tier >= 2 ? "Commander, " + en.nick : en.tier == 1 ? "elite shadow soldier" : "shadow soldier")
						+ ". (" + d.shadows.size() + "/" + capacity + ")", Fx.PURPLE);
				if (en.tier >= 2) {
					Progress.bigTitle(p, "ARISE", "Commander " + en.nick + " kneels before you", 0xFF8A5CFF);
					Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.6f, 0.8f);
				} else if (en.tier == 1) Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.4f, 1.4f);
			}
		}
		return raised > 0;
	}

	private static boolean exchange(ServerPlayer p, PlayerData d) {
		List<Mob> out = activeShadows(p);
		if (!out.isEmpty()) {
			recallAll(p, true);
			Skills.shout(p, "Shadow Exchange: recall", Fx.PURPLE);
			return true;
		}
		if (d.shadows.isEmpty()) {
			Fx.bar(p, "You have no shadow soldiers yet. Use Arise (Z) on fallen monsters.", Fx.RED);
			return false;
		}
		Skills.shout(p, "Shadow Exchange: summon", Fx.PURPLE);
		Fx.sound(p, SoundEvents.WITHER_AMBIENT, 0.6f, 0.8f);
		int i = 0;
		for (String type : d.shadows) {
			double a = Math.PI * 2 * i / d.shadows.size();
			Vec3 pos = p.position().add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5);
			Vfx.pillar(p.serverLevel(), pos, 2.6, 0.7, 0x7A4CFF, 12);
			Fx.particles(p.serverLevel(), ParticleTypes.SQUID_INK, pos.add(0, 0.5, 0), 12, 0.4, 0.05);
			summon(p, type, pos);
			i++;
		}
		return true;
	}

	static boolean domain(ServerPlayer p, PlayerData d) {
		d.domain = 300; // 15 s
		Fx.system(p, "[Ultimate]", "Sovereign's Domain", Fx.PURPLE);
		Skills.shout(p, "Sovereign's Domain", Fx.PURPLE);
		Fx.sound(p, SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 0.6f);
		Fx.shake(p.serverLevel(), p.position(), 24, 1.5f);
		Fx.impact(p, Fx.IMPACT_VIOLET, 0.6f);
		for (int i = 0; i < 4; i++) {
			final double r = 2 + i * 2.5;
			Fx.later(i * 3, () -> Vfx.wave(p.serverLevel(), p.position(), r, 0x6A2CFF, 12));
		}
		Combat.give(p, MobEffects.DAMAGE_BOOST, 300, 0);
		for (Mob m : activeShadows(p)) {
			Combat.give(m, MobEffects.DAMAGE_BOOST, 300, 1);
			Combat.give(m, MobEffects.MOVEMENT_SPEED, 300, 1);
			Combat.give(m, MobEffects.REGENERATION, 300, 1);
		}
		return true;
	}

	/** Army is full: release the oldest ordinary soldier to make room. Elite shadows are never released. */
	private static boolean releaseOne(ServerPlayer p, PlayerData d) {
		for (int i = 0; i < d.shadows.size(); i++) {
			if (Entry.parse(d.shadows.get(i)).tier == 0) {
				Fx.chat(p, "[System] " + displayName(d.shadows.get(i)) + " was released from your army to make room.", 0xFF8888AA);
				d.shadows.remove(i);
				return true;
			}
		}
		return false;
	}

	/** Shadows never truly die: they melt back into their master's shadow (and drop nothing). */
	public static boolean allowDeath(LivingEntity e) {
		if (!isShadow(e)) return true;
		e.setHealth(1f);
		if (e.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.SQUID_INK, e.getX(), e.getY() + 0.5, e.getZ(), 25, 0.3, 0.4, 0.3, 0.05);
		}
		ServerPlayer owner = owner(e);
		if (owner != null) Fx.bar(owner, e.getName().getString() + " returned to your shadow", 0xFF8A5CFF);
		if (e instanceof Mob m) melt(m);
		else Fx.later(1, e::discard);
		return false;
	}

	// ================================================================ spawning and control

	private static Mob summon(ServerPlayer p, String entry, Vec3 pos) {
		return summon(p, entry, pos, 0);
	}

	/** delay: ticks the soldier waits underground before rising (Arise waits for the raised hand). */
	private static Mob summon(ServerPlayer p, String entry, Vec3 pos, int delay) {
		ServerLevel level = p.serverLevel();
		Entry en = Entry.parse(entry);
		if (!entry.equals(en.encode())) { // upgrade an old-format entry in place (gives it an id)
			PlayerData pd = Progress.data(p);
			int idx = pd.shadows.indexOf(entry);
			if (idx >= 0) pd.shadows.set(idx, en.encode());
		}
		EntityType<?> type = EntityType.byString(en.type).orElse(null);
		if (type == null) return null;
		Entity e = type.create(level);
		if (!(e instanceof Mob mob)) {
			if (e != null) e.discard();
			return null;
		}
		mob.moveTo(pos.x, pos.y, pos.z, p.getYRot(), 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
		PlayerData d = Progress.data(p);
		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("shadow_hp"), d.level * 1.0, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("shadow_dmg"), d.level * 0.2, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.MOVEMENT_SPEED, Ascend.id("shadow_speed"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		Progress.set(mob, Attributes.FOLLOW_RANGE, Ascend.id("shadow_range"), 16, AttributeModifier.Operation.ADD_VALUE);
		applyGrade(mob, en, d.level);
		mob.setHealth(mob.getMaxHealth());
		mob.addTag(SID + en.id);
		mob.addTag(TAG);
		mob.addTag(OWNER_PREFIX + p.getUUID());
		mob.setPersistenceRequired();
		mob.setCanPickUpLoot(false);
		mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		nameShadow(mob, en, d.level);
		if (en.tier >= 2) ServerPlayNetworking.send(p, new com.ascend.net.Payloads.Aura(mob.getId(), 0x8A5CFF, 20 * 60 * 30));
		mob.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
		ACTIVE.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(mob);
		// rise out of the ground: start buried, climb up over one second
		double startY = pos.y - mob.getBbHeight() - 0.1;
		mob.moveTo(pos.x, startY, pos.z, p.getYRot(), 0);
		freeze(mob, true);
		level.addFreshEntity(mob);
		Fx.ring(level, Fx.dust(0x1A0B30, 1.6f), pos.add(0, 0.1, 0), 0.9, 18);
		for (int t = 1; t <= RISE_TICKS; t++) {
			final double f = t / (double) RISE_TICKS;
			final boolean last = t == RISE_TICKS;
			Fx.later(t + delay, () -> {
				if (mob.isRemoved()) return;
				double eased = 1 - (1 - f) * (1 - f);
				mob.setPos(pos.x, startY + (pos.y - startY) * eased, pos.z);
				mob.setDeltaMovement(Vec3.ZERO);
				level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + 0.1, pos.z, 2, 0.35, 0.02, 0.35, 0.01);
				if (f > 0.5) level.sendParticles(ParticleTypes.SCULK_SOUL, pos.x, pos.y + 0.2, pos.z, 1, 0.3, 0.1, 0.3, 0.02);
				if (last) {
					freeze(mob, false);
					level.sendParticles(Fx.dust(0x8A5CFF, 1.2f), mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(), 20, 0.3, mob.getBbHeight() / 3, 0.3, 0);
				}
			});
		}
		return mob;
	}

	/** Health / damage / size from the shadow's level and grade (re-applied when it levels up). */
	static void applyGrade(Mob mob, Entry en, int playerLevel) {
		int lvl = en.level(playerLevel);
		double[] g = en.gradeBonus(playerLevel);
		float frac = mob.getHealth() / Math.max(1f, mob.getMaxHealth());
		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("shadow_grade_hp"), g[0] + lvl * 0.04, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("shadow_grade_dmg"), g[1] + lvl * 0.03, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		double scale = en.tier >= 2 ? 0.5 : en.tier == 1 ? 0.3 : lvl >= 25 ? 0.15 : 0;
		if (scale > 0) Progress.set(mob, Attributes.SCALE, Ascend.id("shadow_elite_scale"), scale, AttributeModifier.Operation.ADD_VALUE);
		mob.setHealth(Math.max(1f, mob.getMaxHealth() * frac));
	}

	static void nameShadow(Mob mob, Entry en, int playerLevel) {
		ChatFormatting col = en.tier >= 2 ? ChatFormatting.GOLD : en.tier == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_PURPLE;
		mob.setCustomName(Component.literal(en.title(playerLevel)).withStyle(col));
	}

	/** A shadow killed something: it gains XP, and may level up or be promoted. */
	public static void onShadowKill(Entity shadow, LivingEntity dead, ServerPlayer owner) {
		if (owner == null || !(shadow instanceof Mob mob)) return;
		String sid = null;
		for (String t : mob.getTags()) if (t.startsWith(SID)) sid = t.substring(SID.length());
		if (sid == null) return;
		PlayerData d = Progress.data(owner);
		for (int i = 0; i < d.shadows.size(); i++) {
			Entry en = Entry.parse(d.shadows.get(i));
			if (!en.id.equals(sid)) continue;
			int before = en.level(d.level);
			String gradeBefore = en.grade(d.level);
			en.xp += (int) Math.min(200, 5 + dead.getMaxHealth() / 10);
			d.shadows.set(i, en.encode());
			int after = en.level(d.level);
			if (after > before) {
				applyGrade(mob, en, d.level);
				nameShadow(mob, en, d.level);
				ServerLevel level = (ServerLevel) mob.level();
				Vfx.pillar(level, mob.position(), 2.5, 0.6, 0x8A5CFF, 12);
				if (!gradeBefore.equals(en.grade(d.level))) {
					Fx.system(owner, "[Shadow Promotion]", displayName(en.encode()) + " has become a " + en.grade(d.level) + "!", 0xFF8A5CFF);
					Vfx.wave(level, mob.position(), 3, 0x8A5CFF, 12);
					Fx.sound(owner, SoundEvents.WITHER_AMBIENT, 0.5f, 1.4f);
				} else Fx.bar(owner, displayName(en.encode()) + " reached Lv " + after, 0xFF8A5CFF);
			}
			return;
		}
	}

	// ================================================================ 2.25 orders and the army screen

	public static final int FOLLOW = 0, GUARD = 1, HUNT = 2;
	private static final Map<UUID, Vec3> GUARD_POINT = new HashMap<>();

	/** From the Shadow Army screen: 0 = set order (index = order), 1 = rename, 2 = release, 3 = summon all, 4 = recall all. */
	public static void armyAction(ServerPlayer p, int action, int index, String text) {
		PlayerData d = Progress.data(p);
		if (d.job() != Job.SHADOW) return;
		switch (action) {
			case 0 -> {
				d.shadowOrder = Math.max(0, Math.min(2, index));
				if (d.shadowOrder == GUARD) GUARD_POINT.put(p.getUUID(), p.position());
				Fx.bar(p, "Shadows: " + new String[]{"follow me", "guard this place", "hunt freely"}[d.shadowOrder], 0xFF8A5CFF);
			}
			case 1 -> {
				if (index < 0 || index >= d.shadows.size()) return;
				String nick = text.replace("|", "").trim();
				if (nick.length() > 16) nick = nick.substring(0, 16);
				Entry en = Entry.parse(d.shadows.get(index));
				en.nick = nick;
				d.shadows.set(index, en.encode());
				for (Mob m : activeShadows(p)) if (m.getTags().contains(SID + en.id)) nameShadow(m, en, d.level);
			}
			case 2 -> {
				if (index < 0 || index >= d.shadows.size()) return;
				Entry en = Entry.parse(d.shadows.remove(index));
				for (Mob m : activeShadows(p)) if (m.getTags().contains(SID + en.id)) melt(m);
				Fx.chat(p, "[System] " + displayName(en.encode()) + " was released from your army.", 0xFF8888AA);
			}
			case 3 -> {
				if (activeShadows(p).isEmpty()) exchange(p, d);
			}
			case 4 -> recallAll(p, true);
			default -> {
			}
		}
		Progress.sync(p);
	}

	private static final int RISE_TICKS = 20, MELT_TICKS = 16;

	/** Hold a shadow still (and safe) while it rises or melts. */
	private static void freeze(Mob mob, boolean on) {
		mob.setNoAi(on);
		mob.setNoGravity(on);
		mob.noPhysics = on;
		mob.setInvulnerable(on);
		if (on) mob.setTarget(null);
	}

	/** Sink back into the ground and vanish. */
	static void melt(Mob m) {
		for (List<Mob> list : ACTIVE.values()) list.remove(m);
		if (!(m.level() instanceof ServerLevel level)) {
			m.discard();
			return;
		}
		freeze(m, true);
		Vec3 base = m.position();
		double depth = m.getBbHeight() + 0.1;
		for (int t = 1; t <= MELT_TICKS; t++) {
			final double f = t / (double) MELT_TICKS;
			final boolean last = t == MELT_TICKS;
			Fx.later(t, () -> {
				if (m.isRemoved()) return;
				m.setPos(base.x, base.y - depth * f * f, base.z);
				m.setDeltaMovement(Vec3.ZERO);
				level.sendParticles(ParticleTypes.SQUID_INK, base.x, base.y + 0.1, base.z, 3, 0.35, 0.02, 0.35, 0.01);
				if (last) m.discard();
			});
		}
	}

	/** Send all of a player's shadows back into their shadow (they stay in the army). */
	public static void recallAll(ServerPlayer p, boolean effects) {
		for (Mob m : new ArrayList<>(activeShadows(p))) {
			if (effects) {
				Fx.particles(p.serverLevel(), ParticleTypes.SQUID_INK, m.position().add(0, 0.5, 0), 20, 0.3, 0.05);
				melt(m);
			} else {
				m.discard();
			}
		}
	}

	/** Commanders: a sweeping shadow cleave every 8 seconds when an enemy is close. */
	private static void commanderSkill(Mob m, ServerPlayer owner, long tick) {
		if (!(m.getCustomName() != null && m.getCustomName().getString().startsWith("Commander"))) return;
		if ((tick + m.getId()) % 160 != 0) return;
		LivingEntity t = m.getTarget();
		if (t == null || !t.isAlive() || m.distanceTo(t) > 4.5) return;
		ServerLevel level = (ServerLevel) m.level();
		Vec3 dir = t.position().subtract(m.position());
		Vfx.slash(level, m.position().add(0, m.getBbHeight() * 0.55, 0), dir, 3.2, 0, 0x8A5CFF);
		Vfx.wave(level, m.position(), 3.5, 0x6A2CFF, 10);
		Fx.sound(level, m.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.6f);
		float dmg = (float) m.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.8f;
		for (LivingEntity e : Combat.enemiesNear(owner, m.position(), 3.8)) {
			e.hurt(m.damageSources().mobAttack(m), dmg);
			Vfx.hit(level, e.position().add(0, e.getBbHeight() * 0.6, 0), 0xB07CFF, 0.9);
		}
	}

	/** Shadows attack the nearest enemy, or follow their owner. */
	private static void tickShadow(Mob m, ServerPlayer owner, long tick) {
		if (owner.level() != m.level() || !owner.isAlive()) {
			m.discard();
			return;
		}
		int order = Progress.data(owner).shadowOrder;
		Vec3 anchor = order == GUARD ? GUARD_POINT.getOrDefault(owner.getUUID(), owner.position()) : owner.position();
		double leash = order == HUNT ? 36 : order == GUARD ? 14 : 24, look = order == HUNT ? 24 : order == GUARD ? 12 : 16;
		LivingEntity target = m.getTarget();
		boolean bad = target == null || !target.isAlive() || Combat.isFriendly(owner, target)
				|| target.position().distanceTo(anchor) > leash;
		commanderSkill(m, owner, tick);
		if (bad) {
			LivingEntity enemy = null;
			if (tick % 5 == 0 || target != null) {
				List<LivingEntity> enemies = Combat.enemiesNear(owner, order == GUARD ? anchor : m.position(), look);
				for (LivingEntity e : enemies) {
					if (e instanceof Enemy || (e instanceof Mob mob && mob.getTarget() == owner)) {
						enemy = e;
						break;
					}
				}
			}
			m.setTarget(enemy);
			if (enemy == null) {
				if (order == GUARD) {
					double dist = m.position().distanceTo(anchor);
					if (dist > 40) m.teleportTo(anchor.x, anchor.y, anchor.z);
					else if (dist > 4 && tick % 10 == 0) m.getNavigation().moveTo(anchor.x, anchor.y, anchor.z, 1.1);
				} else {
					double dist = m.distanceTo(owner);
					if (dist > (order == HUNT ? 48 : 32)) {
						m.teleportTo(owner.getX(), owner.getY(), owner.getZ());
					} else if (dist > (order == HUNT ? 10 : 5) && tick % 10 == 0) {
						m.getNavigation().moveTo(owner, 1.2);
					}
				}
			}
		}
		if (tick % 40 == 0) {
			((ServerLevel) m.level()).sendParticles(ParticleTypes.SQUID_INK, m.getX(), m.getY() + 0.3, m.getZ(), 2, 0.2, 0.1, 0.2, 0.01);
		}
	}

}

package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.HashSet;
import java.util.Set;

/**
 * 2.22: the Overworld's small sites.
 * <ul>
 *   <li><b>Abandoned Hunter camps</b>: torn tents, a cold campfire and a Gate Scar where a Gate broke on the party.
 *       The first time you walk in, the monsters that did it crawl back out (once per camp). The supply chest has
 *       Hunter loot.</li>
 *   <li><b>System shrines</b>: a stone ring around a glowing System Monolith. Touch it once per shrine for a
 *       blessing (5 minutes) and, for your first 10 shrines, +1 stat point.</li>
 * </ul>
 */
public final class OverworldSites {
	private OverworldSites() {}

	public static final ResourceKey<Structure> CAMP = ResourceKey.create(Registries.STRUCTURE, Ascend.id("hunter_camp"));
	public static final ResourceKey<Structure> SHRINE = ResourceKey.create(Registries.STRUCTURE, Ascend.id("system_shrine"));
	public static final ResourceKey<Structure> DOUBLE_DUNGEON = ResourceKey.create(Registries.STRUCTURE, Ascend.id("double_dungeon"));
	private static final Set<String> GREETED = new HashSet<>();

	public static StructureStart at(ServerLevel level, BlockPos pos, ResourceKey<Structure> key) {
		StructureStart s = level.structureManager().getStructureWithPieceAt(pos, (java.util.function.Predicate<Holder<Structure>>) h -> h.is(key));
		return s != null && s.isValid() ? s : null;
	}

	public static void tick(MinecraftServer server, long tick) {
		if (tick % 40 != 0) return;
		ServerLevel ow = server.overworld();
		for (ServerPlayer p : ow.players()) {
			if (p.isSpectator()) continue;
			StructureStart camp = at(ow, p.blockPosition(), CAMP);
			if (camp != null) {
				long id = camp.getChunkPos().toLong();
				if (GREETED.add(p.getUUID() + "@c" + id))
					Fx.system(p, "[Abandoned Hunter Camp]", "Torn tents and a cold fire. A Gate broke here... and something is still around.", 0xFFC8A060);
				AscendWorld w = AscendWorld.get(server);
				if (!p.isCreative() && w.ambushedCamps.add(id)) {
					w.setDirty();
					ambush(ow, p);
				}
			}
			StructureStart shrine = at(ow, p.blockPosition(), SHRINE);
			if (shrine != null && GREETED.add(p.getUUID() + "@s" + shrine.getChunkPos().toLong())) {
				boolean used = used(p, shrine.getChunkPos().toLong());
				Fx.system(p, "[System Shrine]", used ? "You've already received this shrine's blessing." : "A System Monolith. Touch it to receive a blessing.", 0xFF4FC3F7);
			}
		}
	}

	// ---------------------------------------------------------------- camps

	private static void ambush(ServerLevel level, ServerPlayer p) {
		int rank = Math.min(5, Formulas.rankIndex(Progress.data(p).level));
		EntityType<?>[] types = Instances.rankTypes(rank);
		int n = 3 + level.random.nextInt(2);
		Fx.system(p, "[WARNING]", "Gate monsters crawl out of the old Scar!", Fx.RED);
		Fx.sound(p, SoundEvents.WARDEN_EMERGE, 0.6f, 1.4f);
		for (int i = 0; i < n; i++) {
			double a = level.random.nextDouble() * Math.PI * 2, d = 6 + level.random.nextDouble() * 5;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (!(types[level.random.nextInt(types.length)].create(level) instanceof Mob mob)) continue;
			mob.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
			Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("camp_hp"), Formulas.GATE_HP_MULT[rank] - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			mob.setHealth(mob.getMaxHealth());
			mob.addTag(Instances.MOB_TAG);
			mob.setTarget(p);
			level.addFreshEntity(mob);
			level.sendParticles(ParticleTypes.PORTAL, x + 0.5, y + 1, z + 0.5, 30, 0.4, 0.8, 0.4, 0.4);
		}
	}

	// ---------------------------------------------------------------- shrines

	private static boolean used(ServerPlayer p, long id) {
		for (long l : Progress.data(p).assoc.getLongArray("shrines")) if (l == id) return true;
		return false;
	}

	private static final String[] BLESSING = {"Strength", "Swiftness", "Mana", "Fortune", "Iron Skin"};

	public static void useShrine(ServerPlayer p, BlockPos pos) {
		ServerLevel level = p.serverLevel();
		StructureStart s = at(level, pos, SHRINE);
		long id = s != null ? s.getChunkPos().toLong() : pos.asLong();
		PlayerData d = Progress.data(p);
		if (used(p, id)) {
			Fx.bar(p, "The Monolith is silent. You've already been blessed here.", Fx.BLUE);
			return;
		}
		long[] old = d.assoc.getLongArray("shrines");
		long[] now = java.util.Arrays.copyOf(old, old.length + 1);
		now[old.length] = id;
		d.assoc.putLongArray("shrines", now);
		int which = p.getRandom().nextInt(BLESSING.length);
		int t = 20 * 300;
		switch (which) {
			case 0 -> {
				p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t, 1));
				p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, t, 1));
			}
			case 1 -> {
				p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 1));
				p.addEffect(new MobEffectInstance(MobEffects.JUMP, t, 1));
			}
			case 2 -> {
				d.mana = d.maxMana();
				p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, t / 2, 0));
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, t, 0));
			}
			case 3 -> {
				d.xpBoost = Math.max(d.xpBoost, t);
				p.addEffect(new MobEffectInstance(MobEffects.LUCK, t, 1));
			}
			default -> {
				p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 1));
				p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, t, 2));
			}
		}
		int count = now.length;
		boolean point = count <= 10;
		if (point) d.points += 1;
		Fx.system(p, "[System Shrine] Blessing of " + BLESSING[which], (which == 3 ? "XP +50%" : "Empowered") + " for 5 minutes."
				+ (point ? " +1 stat point (" + count + "/10 shrines)." : ""), 0xFF4FC3F7);
		Fx.sound(p, SoundEvents.BEACON_POWER_SELECT, 1f, 1.3f);
		Fx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.6f);
		level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 60, 0.3, 2, 0.3, 0.05);
		level.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1, 0.6, 0.5);
		Progress.checkTitles(p);
		Progress.sync(p);
	}
}

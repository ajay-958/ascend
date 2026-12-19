package com.ascend;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 2.22 Red Moon nights. About one night in ten (never two within four days, never before day 3, and only once
 * someone is Lv 10+) the moon rises red:
 * <ul>
 *   <li>the sky, fog and moon turn blood red (client: RedMoonSky + mixins);</li>
 *   <li>a <b>Gate Surge</b>: two Gates tear open near every hunter at dusk;</li>
 *   <li>Gate monsters of your rank keep crawling out of the dark around you, and every monster that spawns
 *       tonight is stronger (Crimson);</li>
 *   <li>kills give +50% XP and Gold; whoever slays 10+ monsters and is still in the Overworld at dawn gets a
 *       Red Moon reward (and the "Red Moon Survivor" title).</li>
 * </ul>
 * Ops can start one with /ascend redmoon.
 */
public final class RedMoon {
	private RedMoon() {}

	public static final String TAG = "ascend_redmoon";
	private static final Map<UUID, Integer> KILLS = new HashMap<>();

	public static boolean active(MinecraftServer server) {
		AscendWorld w = AscendWorld.get(server);
		long time = server.overworld().getDayTime();
		long tod = time % 24000L;
		return w.redMoonDay == time / 24000L && tod >= 12500 && tod < 23500;
	}

	public static boolean active(ServerLevel level) {
		return level == level.getServer().overworld() && active(level.getServer());
	}

	/** Start tonight's Red Moon (and skip time to dusk if it's daytime). */
	public static void start(MinecraftServer server) {
		ServerLevel ow = server.overworld();
		AscendWorld w = AscendWorld.get(server);
		long time = ow.getDayTime();
		if (time % 24000L < 12500 || time % 24000L >= 23500) {
			long next = (time / 24000L) * 24000L + 12500;
			if (time % 24000L >= 23500) next += 24000L;
			ow.setDayTime(next);
		}
		w.redMoonDay = ow.getDayTime() / 24000L;
		w.setDirty();
		begin(server);
	}

	private static boolean begun;

	private static void begin(MinecraftServer server) {
		begun = true;
		KILLS.clear();
		ServerLevel ow = server.overworld();
		for (ServerPlayer p : ow.players()) {
			Fx.system(p, "[WARNING] THE RED MOON RISES", "Gates are surging. Monsters crawl out of the dark until dawn. Survive.", Fx.RED);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.6f, 0.5f);
			Fx.sound(p, SoundEvents.BELL_BLOCK, 1f, 0.5f);
			p.sendSystemMessage(Component.literal("The moon turns red. (XP and Gold +50% until dawn)").withStyle(ChatFormatting.DARK_RED));
			// Gate Surge
			if (!p.isSpectator()) {
				AscendWorld w = AscendWorld.get(server);
				for (int i = 0; i < 2 && w.gates.size() < w.maxGates + 4; i++) Gates.spawnNear(ow, p, -1, ow.random.nextInt(100) < 20);
			}
		}
	}

	public static void tick(MinecraftServer server, long tick) {
		ServerLevel ow = server.overworld();
		AscendWorld w = AscendWorld.get(server);
		long time = ow.getDayTime(), tod = time % 24000L, day = time / 24000L;

		// roll at dusk
		if (tick % 20 == 0 && tod >= 12000 && tod < 12020 && w.redMoonDay != day && w.redMoonRolled != day) {
			w.redMoonRolled = day;
			w.setDirty();
			boolean eligible = day >= 3 && day - w.redMoonDay >= 4;
			boolean strong = false;
			for (ServerPlayer p : ow.players()) if (Progress.data(p).level >= 10) strong = true;
			if (eligible && strong && ow.random.nextInt(10) == 0) {
				w.redMoonDay = day;
				w.setDirty();
				for (ServerPlayer p : ow.players())
					Fx.system(p, "[System]", "The sky is darkening strangely tonight...", Fx.RED);
			}
		}

		boolean on = active(server);
		if (on && !begun) begin(server);
		if (!on && begun) end(server);
		if (!on) return;

		// monsters crawl out of the dark around each hunter
		if (tick % 200 == 0) {
			for (ServerPlayer p : ow.players()) {
				if (p.isSpectator() || p.isCreative()) continue;
				int near = ow.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTags().contains(TAG)).size();
				if (near >= 10) continue;
				int rank = Math.min(5, Formulas.rankIndex(Progress.data(p).level));
				EntityType<?>[] types = Instances.rankTypes(rank);
				for (int n = 0; n < 2; n++) spawnNear(ow, p, types[ow.random.nextInt(types.length)], rank);
			}
		}
		if (tick % 40 == 0) { // red embers drifting down around players
			for (ServerPlayer p : ow.players())
				ow.sendParticles(p, ParticleTypes.CRIMSON_SPORE, true, p.getX(), p.getY() + 6, p.getZ(), 30, 12, 4, 12, 0.01);
		}
	}

	private static void spawnNear(ServerLevel level, ServerPlayer p, EntityType<?> type, int rank) {
		for (int tries = 0; tries < 8; tries++) {
			double a = level.random.nextDouble() * Math.PI * 2, d = 16 + level.random.nextDouble() * 14;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (Math.abs(y - p.getY()) > 12) continue;
			BlockPos pos = new BlockPos(x, y, z);
			if (!level.getFluidState(pos.below()).isEmpty()) continue;
			if (!(type.create(level) instanceof Mob mob)) return;
			mob.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
			Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("redmoon_hp"), Formulas.GATE_HP_MULT[rank] - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			mob.setHealth(mob.getMaxHealth());
			mob.addTag(TAG);
			mob.addTag(Instances.MOB_TAG); // treated like a Gate monster (no elite roll, Gate loot)
			mob.setCustomName(Component.literal("Crimson " + mob.getType().getDescription().getString()).withStyle(ChatFormatting.DARK_RED));
			level.addFreshEntity(mob);
			level.sendParticles(ParticleTypes.CRIMSON_SPORE, x + 0.5, y + 1, z + 0.5, 25, 0.4, 0.8, 0.4, 0.05);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, x + 0.5, y + 0.2, z + 0.5, 8, 0.3, 0.1, 0.3, 0.02);
			mob.setTarget(p);
			return;
		}
	}

	/** Every hostile mob that spawns naturally during the Red Moon is stronger. */
	public static void onLoad(Entity e, ServerLevel level) {
		if (!(e instanceof Mob mob) || !(e instanceof Enemy) || mob.getTags().contains(TAG) || mob.getTags().contains("ascend_redmoon_seen")) return;
		if (!active(level) || mob.getTags().contains(Instances.MOB_TAG) || mob.getTags().contains(DoubleDungeon.TAG) || mob.getTags().contains(WorldBoss.TAG)) return;
		mob.addTag("ascend_redmoon_seen");
		mob.addTag(TAG);
		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("redmoon_hp"), 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("redmoon_dmg"), 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		mob.setHealth(mob.getMaxHealth());
	}

	/** Called from Combat for kills: counts toward the dawn reward; the XP/Gold bonus is applied there. */
	public static float onKill(ServerPlayer p, Entity dead) {
		if (!active(p.serverLevel())) return 1f;
		KILLS.merge(p.getUUID(), 1, Integer::sum);
		return 1.5f;
	}

	private static void end(MinecraftServer server) {
		begun = false;
		ServerLevel ow = server.overworld();
		// the crimson monsters crumble at sunrise
		for (Entity e : ow.getAllEntities()) {
			if (e instanceof Mob m && m.getTags().contains(TAG) && m.getTags().contains(Instances.MOB_TAG)) {
				ow.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 10, 0.3, 0.6, 0.3, 0.02);
				m.discard();
			}
		}
		for (ServerPlayer p : ow.players()) {
			int kills = KILLS.getOrDefault(p.getUUID(), 0);
			if (kills >= 10) {
				PlayerData d = Progress.data(p);
				d.redMoons++;
				int rank = Math.min(5, Formulas.rankIndex(d.level));
				int gold = Formulas.GATE_GOLD[rank], xp = Formulas.GATE_XP[rank];
				Progress.giveGold(p, gold);
				Progress.giveXp(p, xp);
				p.getInventory().add(new net.minecraft.world.item.ItemStack(Content.MONSTER_CORE, 2 + rank));
				Fx.system(p, "[Red Moon Survived]", kills + " monsters slain. Reward: " + xp + " XP, " + gold + " Gold, Monster Cores.", Fx.GOLD);
				Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
				Progress.checkTitles(p);
			} else {
				Fx.system(p, "[System]", "The Red Moon has set.", Fx.BLUE);
			}
		}
		KILLS.clear();
	}
}

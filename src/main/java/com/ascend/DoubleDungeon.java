package com.ascend;

import com.ascend.entity.TempleStatue;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 2.22 The Double Dungeon: a rare temple under the Overworld. Walk down the long stair, through the first room,
 * into the great hall with the seated God and its statues, and the doors seal behind you. Then the Commandments:
 * <ol>
 *   <li><b>Worship the God.</b> Kneel (sneak) on the golden prayer tiles before the God. Until everyone in the hall
 *       kneels for 3 seconds, the God's eyes burn whoever is standing.</li>
 *   <li><b>Praise the God.</b> The six musician statues play a melody, lighting up one by one. Strike them in the
 *       same order. Three melodies (3, 4, 5 notes). A wrong note draws the God's gaze.</li>
 *   <li><b>Prove your faith.</b> The warrior statues come alive. Survive 75 seconds (or destroy them), while the God
 *       strikes the ground where you stand: keep moving.</li>
 * </ol>
 * Win: the seals break, a reward chest appears, and each survivor gets 5 stat points, big XP/Gold, a gear drop
 * and the "Survivor of the Double Dungeon" title. One clear per temple. If everyone dies or leaves, the temple
 * resets. Positions are found from the blocks themselves (eyes, prayer tiles, tablet), so any rotation works.
 */
public final class DoubleDungeon {
	private DoubleDungeon() {}

	public static final String TAG = "ascend_temple";
	private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 2.0f);
	private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1f, 0.85f, 0.3f), 1.6f);

	enum Phase {IDLE, WORSHIP, PRAISE, PROVE, DONE}

	static final class Temple {
		final long id;
		BlockPos tablet;
		Direction fwd;
		final List<BlockPos> eyes = new ArrayList<>(), prayer = new ArrayList<>(), door = new ArrayList<>();
		final List<UUID> musicians = new ArrayList<>(), warriors = new ArrayList<>();
		final Map<UUID, Vec3> home = new HashMap<>();
		final Set<UUID> players = new HashSet<>();
		Phase phase = Phase.IDLE;
		int timer, kneel, gaze, round, step, showing = -1;
		final List<Integer> melody = new ArrayList<>();
		Vec3 strike;

		Temple(long id) {
			this.id = id;
		}
	}

	private static final Map<Long, Temple> TEMPLES = new HashMap<>();
	private static final Set<String> GREETED = new HashSet<>();

	// ================================================================ finding the temple's parts

	private static Temple scan(ServerLevel level, StructureStart start) {
		long id = start.getChunkPos().toLong();
		Temple t = TEMPLES.get(id);
		if (t != null) return t;
		t = new Temple(id);
		BoundingBox box = start.getBoundingBox();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			var b = level.getBlockState(pos).getBlock();
			if (b == OverworldBlocks.TEMPLE_EYE) t.eyes.add(pos.immutable());
			else if (b == OverworldBlocks.PRAYER_TILE) t.prayer.add(pos.immutable());
			else if (b == OverworldBlocks.COMMANDMENT_TABLET) t.tablet = pos.immutable();
		}
		if (t.tablet == null || t.eyes.isEmpty()) return null; // not generated fully (shouldn't happen)
		Vec3 eye = Vec3.ZERO;
		for (BlockPos e : t.eyes) eye = eye.add(Vec3.atCenterOf(e));
		eye = eye.scale(1.0 / t.eyes.size());
		t.fwd = Direction.getNearest(eye.x - t.tablet.getX() - 0.5, 0, eye.z - t.tablet.getZ() - 0.5);
		Direction lat = t.fwd.getClockWise();
		BlockPos doorBase = t.tablet.relative(t.fwd, -8);
		for (int l = -1; l <= 1; l++) for (int y = 0; y <= 3; y++) t.door.add(doorBase.relative(lat, l).above(y));
		TEMPLES.put(id, t);
		return t;
	}

	/** Is this position inside the great hall? (forward -7..27 from the tablet, 16 to each side) */
	private static boolean inHall(Temple t, Vec3 p) {
		double dx = p.x - (t.tablet.getX() + 0.5), dz = p.z - (t.tablet.getZ() + 0.5), dy = p.y - t.tablet.getY();
		double f = dx * t.fwd.getStepX() + dz * t.fwd.getStepZ();
		Direction lat = t.fwd.getClockWise();
		double l = dx * lat.getStepX() + dz * lat.getStepZ();
		return f >= -7.5 && f <= 27 && Math.abs(l) <= 16.5 && dy >= -2 && dy <= 24;
	}

	private static List<TempleStatue> statues(ServerLevel level, Temple t) {
		AABB area = new AABB(t.tablet).inflate(40, 26, 40);
		return level.getEntitiesOfClass(TempleStatue.class, area, s -> inHall(t, s.position()));
	}

	// ================================================================ ticking

	public static void tick(MinecraftServer server, long tick) {
		ServerLevel ow = server.overworld();
		if (tick % 20 == 0) {
			for (ServerPlayer p : ow.players()) {
				if (p.isSpectator()) continue;
				StructureStart s = OverworldSites.at(ow, p.blockPosition(), OverworldSites.DOUBLE_DUNGEON);
				if (s == null) continue;
				Temple t = scan(ow, s);
				if (t == null) continue;
				if (GREETED.add(p.getUUID() + "@" + t.id))
					Fx.system(p, "[System] A dungeon beneath a dungeon...", AscendWorld.get(server).clearedTemples.contains(t.id)
							? "This temple's trial is over. Only silence remains." : "Ancient stairs lead down to a sealed temple. (Recommended Lv 30+)", 0xFFFFD27A);
				if (t.phase == Phase.IDLE) {
					// leftovers from a crash mid-trial: reopen the doors
					for (BlockPos d : t.door) if (ow.getBlockState(d).is(OverworldBlocks.TEMPLE_SEAL)) ow.setBlockAndUpdate(d, Blocks.AIR.defaultBlockState());
					if (AscendWorld.get(server).clearedTemples.contains(t.id)) {
						t.phase = Phase.DONE;
					} else if (!p.isCreative() && inHall(t, p.position())) {
						begin(ow, t);
					}
				}
			}
		}
		for (Temple t : new ArrayList<>(TEMPLES.values())) if (t.phase != Phase.IDLE && t.phase != Phase.DONE) run(ow, t);
	}

	private static List<ServerPlayer> inside(ServerLevel level, Temple t) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer p : level.players())
			if (p.isAlive() && !p.isSpectator() && inHall(t, p.position())) out.add(p);
		return out;
	}

	private static void say(ServerLevel level, Temple t, String title, String body, int color) {
		for (ServerPlayer p : inside(level, t)) Fx.system(p, title, body, color);
	}

	private static void begin(ServerLevel level, Temple t) {
		t.phase = Phase.WORSHIP;
		t.timer = 0;
		t.kneel = 0;
		t.gaze = 120;
		t.players.clear();
		for (ServerPlayer p : inside(level, t)) t.players.add(p.getUUID());
		for (BlockPos d : t.door) level.setBlockAndUpdate(d, OverworldBlocks.TEMPLE_SEAL.defaultBlockState());
		for (BlockPos e : t.eyes) level.setBlockAndUpdate(e, OverworldBlocks.TEMPLE_EYE.defaultBlockState().setValue(OverworldBlocks.LIT, true));
		t.musicians.clear();
		t.warriors.clear();
		t.home.clear();
		for (TempleStatue s : statues(level, t)) {
			(s.musician() ? t.musicians : t.warriors).add(s.getUUID());
			t.home.put(s.getUUID(), s.position());
			s.setNoAi(true);
			s.setInvulnerable(true);
			s.setHealth(s.getMaxHealth());
		}
		level.playSound(null, t.tablet, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 2f, 0.5f);
		for (ServerPlayer p : inside(level, t)) {
			Fx.letterbox(p, 100);
			Fx.shake(level, p.position(), 4, 0.6f);
			p.sendSystemMessage(Component.literal("The doors slam shut. The God's eyes open.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
		}
		readAll(level, t);
		say(level, t, "[The First Commandment]", "Worship the God. (Kneel on the golden tiles before it.)", 0xFFFFD27A);
	}

	private static void readAll(ServerLevel level, Temple t) {
		for (ServerPlayer p : inside(level, t)) readTablet(p);
	}

	public static void readTablet(ServerPlayer p) {
		p.sendSystemMessage(Component.literal("Commandments of the Cartenon Temple").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		p.sendSystemMessage(Component.literal("  First, worship the God.").withStyle(ChatFormatting.YELLOW));
		p.sendSystemMessage(Component.literal("  Second, praise the God.").withStyle(ChatFormatting.YELLOW));
		p.sendSystemMessage(Component.literal("  Third, prove your faith.").withStyle(ChatFormatting.YELLOW));
		p.sendSystemMessage(Component.literal("  Those who do not follow the Commandments shall not survive.").withStyle(ChatFormatting.RED));
	}

	private static void run(ServerLevel level, Temple t) {
		List<ServerPlayer> in = inside(level, t);
		for (ServerPlayer p : in) t.players.add(p.getUUID());
		if (in.isEmpty()) {
			reset(level, t);
			return;
		}
		t.timer++;
		if (t.timer % 10 == 0) for (BlockPos e : t.eyes)
			level.sendParticles(RED, e.getX() + 0.5, e.getY() + 0.5, e.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0);
		switch (t.phase) {
			case WORSHIP -> worship(level, t, in);
			case PRAISE -> praise(level, t, in);
			case PROVE -> prove(level, t, in);
			default -> {
			}
		}
	}

	// ---------------------------------------------------------------- 1. worship

	private static boolean kneeling(ServerLevel level, Temple t, ServerPlayer p) {
		return p.isCrouching() && level.getBlockState(p.blockPosition().below()).is(OverworldBlocks.PRAYER_TILE);
	}

	private static void worship(ServerLevel level, Temple t, List<ServerPlayer> in) {
		boolean all = true;
		for (ServerPlayer p : in) if (!kneeling(level, t, p)) all = false;
		t.kneel = all ? t.kneel + 1 : 0;
		if (all && t.kneel % 20 == 0) {
			for (ServerPlayer p : in) Fx.bar(p, "Worshipping... " + (t.kneel / 20) + "/3", 0xFFFFD27A);
			for (BlockPos b : t.prayer) level.sendParticles(GOLD, b.getX() + 0.5, b.getY() + 1.1, b.getZ() + 0.5, 1, 0.2, 0, 0.2, 0);
		}
		if (t.kneel >= 60) {
			level.playSound(null, t.tablet, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2f, 0.8f);
			say(level, t, "[The Second Commandment]", "Praise the God. (Strike the musicians in the order they play.)", 0xFFFFD27A);
			t.phase = Phase.PRAISE;
			t.round = 0;
			newMelody(level, t);
			return;
		}
		gaze(level, t, in, true);
	}

	/** The God's gaze: a 2-second warning, then a beam at everyone standing (worship) or at one player. */
	private static void gaze(ServerLevel level, Temple t, List<ServerPlayer> in, boolean spareKneeling) {
		if (--t.gaze == 40) {
			level.playSound(null, t.eyes.get(0), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 3f, 0.6f);
			for (ServerPlayer p : in) Fx.bar(p, spareKneeling ? "The God's eyes turn toward you... KNEEL!" : "The God is watching...", Fx.RED);
		}
		if (t.gaze <= 40 && t.gaze > 0 && t.gaze % 4 == 0) for (BlockPos e : t.eyes)
			level.sendParticles(ParticleTypes.FLAME, e.getX() + 0.5, e.getY() + 0.5, e.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
		if (t.gaze > 0) return;
		t.gaze = 160;
		for (ServerPlayer p : in) {
			if (spareKneeling && kneeling(level, t, p)) continue;
			beam(level, t, p, 0.35f);
		}
	}

	private static void beam(ServerLevel level, Temple t, ServerPlayer p, float frac) {
		Vec3 from = Vec3.atCenterOf(t.eyes.get(level.random.nextInt(t.eyes.size()))), to = p.position().add(0, 1, 0);
		Vfx.beam(level, from, to, 0.6, 0xFF2020, 10); // the God's gaze
		Vfx.flare(level, from, 1.5, 0xFF4040, 8);
		Vfx.hit(level, to, 0xFF5050, 1.4);
		level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.5f, 1.2f);
		p.hurt(level.damageSources().magic(), Math.max(4f, p.getMaxHealth() * frac));
		Fx.impact(p, Fx.IMPACT_RED, 0.8f);
	}

	// ---------------------------------------------------------------- 2. praise

	private static TempleStatue statue(ServerLevel level, UUID id) {
		return level.getEntity(id) instanceof TempleStatue s ? s : null;
	}

	private static void newMelody(ServerLevel level, Temple t) {
		t.melody.clear();
		int n = Math.max(1, t.musicians.size());
		for (int i = 0; i < 3 + t.round; i++) t.melody.add(level.random.nextInt(n));
		t.step = 0;
		t.showing = 0;
		t.timer = 0;
	}

	private static float pitch(int index) {
		return new float[]{0.6f, 0.7f, 0.8f, 0.95f, 1.1f, 1.25f}[index % 6];
	}

	private static void praise(ServerLevel level, Temple t, List<ServerPlayer> in) {
		if (t.musicians.isEmpty()) { // nothing to praise with: skip
			startProve(level, t);
			return;
		}
		if (t.showing >= 0) { // the musicians play the melody, one note every second
			if (t.timer % 20 == 0) {
				for (UUID id : t.musicians) {
					TempleStatue s = statue(level, id);
					if (s != null) s.setGlowingTag(false);
				}
				if (t.showing < t.melody.size()) {
					int idx = t.melody.get(t.showing);
					TempleStatue s = statue(level, t.musicians.get(idx));
					if (s != null) {
						s.setGlowingTag(true);
						level.sendParticles(ParticleTypes.NOTE, s.getX(), s.getY() + 3.4, s.getZ(), 4, 0.4, 0.2, 0.4, 1);
						level.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.BLOCKS, 2f, pitch(idx));
					}
					t.showing++;
				} else {
					t.showing = -1;
					for (ServerPlayer p : in) Fx.bar(p, "Now strike the musicians in the same order (" + t.melody.size() + " notes)", 0xFFFFD27A);
				}
			}
			return;
		}
		if (t.timer % 20 == 0) {
			for (UUID id : t.musicians) {
				TempleStatue s = statue(level, id);
				if (s != null) s.setGlowingTag(false);
			}
		}
	}

	public static void onStatueHit(TempleStatue s, ServerPlayer p) {
		ServerLevel level = p.serverLevel();
		for (Temple t : TEMPLES.values()) {
			if (t.phase != Phase.PRAISE || t.showing >= 0 || !t.musicians.contains(s.getUUID())) continue;
			int idx = t.musicians.indexOf(s.getUUID());
			s.setGlowingTag(true);
			level.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.BLOCKS, 2f, pitch(idx));
			level.sendParticles(ParticleTypes.NOTE, s.getX(), s.getY() + 3.4, s.getZ(), 3, 0.4, 0.2, 0.4, 1);
			t.timer = 1;
			if (t.melody.get(t.step) == idx) {
				t.step++;
				if (t.step >= t.melody.size()) {
					t.round++;
					level.playSound(null, t.tablet, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.5f, 0.7f);
					if (t.round >= 3) {
						say(level, t, "[The God is pleased]", "The melody is complete.", 0xFFFFD27A);
						startProve(level, t);
					} else {
						say(level, t, "[Praise]", "The musicians play again... (" + (3 + t.round) + " notes)", 0xFFFFD27A);
						newMelody(level, t);
					}
				}
			} else {
				Fx.bar(p, "A wrong note!", Fx.RED);
				beam(level, t, p, 0.25f);
				newMelody(level, t);
			}
			return;
		}
	}

	// ---------------------------------------------------------------- 3. prove your faith

	private static void startProve(ServerLevel level, Temple t) {
		t.phase = Phase.PROVE;
		t.timer = 0;
		t.gaze = 100;
		t.strike = null;
		int lvl = 1;
		for (ServerPlayer p : inside(level, t)) lvl = Math.max(lvl, Progress.data(p).level);
		for (UUID id : t.musicians) {
			TempleStatue s = statue(level, id);
			if (s != null) s.setGlowingTag(false);
		}
		for (UUID id : t.warriors) {
			TempleStatue s = statue(level, id);
			if (s == null) continue;
			Progress.set(s, Attributes.MAX_HEALTH, Ascend.id("temple_hp"), lvl * 0.04, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			Progress.set(s, Attributes.ATTACK_DAMAGE, Ascend.id("temple_dmg"), lvl * 0.03, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			s.setHealth(s.getMaxHealth());
			s.setInvulnerable(false);
			s.setNoAi(false);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 1.5, s.getZ(), 15, 0.4, 1, 0.4, 0.02);
		}
		level.playSound(null, t.tablet, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2f, 0.6f);
		for (ServerPlayer p : inside(level, t)) {
			Fx.letterbox(p, 50);
			Fx.shake(level, p.position(), 4, 1f);
		}
		say(level, t, "[The Third Commandment]", "Prove your faith. Survive 75 seconds. (The statues have awakened!)", Fx.RED);
	}

	private static void prove(ServerLevel level, Temple t, List<ServerPlayer> in) {
		int left = 75 * 20 - t.timer;
		if (t.timer % 20 == 0) for (ServerPlayer p : in) Fx.bar(p, "Prove your faith: " + Math.max(0, left / 20) + "s", Fx.RED);
		boolean anyAlive = false;
		for (UUID id : t.warriors) {
			TempleStatue s = statue(level, id);
			if (s != null && s.isAlive()) anyAlive = true;
		}
		if (left <= 0 || (!anyAlive && t.timer > 40)) {
			win(level, t, in);
			return;
		}
		// the God strikes where someone stands: 1.5 s warning circle, then a pillar of red light
		if (--t.gaze == 30) {
			ServerPlayer target = in.get(level.random.nextInt(in.size()));
			t.strike = target.position();
			level.playSound(null, t.strike.x, t.strike.y, t.strike.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 2f, 0.8f);
		}
		if (t.strike != null && t.gaze == 30) Vfx.warn(level, t.strike, 2.6, 0xFF2020, 32);
		if (t.gaze <= 0) {
			t.gaze = 110 + level.random.nextInt(40);
			if (t.strike != null) {
				Vfx.pillar(level, t.strike, 14, 2.2, 0xFF2020, 14); // a pillar of red light
				level.sendParticles(ParticleTypes.EXPLOSION, t.strike.x, t.strike.y + 0.5, t.strike.z, 2, 0.5, 0.2, 0.5, 0);
				level.playSound(null, t.strike.x, t.strike.y, t.strike.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.7f);
				for (ServerPlayer p : in)
					if (p.position().distanceTo(t.strike) < 2.8) {
						p.hurt(level.damageSources().magic(), Math.max(4f, p.getMaxHealth() * 0.4f));
						Fx.impact(p, Fx.IMPACT_RED, 1f);
					}
				t.strike = null;
			}
		}
	}

	// ---------------------------------------------------------------- endings

	private static void win(ServerLevel level, Temple t, List<ServerPlayer> in) {
		t.phase = Phase.DONE;
		AscendWorld w = AscendWorld.get(level.getServer());
		for (BlockPos d : t.door) level.setBlockAndUpdate(d, Blocks.AIR.defaultBlockState());
		for (BlockPos e : t.eyes) level.setBlockAndUpdate(e, OverworldBlocks.TEMPLE_EYE.defaultBlockState());
		w.clearedTemples.add(t.id);
		w.setDirty();
		for (TempleStatue s : statues(level, t)) {
			level.sendParticles(ParticleTypes.POOF, s.getX(), s.getY() + 1.5, s.getZ(), 20, 0.4, 1, 0.4, 0.05);
			level.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.5f, 0.6f);
			s.discard();
		}
		BlockPos chest = t.tablet.relative(t.fwd, 2);
		level.setBlockAndUpdate(chest, Chests.of(Chests.Style.CELESTIAL).defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, t.fwd.getOpposite()));
		if (level.getBlockEntity(chest) instanceof ChestBlockEntity c)
			c.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, Ascend.id("chests/double_dungeon")), level.random.nextLong());
		level.sendParticles(ParticleTypes.END_ROD, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, 40, 0.3, 1.5, 0.3, 0.05);
		for (UUID id : t.players) {
			ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
			if (p == null || !p.isAlive()) continue;
			PlayerData d = Progress.data(p);
			d.templesCleared++;
			d.points += 5;
			int rank = Math.min(5, Formulas.rankIndex(d.level));
			int xp = Formulas.GATE_XP[Math.min(5, rank + 1)] * 2, gold = Formulas.GATE_GOLD[Math.min(5, rank + 1)] * 2;
			Progress.giveXp(p, xp);
			Progress.giveGold(p, gold);
			p.getInventory().add(new ItemStack(Content.AWAKENING_ESSENCE, 2));
			Gear.rollGearDrop(p, p, d.level >= 60 ? Gear.LAIRFORGED : d.level >= 40 ? Gear.ABYSSAL : d.level >= 25 ? Gear.RIFTBORN : Gear.HUNTER, 1f);
			p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
			Fx.letterbox(p, 80);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f);
			Fx.system(p, "[System] You have survived the Double Dungeon.", "+5 stat points, " + xp + " XP, " + gold + " Gold. The temple's treasure is yours.", Fx.GOLD);
			Progress.checkTitles(p);
			Progress.sync(p);
		}
		t.players.clear();
	}

	private static void reset(ServerLevel level, Temple t) {
		t.phase = Phase.IDLE;
		for (BlockPos d : t.door) level.setBlockAndUpdate(d, Blocks.AIR.defaultBlockState());
		for (BlockPos e : t.eyes) level.setBlockAndUpdate(e, OverworldBlocks.TEMPLE_EYE.defaultBlockState());
		for (TempleStatue s : statues(level, t)) {
			Vec3 h = t.home.get(s.getUUID());
			s.setNoAi(true);
			s.setInvulnerable(true);
			s.setTarget(null);
			s.setGlowingTag(false);
			s.setHealth(s.getMaxHealth());
			if (h != null) s.teleportTo(h.x, h.y, h.z);
		}
		for (UUID id : t.players) {
			ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
			if (p != null) Fx.system(p, "[System]", "The temple falls silent. Its Commandments wait for the next challenger.", Fx.BLUE);
		}
		t.players.clear();
	}

	/** Kills during the trial don't leave statues behind as Shadows' corpses etc. (statues just crumble). */
	public static boolean isTempleStatue(Entity e) {
		return e instanceof TempleStatue;
	}
}

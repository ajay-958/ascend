package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Ren Kurogane, your rival hunter. He shows up at Lv 12, 25, 40 and 60 to challenge you,
 * gets stronger each time, and talks a lot of trash. Beat him all four times for the Peak Hunter title.
 */
public final class Rival {
	private Rival() {}

	public static final String NAME = "Ren Kurogane";
	public static final String TAG = "ascend_rival";
	public static final int[] STAGE_LEVEL = {12, 25, 40, 60};
	private static final String[] STAGE_RANK = {"C-Rank", "B-Rank", "A-Rank", "S-Rank"};
	private static final double[] HP = {60, 140, 260, 450};
	private static final double[] DMG = {2, 5, 9, 14};

	private static final String[] INTRO = {
			"So you're the new Awakened everyone's talking about? Show me what you've got!",
			"You've grown. But don't think you can beat me that easily!",
			"I've cleared three A-Rank Gates since we last met. Let's see if you kept up.",
			"This is the last time. Only one of us gets to stand at the top!"
	};
	private static final String[] ENRAGE = {
			"Tch... looks like I need to get serious!",
			"Don't get cocky!",
			"Now you've made me angry!",
			"I won't lose to you! Not again!"
	};
	private static final String[] DEFEAT = {
			"Heh... not bad. Next time I won't lose.",
			"Again?! ...Fine. I'll train harder. Remember my name!",
			"You're a monster... I'll catch up, just watch.",
			"...You really are the strongest. I acknowledge you, Hunter."
	};
	private static final String[] NEWS = {
			"cleared a C-Rank Gate solo",
			"was spotted training at dawn again",
			"cleared a B-Rank Gate in under ten minutes",
			"defeated an Orc Warlord with a single slash",
			"challenged the Hunter Association's top guild"
	};

	// after the 4th fight Ren keeps coming back every 10 levels (Lv 70, 80, ...), a star stronger each time
	private static final String[] INTRO_MORE = {
			"Did you think I'd quit? I've been living in the Abyss since our last fight!",
			"Every time you climb, I climb too. Again!",
			"The Association ranks me right behind you. Not for long!",
			"I found a Monarch's throne and trained beside it. Let's go!"
	};
	private static final String[] ENRAGE_MORE = {"This is my real power!", "I've broken my limits... just like you!", "Not yet! I'm not done!"};
	private static final String[] DEFEAT_MORE = {"...Still not enough. I'll be back, stronger.", "Ha... see you at the next peak, Hunter.", "One day I'll stand beside you. Wait for me."};

	static int stageLevel(int s) {
		return s < STAGE_LEVEL.length ? STAGE_LEVEL[s] : STAGE_LEVEL[STAGE_LEVEL.length - 1] + 10 * (s - STAGE_LEVEL.length + 1);
	}

	private static double hp(int s) {
		return s < HP.length ? HP[s] : HP[3] * Formulas.tierHp(s - 2) * 1.15;
	}

	private static double dmg(int s) {
		return s < DMG.length ? DMG[s] : DMG[3] * Formulas.tierDmg(s - 2) + 2;
	}

	private static String rankName(int s) {
		return s < STAGE_RANK.length ? STAGE_RANK[s] : "S-Rank" + Formulas.stars(s - 2);
	}

	private static String line(String[] first, String[] more, int s) {
		return s < first.length ? first[s] : more[(s - first.length) % more.length];
	}

	private static class Encounter {
		UUID rival;
		ServerBossEvent bar;
		long started;
		int stage, clock;
		boolean enraged;
	}

	private static final Map<UUID, Encounter> ACTIVE = new HashMap<>();

	private static void say(ServerPlayer p, String line) {
		p.sendSystemMessage(Component.literal("<" + NAME + "> ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
				.append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
	}

	// ================================================================ ticking

	public static void tick(MinecraftServer server, long tick) {
		AscendWorld w = AscendWorld.get(server);

		// encounters in progress
		Iterator<Map.Entry<UUID, Encounter>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Encounter> entry = it.next();
			Encounter enc = entry.getValue();
			ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
			Entity e = p == null ? null : p.serverLevel().getEntity(enc.rival);
			if (p == null || !(e instanceof Vindicator ren) || !ren.isAlive()) {
				if (e != null) e.discard();
				if (enc.bar != null) enc.bar.removeAllPlayers();
				it.remove();
				continue;
			}
			if (tick % 5 != 0) continue;
			enc.bar.setProgress(Math.max(0, ren.getHealth() / ren.getMaxHealth()));
			ren.setTarget(p);

			boolean tooLong = tick - enc.started > 20 * 180;
			if (ren.distanceTo(p) > 64 || tooLong || !p.isAlive()) {
				say(p, "Running away? Hmph. Another time, then.");
				leave(p, enc, ren, 12000);
				it.remove();
				continue;
			}
			if (tick % 20 == 0) {
				enc.clock++;
				if (!enc.enraged && ren.getHealth() < ren.getMaxHealth() * 0.5f) {
					enc.enraged = true;
					Anims.play(ren, Anim.ROAR);
					say(p, line(ENRAGE, ENRAGE_MORE, enc.stage));
					Combat.give(ren, MobEffects.DAMAGE_BOOST, 20 * 300, 0);
					Combat.give(ren, MobEffects.MOVEMENT_SPEED, 20 * 300, 1);
					Fx.particles(p.serverLevel(), ParticleTypes.FLAME, ren.position().add(0, 1, 0), 60, 0.6, 0.1);
				}
				if (enc.clock % (enc.enraged ? 3 : 5) == 0 && ren.distanceTo(p) > 3) {
					Vec3 to = p.position().subtract(ren.position()).normalize();
					ren.setDeltaMovement(to.x * 1.4, 0.35, to.z * 1.4);
					Anims.play(ren, Anim.LUNGE);
					Fx.trail(p.serverLevel(), ren, 0xE04040, 8, 2);
					Fx.later(4, () -> {
						if (ren.isAlive()) Fx.arc(p.serverLevel(), ren.position().add(0, 1.1, 0), to, 2.0, -0.4, 0xFFFFFF, 0xE04040);
					});
					Fx.particles(p.serverLevel(), ParticleTypes.CLOUD, ren.position(), 15, 0.4, 0.05);
					Fx.sound(ren, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.8f);
				}
			}
		}

		// new challenges
		if (!w.rivalEnabled || tick % 200 != 0) return;
		ServerLevel overworld = server.overworld();
		for (ServerPlayer p : overworld.players()) {
			PlayerData d = Progress.data(p);
			if (ACTIVE.containsKey(p.getUUID()) || p.isSpectator() || p.isCreative()) continue;
			if (d.level < stageLevel(d.rivalStage) || overworld.getGameTime() < d.rivalNext) continue;
			if (overworld.random.nextInt(4) != 0) continue;
			challenge(p, d.rivalStage);
		}

		// flavour news
		if (tick % (20 * 60 * 15) == 0 && overworld.random.nextBoolean()) {
			String news = NEWS[overworld.random.nextInt(NEWS.length)];
			for (ServerPlayer p : overworld.players()) {
				if (Progress.data(p).level >= STAGE_LEVEL[0]) Fx.chat(p, "[Hunter News] " + NAME + " " + news + ".", Fx.BLUE);
			}
		}
	}

	public static void challenge(ServerPlayer p, int stage) {
		ServerLevel level = p.serverLevel();
		Vindicator ren = ModEntities.REN.create(level);
		if (ren == null) return;
		Vec3 spot = spotNear(level, p, 6, 10);
		ren.moveTo(spot.x, spot.y, spot.z, 0, 0);
		ren.finalizeSpawn(level, level.getCurrentDifficultyAt(ren.blockPosition()), MobSpawnType.EVENT, null);
		Progress.set(ren, Attributes.MAX_HEALTH, Ascend.id("rival_hp"), hp(stage) - 24, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(ren, Attributes.ATTACK_DAMAGE, Ascend.id("rival_dmg"), dmg(stage), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(ren, Attributes.MOVEMENT_SPEED, Ascend.id("rival_speed"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		Progress.set(ren, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("rival_kb"), 0.5, AttributeModifier.Operation.ADD_VALUE);
		ren.setHealth(ren.getMaxHealth());
		ren.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(stage >= 3 ? Items.NETHERITE_SWORD : stage >= 1 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
		if (stage >= 2) {
			ren.setItemSlot(EquipmentSlot.CHEST, new ItemStack(stage >= 3 ? Items.NETHERITE_CHESTPLATE : Items.DIAMOND_CHESTPLATE));
			ren.setItemSlot(EquipmentSlot.LEGS, new ItemStack(stage >= 3 ? Items.NETHERITE_LEGGINGS : Items.DIAMOND_LEGGINGS));
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) ren.setDropChance(slot, 0f);
		ren.setCustomName(Component.literal(NAME + " [" + rankName(stage) + "]").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		ren.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
		ren.setPersistenceRequired();
		ren.addTag(TAG);
		ren.addTag(TAG + ":" + p.getUUID());
		ren.setTarget(p);

		Encounter enc = new Encounter();
		enc.rival = ren.getUUID();
		enc.stage = stage;
		enc.started = p.server.getTickCount();
		enc.bar = new ServerBossEvent(Component.literal("Rival: " + NAME), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
		enc.bar.addPlayer(p);
		ACTIVE.put(p.getUUID(), enc);
		level.addFreshEntity(ren);

		Fx.particles(level, ParticleTypes.LARGE_SMOKE, ren.position().add(0, 1, 0), 30, 0.5, 0.05);
		Fx.sound(ren, SoundEvents.RAID_HORN, 0.6f, 1.4f);
		Fx.system(p, "[Rival Encounter]", NAME + " (" + rankName(stage) + ") challenges you!", Fx.GOLD);
		say(p, line(INTRO, INTRO_MORE, stage));
	}

	/** A standable spot 6-10 blocks from the player at roughly their height (works in caves too). */
	private static Vec3 spotNear(ServerLevel level, ServerPlayer p, int minR, int maxR) {
		for (int tries = 0; tries < 24; tries++) {
			double angle = level.random.nextDouble() * Math.PI * 2;
			double r = minR + level.random.nextDouble() * (maxR - minR);
			int x = (int) Math.floor(p.getX() + Math.cos(angle) * r);
			int z = (int) Math.floor(p.getZ() + Math.sin(angle) * r);
			for (int dy = 3; dy >= -4; dy--) {
				net.minecraft.core.BlockPos feet = net.minecraft.core.BlockPos.containing(x, p.getY() + dy, z);
				if (level.getBlockState(feet.below()).blocksMotion() && level.getBlockState(feet).isAir()
						&& level.getBlockState(feet.above()).isAir()) {
					return new Vec3(x + 0.5, feet.getY(), z + 0.5);
				}
			}
		}
		return p.position().add(2, 0, 2);
	}

	private static void leave(ServerPlayer p, Encounter enc, LivingEntity ren, long cooldown) {
		Fx.particles((ServerLevel) ren.level(), ParticleTypes.LARGE_SMOKE, ren.position().add(0, 1, 0), 30, 0.5, 0.05);
		ren.discard();
		if (enc.bar != null) enc.bar.removeAllPlayers();
		Progress.data(p).rivalNext = p.server.overworld().getGameTime() + cooldown;
	}

	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (dead instanceof ServerPlayer p) {
			Encounter enc = ACTIVE.remove(p.getUUID());
			if (enc != null && p.serverLevel().getEntity(enc.rival) instanceof LivingEntity ren) {
				say(p, "Too weak. Come back when you're stronger.");
				leave(p, enc, ren, 6000);
			}
			return;
		}
		if (!dead.getTags().contains(TAG)) return;
		for (Map.Entry<UUID, Encounter> entry : ACTIVE.entrySet()) {
			if (!entry.getValue().rival.equals(dead.getUUID())) continue;
			Encounter enc = entry.getValue();
			ACTIVE.remove(entry.getKey());
			if (enc.bar != null) enc.bar.removeAllPlayers();
			ServerPlayer p = dead.getServer() == null ? null : dead.getServer().getPlayerList().getPlayer(entry.getKey());
			if (p == null) return;
			PlayerData d = Progress.data(p);
			d.rivalStage = Math.max(d.rivalStage, enc.stage + 1);
			d.rivalWins++;
			d.rivalNext = p.server.overworld().getGameTime() + 12000;
			say(p, line(DEFEAT, DEFEAT_MORE, enc.stage));
			int xp = 500 * (enc.stage + 1), gold = 300 * (enc.stage + 1);
			Progress.giveGold(p, gold);
			Progress.bigTitle(p, "RIVAL DEFEATED", NAME, Fx.GOLD);
			Fx.system(p, "[Victory]", "You defeated " + NAME + ". +" + xp + " XP, +" + gold + " Gold.", Fx.GOLD);
			Progress.giveXp(p, xp);
			Progress.checkTitles(p);
			return;
		}
	}

	/** Leftover rivals from a previous session are removed when their chunk loads. */
	static boolean isStray(Entity e) {
		if (!e.getTags().contains(TAG)) return false;
		for (Encounter enc : ACTIVE.values()) if (enc.rival.equals(e.getUUID())) return false;
		return true;
	}

	public static void clearAll() {
		for (Encounter enc : ACTIVE.values()) if (enc.bar != null) enc.bar.removeAllPlayers();
		ACTIVE.clear();
	}
}

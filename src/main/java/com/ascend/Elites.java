package com.ascend;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/** About 7% of monsters that spawn in your world are Elites: bigger, tougher, and worth 3x XP and gold. */
public final class Elites {
	private Elites() {}

	public static final String TAG = "ascend_elite";
	private static final String ROLLED = "ascend_rolled";

	public static void onLoad(Entity e, ServerLevel level) {
		if (!(e instanceof Mob mob) || !(e instanceof Enemy)) return;
		if (mob.getTags().contains(ROLLED) || mob.getTags().contains(Instances.MOB_TAG) || Shadows.isShadow(mob)
				|| mob.getTags().contains(Rival.TAG) || mob.getTags().contains(Monarchs.BOSS_TAG) || mob.getTags().contains(HiddenBosses.TAG) || AbyssLairs.isLairMob(mob) || Structures.isGuardian(mob) || mob.getTags().contains(DoubleDungeon.TAG) || mob.getTags().contains(WorldBoss.TAG) || RealmBosses.isBoss(mob) || level.dimension() == Instances.DUNGEON) return;
		mob.addTag(ROLLED);
		int chance = Monarchs.isRealm(level) ? 25 : Abyss.isAbyss(level) ? 20 : 7;
		var near = level.getNearestPlayer(mob, 96);
		if (near instanceof net.minecraft.server.level.ServerPlayer np) chance = Math.round(chance * Difficulty.eliteChance(np)); // 2.39
		if (!AscendWorld.get(level.getServer()).elitesEnabled || level.random.nextInt(100) >= chance) return;

		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("elite_hp"), 1.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("elite_dmg"), 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(mob, Attributes.MOVEMENT_SPEED, Ascend.id("elite_speed"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		Progress.set(mob, Attributes.SCALE, Ascend.id("elite_scale"), 0.2, AttributeModifier.Operation.ADD_VALUE);
		mob.setHealth(mob.getMaxHealth());
		mob.addTag(TAG);
		String base = mob.hasCustomName() ? mob.getCustomName().getString() : mob.getType().getDescription().getString();
		String prefix = Abyss.isAbyss(level) && !base.startsWith("Abyssal") ? "★ Abyssal Elite " : "★ Elite ";
		mob.setCustomName(Component.literal(prefix + base).withStyle(ChatFormatting.GOLD));
		mob.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
	}
}

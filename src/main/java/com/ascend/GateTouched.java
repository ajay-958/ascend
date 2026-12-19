package com.ascend;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Set;

/**
 * 2.30: Gate-touched monsters. At night, about 1 in 4 zombies, husks, drowned, skeletons, strays, creepers and spiders
 * in the Overworld spawn touched by Gate mana: glowing blue cracks (drawn by the client, which spots them by name),
 * +60% health, +20% damage, x1.5 XP and Gold, and a chance at a Mana Shard.
 */
public final class GateTouched {
	private GateTouched() {}

	public static final String TAG = "ascend_touched";
	public static final String PREFIX = "Gate-touched ";
	private static final String ROLLED = "ascend_touch_rolled";
	private static final Set<EntityType<?>> TYPES = Set.of(EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.SKELETON,
			EntityType.STRAY, EntityType.CREEPER, EntityType.SPIDER, EntityType.CAVE_SPIDER);

	public static void onLoad(Entity e, ServerLevel level) {
		if (!(e instanceof Mob mob) || !TYPES.contains(mob.getType()) || level.dimension() != Level.OVERWORLD) return;
		if (mob.getTags().contains(ROLLED)) return;
		mob.addTag(ROLLED);
		if (mob.hasCustomName() || mob.getTags().contains(Elites.TAG) || mob.getTags().contains(Instances.MOB_TAG) || Shadows.isShadow(mob)) return;
		if (!level.isNight() || level.random.nextInt(4) != 0) return;
		mob.addTag(TAG);
		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("touched_hp"), 0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("touched_dmg"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		mob.setHealth(mob.getMaxHealth());
		mob.setCustomName(Component.literal(PREFIX + mob.getType().getDescription().getString()).withStyle(ChatFormatting.AQUA));
		mob.setCustomNameVisible(false);
	}

	public static boolean is(Entity e) {
		return e.getTags().contains(TAG);
	}

	/** On death: a chance at a Mana Shard (the XP/Gold bonus is in Combat). */
	public static void onDeath(Mob dead) {
		if (!is(dead) || dead.getRandom().nextFloat() >= 0.35f) return;
		dead.spawnAtLocation(new ItemStack(Content.MANA_SHARD, 1 + dead.getRandom().nextInt(2)));
	}
}

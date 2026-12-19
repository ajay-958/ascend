package com.ascend.entity;

import com.ascend.HunterAssociation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 2.21: Hunter Association staff (Clerk, Appraiser, Rank Examiner). They stay at their desk, can't be hurt, never despawn. */
public class HunterNpc extends PathfinderMob {
	private final HunterAssociation.Role role;

	public HunterNpc(EntityType<? extends HunterNpc> type, Level level, HunterAssociation.Role role) {
		super(type, level);
		this.role = role;
		setInvulnerable(true);
		setPersistenceRequired();
		setCustomName(Component.literal(role.title));
		setCustomNameVisible(true);
	}

	public HunterAssociation.Role role() {
		return role;
	}

	public static AttributeSupplier.Builder attributes() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8f, 1f));
		goalSelector.addGoal(2, new RandomLookAroundGoal(this));
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!level().isClientSide() && player instanceof ServerPlayer sp) {
			getLookControl().setLookAt(player);
			HunterAssociation.talk(sp, this);
		}
		return InteractionResult.sidedSuccess(level().isClientSide());
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	public boolean requiresCustomPersistence() {
		return true;
	}
}

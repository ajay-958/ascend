package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Tells nearby clients to play a fight animation on an entity. */
public final class Anims {
	private Anims() {}

	private static final double RANGE = 96;

	public static void play(Entity e, Anim anim) {
		if (anim == null || !(e.level() instanceof ServerLevel level)) return;
		Payloads.Anim msg = new Payloads.Anim(e.getId(), anim.ordinal());
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(e) <= RANGE * RANGE) ServerPlayNetworking.send(p, msg);
		}
	}

	/** Which animation goes with a skill. */
	public static Anim forSkill(PlayerData d, int slot) {
		if (slot == Formulas.OVERDRIVE) return Anim.POWER_UP;
		if (slot == Formulas.AUTHORITY) return Anim.AUTHORITY;
		int i = slot - Formulas.SKILL_A;
		return switch (d.job()) {
			case BLADE -> new Anim[]{Anim.LUNGE, Anim.FLURRY, Anim.OVERHEAD}[i];
			case MAGE -> new Anim[]{Anim.THRUST, Anim.CAST_FORWARD, Anim.SKY_CAST}[i];
			case ASSASSIN -> new Anim[]{Anim.CROUCH, Anim.DASH, Anim.SPIN}[i];
			case SHADOW -> new Anim[]{Anim.ARISE, Anim.SNAP, Anim.DOMAIN}[i];
			default -> null;
		};
	}
}

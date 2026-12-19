package com.ascend;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/** Assassin: Stealth (Z), Shadow Step (X), Phantom Dance (C). Passive: backstabs (see Combat). */
public final class AssassinSkills {
	private AssassinSkills() {}

	public static boolean use(ServerPlayer p, PlayerData d, int slot) {
		return switch (slot) {
			case Formulas.SKILL_A -> stealth(p, d);
			case Formulas.SKILL_B -> shadowStep(p, d);
			case Formulas.ULTIMATE -> phantomDance(p, d);
			default -> false;
		};
	}

	/** Teleport the player next to an enemy, facing it. */
	static void blinkBehind(ServerPlayer p, LivingEntity target) {
		ServerLevel level = p.serverLevel();
		Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4));
		Vec3 to = target.position().subtract(behind);
		float yaw = (float) (Math.toDegrees(Math.atan2(-to.x, to.z)));
		Fx.particles(level, ParticleTypes.LARGE_SMOKE, p.position().add(0, 1, 0), 12, 0.3, 0.02);
		Fx.afterimage(level, p.position(), p.getYRot(), 0xB07CFF, 26); // the afterimage you leave behind
		Vec3 from = p.position();
		p.teleportTo(level, behind.x, target.getY(), behind.z, Set.of(), yaw, 10f);
		Vfx.beam(level, from.add(0, 1, 0), behind.add(0, 1, 0), 0.3, 0x8A5CFF, 6);
		Vfx.flare(level, from.add(0, 1, 0), 1.0, 0x6A4CFF, 5);
		Vfx.flare(level, behind.add(0, 1, 0), 1.2, 0xB07CFF, 6);
		Fx.particles(level, ParticleTypes.REVERSE_PORTAL, behind.add(0, 1, 0), 10, 0.3, 0.1);
		Fx.sound(p, SoundEvents.ENDERMAN_TELEPORT, 0.6f, 1.6f);
	}

	// ---------------------------------------------------------------- Stealth

	private static boolean stealth(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		d.stealth = 160; // 8 s
		Combat.give(p, MobEffects.INVISIBILITY, 160, 0);
		for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(32), m -> m.getTarget() == p)) {
			m.setTarget(null);
		}
		Skills.shout(p, "Stealth", Fx.PURPLE);
		Fx.particles(level, ParticleTypes.LARGE_SMOKE, p.position().add(0, 1, 0), 18, 0.5, 0.03);
		Vfx.wave(level, p.position(), 3, 0x6A4CFF, 12);
		Vfx.flare(level, p.position().add(0, 1, 0), 1.6, 0x8A5CFF, 6);
		Fx.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 1.2f);
		return true;
	}

	// ---------------------------------------------------------------- Shadow Step

	private static boolean shadowStep(ServerPlayer p, PlayerData d) {
		LivingEntity target = Combat.lookTarget(p, 24);
		if (target == null) {
			Fx.bar(p, "Look at an enemy to Shadow Step", Fx.RED);
			return false;
		}
		blinkBehind(p, target);
		d.sureCrit = 60;
		d.noFall = 20;
		Skills.shout(p, "Shadow Step", Fx.PURPLE);
		return true;
	}

	// ---------------------------------------------------------------- Phantom Dance (ultimate)

	static boolean phantomDance(ServerPlayer p, PlayerData d) {
		List<LivingEntity> targets = Combat.enemiesNear(p, p.position(), 12);
		if (targets.isEmpty()) {
			Fx.bar(p, "No enemies nearby", Fx.RED);
			return false;
		}
		if (targets.size() > 8) targets = targets.subList(0, 8);
		final List<LivingEntity> list = List.copyOf(targets);
		float damage = Formulas.physPower(d) * 1.6f;
		d.untouchable = list.size() * 5 + 10;
		d.noFall = d.untouchable + 20;
		Fx.system(p, "[Ultimate]", "Phantom Dance", Fx.PURPLE);
		Skills.shout(p, "Phantom Dance", Fx.PURPLE);

		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			final int idx = i;
			Fx.later(i * 5 + 1, () -> {
				if (!p.isAlive() || !e.isAlive()) return;
				blinkBehind(p, e);
				Anims.play(p, idx % 2 == 0 ? Anim.LUNGE : Anim.SPIN);
				p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
				Vec3 cut = e.position().subtract(p.position());
				Fx.later(2, () -> Fx.arc(p.serverLevel(), e.position().add(0, 1, 0), cut, 1.6, 0.4, 0xFFFFFF, 0xB07CFF)); // lands with the Lunge/Spin cut
				if (idx == list.size() - 1) Fx.impact(p, Fx.IMPACT_VIOLET, 0.7f);
				Vfx.hit(p.serverLevel(), e.position().add(0, e.getBbHeight() * 0.6, 0), 0xC8A8FF, 1.2);
				Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.5f);
				Combat.skillDamage(p, e, damage);
			});
		}
		return true;
	}
}

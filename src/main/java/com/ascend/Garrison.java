package com.ascend;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.42: real guards. A site (a Monarch arena, a Demon Castle) gets a garrison the first time a player comes near:
 * sentinels holding the gates, archers on towers and walls, patrols walking a route, and an elite captain. Guards are
 * already standing at their posts when you arrive, fight anyone who comes close, and walk back to their post when
 * they lose you. Everything a guard needs is kept in its tags, so it survives saving and reloading.
 */
public final class Garrison {
	private Garrison() {}

	public enum Role { SENTINEL, ARCHER, PATROL, CAPTAIN }

	/**
	 * One guard post. Offsets are relative to the site's origin (for Monarch arenas: the arena centre at fight-floor
	 * height, the throne to the north / -z). {@code route} is only for PATROL: extra waypoints (dx, dy, dz) walked in a
	 * loop, starting from the post itself.
	 */
	public record Post(int dx, int dy, int dz, Role role, EntityType<? extends Mob> type, int[][] route) {
		public Post(int dx, int dy, int dz, Role role, EntityType<? extends Mob> type) {
			this(dx, dy, dz, role, type, null);
		}
	}

	public static final String TAG = "ascend_garrison";
	static final String SITE = "ascend_site:", HOME = "ascend_home:", ROUTE = "ascend_route:", CAPTAIN = "ascend_captain";

	/** Spawns the garrison for a site. Returns how many guards stood up. */
	public static int spawn(ServerLevel level, String site, BlockPos origin, List<Post> posts, String captainName, int captainColor) {
		int n = 0;
		for (Post post : posts) {
			BlockPos at = stand(level, origin.offset(post.dx(), post.dy(), post.dz()));
			if (at == null) continue;
			if (!(post.type().create(level) instanceof Mob m)) continue;
			m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
			m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
			m.setPersistenceRequired();
			m.addTag(TAG);
			m.addTag(SITE + site);
			int leash = switch (post.role()) {
				case ARCHER -> 3;
				case SENTINEL -> 10;
				case CAPTAIN -> 14;
				case PATROL -> 40;
			};
			m.addTag(HOME + at.getX() + "," + at.getY() + "," + at.getZ() + "," + leash);
			if (post.role() == Role.PATROL && post.route() != null) {
				StringBuilder sb = new StringBuilder(ROUTE);
				sb.append(at.getX()).append(',').append(at.getY()).append(',').append(at.getZ());
				for (int[] w : post.route()) {
					BlockPos wp = origin.offset(w[0], w[1], w[2]);
					sb.append(';').append(wp.getX()).append(',').append(wp.getY()).append(',').append(wp.getZ());
				}
				m.addTag(sb.toString());
			}
			if (post.role() == Role.ARCHER) {
				var kb = m.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
				if (kb != null) Progress.set(m, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("guard_kb"), 0.8, AttributeModifier.Operation.ADD_VALUE);
				var follow = m.getAttribute(Attributes.FOLLOW_RANGE);
				if (follow != null) Progress.set(m, Attributes.FOLLOW_RANGE, Ascend.id("guard_range"), 16, AttributeModifier.Operation.ADD_VALUE);
			}
			if (post.role() == Role.CAPTAIN) {
				m.addTag(CAPTAIN);
				m.addTag("ascend_boss");   // boss music, boss-kill effects
				Progress.set(m, Attributes.MAX_HEALTH, Ascend.id("captain_hp"), 5.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				Progress.set(m, Attributes.ATTACK_DAMAGE, Ascend.id("captain_dmg"), 0.8, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				Progress.set(m, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("captain_kb"), 0.7, AttributeModifier.Operation.ADD_VALUE);
				Progress.set(m, Attributes.SCALE, Ascend.id("captain_scale"), 0.35, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
				m.setCustomName(Component.literal(captainName).withStyle(s -> s.withColor(captainColor).withBold(true)));
				m.setCustomNameVisible(true);
			}
			m.setHealth(m.getMaxHealth());
			level.addFreshEntity(m);
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 12, 0.3, 0.6, 0.3, 0.02);
			n++;
		}
		return n;
	}

	/** The post's block, or the nearest spot within a few blocks where a guard can stand (solid floor, 2 air). */
	static BlockPos stand(ServerLevel level, BlockPos p) {
		for (int r = 0; r <= 3; r++) {
			for (int dy = 2; dy >= -4; dy--) {
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
						BlockPos q = p.offset(dx, dy, dz);
						if (level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()
								&& level.getBlockState(q.below()).isSolid() && level.getFluidState(q).isEmpty())
							return q;
					}
				}
			}
		}
		return null;
	}

	/** How many guards of this site are alive and loaded (and whether its captain is among them). */
	public static int alive(ServerLevel level, String site, BlockPos center, int radius, boolean captainOnly) {
		return level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(center).inflate(radius, 96, radius),
				m -> m.isAlive() && m.getTags().contains(SITE + site) && (!captainOnly || m.getTags().contains(CAPTAIN))).size();
	}

	// ---------------------------------------------------------------- behaviour (once a second)

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) return;
		for (ServerLevel level : server.getAllLevels()) {
			java.util.Set<Mob> seen = new java.util.HashSet<>();
			for (ServerPlayer p : level.players())
				seen.addAll(level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(96), g -> g.isAlive() && g.getTags().contains(TAG)));
			for (Mob m : seen) behave(level, m);
		}
	}

	private static void behave(ServerLevel level, Mob m) {
		int[] home = home(m);
		if (home == null) return;
		BlockPos post = new BlockPos(home[0], home[1], home[2]);
		int leash = home[3];
		m.restrictTo(post, leash);
		LivingEntity target = m.getTarget();
		boolean fighting = target != null && target.isAlive() && target.distanceToSqr(m) < 40 * 40;
		double away = m.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
		if (fighting) {
			if (away > (leash + 18) * (leash + 18)) {   // chased too far: give up and go back
				m.setTarget(null);
				m.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1.1);
			}
			return;
		}
		String route = routeTag(m);
		if (route != null) {   // patrols: walk to the next waypoint when close to the current one
			String[] pts = route.substring(ROUTE.length()).split(";");
			int idx = waypoint(m);
			String[] c = pts[idx % pts.length].split(",");
			double wx = Integer.parseInt(c[0]) + 0.5, wy = Integer.parseInt(c[1]), wz = Integer.parseInt(c[2]) + 0.5;
			if (m.distanceToSqr(wx, wy, wz) < 4) {
				setWaypoint(m, (idx + 1) % pts.length);
				c = pts[(idx + 1) % pts.length].split(",");
				wx = Integer.parseInt(c[0]) + 0.5;
				wy = Integer.parseInt(c[1]);
				wz = Integer.parseInt(c[2]) + 0.5;
			}
			m.getNavigation().moveTo(wx, wy, wz, 0.8);
			return;
		}
		if (away > 4) m.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1.0);
		else if (m.getNavigation().isDone() && level.random.nextInt(6) == 0) m.setYRot(m.getYRot() + level.random.nextInt(90) - 45);
	}

	static int[] home(Entity e) {
		for (String t : e.getTags()) {
			if (!t.startsWith(HOME)) continue;
			String[] s = t.substring(HOME.length()).split(",");
			try {
				return new int[]{Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3])};
			} catch (Exception ex) {
				return null;
			}
		}
		return null;
	}

	private static String routeTag(Entity e) {
		for (String t : e.getTags()) if (t.startsWith(ROUTE)) return t;
		return null;
	}

	private static int waypoint(Entity e) {
		for (String t : e.getTags()) if (t.startsWith("ascend_wp:")) return Integer.parseInt(t.substring(10));
		return 0;
	}

	private static void setWaypoint(Entity e, int i) {
		List<String> old = new ArrayList<>();
		for (String t : e.getTags()) if (t.startsWith("ascend_wp:")) old.add(t);
		old.forEach(e::removeTag);
		e.addTag("ascend_wp:" + i);
	}

	/** The site a guard belongs to (null if it isn't one). */
	public static String siteOf(Entity e) {
		for (String t : e.getTags()) if (t.startsWith(SITE)) return t.substring(SITE.length());
		return null;
	}

	public static boolean isCaptain(Entity e) {
		return e.getTags().contains(CAPTAIN);
	}

	static Component announce(String text, ChatFormatting color) {
		return Component.literal(text).withStyle(color);
	}
}

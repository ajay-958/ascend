package com.ascend;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * 2.25: real anime skill effects, drawn by the client (client/VfxParticle) as glowing textured shapes instead of
 * clouds of dust: slashes, shockwaves, flares, beams, speed streaks, warning circles and orbs.
 * Each effect travels as one particle packet (vanilla networking), so they're cheap.
 */
public final class Vfx {
	private Vfx() {}

	public static final int SLASH = 1, WAVE = 2, FLARE = 3, BEAM = 4, STREAK = 5, WARN = 6, ORB = 7, PILLAR = 8, RING = 9;

	/** kind, colour (rgb), size, a direction/vector (meaning depends on kind), life in ticks (0 = default), extra (tilt etc.). */
	public record Options(int kind, int color, float size, float dx, float dy, float dz, int life, float extra) implements ParticleOptions {
		@Override
		public ParticleType<?> getType() {
			return TYPE;
		}
	}

	public static final MapCodec<Options> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.fieldOf("kind").forGetter(Options::kind), Codec.INT.fieldOf("color").forGetter(Options::color),
			Codec.FLOAT.fieldOf("size").forGetter(Options::size), Codec.FLOAT.fieldOf("dx").forGetter(Options::dx),
			Codec.FLOAT.fieldOf("dy").forGetter(Options::dy), Codec.FLOAT.fieldOf("dz").forGetter(Options::dz),
			Codec.INT.fieldOf("life").forGetter(Options::life), Codec.FLOAT.fieldOf("extra").forGetter(Options::extra)).apply(i, Options::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, Options> STREAM = StreamCodec.of((buf, o) -> {
		buf.writeByte(o.kind());
		buf.writeInt(o.color());
		buf.writeFloat(o.size());
		buf.writeFloat(o.dx());
		buf.writeFloat(o.dy());
		buf.writeFloat(o.dz());
		buf.writeShort(o.life());
		buf.writeFloat(o.extra());
	}, buf -> new Options(buf.readByte(), buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readShort(), buf.readFloat()));

	public static final ParticleType<Options> TYPE = new ParticleType<>(true) {
		@Override
		public MapCodec<Options> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<? super RegistryFriendlyByteBuf, Options> streamCodec() {
			return STREAM;
		}
	};

	public static void register() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, Ascend.id("vfx"), TYPE);
	}

	// ---------------------------------------------------------------- sending

	private static void send(ServerLevel level, Vec3 at, Options o) {
		for (ServerPlayer p : level.players())
			if (p.position().distanceToSqr(at) < 96 * 96) level.sendParticles(p, o, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
	}

	/**
	 * A crescent sword slash. forward = direction of the cut, radius in blocks, tilt rotates it around the forward
	 * axis (0 = horizontal sweep right-to-left, PI = backhand left-to-right, PI/2 = top-down chop).
	 */
	public static void slash(ServerLevel level, Vec3 center, Vec3 forward, double radius, double tilt, int color) {
		Vec3 f = forward.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : forward.normalize();
		send(level, center, new Options(SLASH, color, (float) radius, (float) f.x, (float) f.y, (float) f.z, 7, (float) tilt));
	}

	/** An expanding shockwave ring on the ground. */
	public static void wave(ServerLevel level, Vec3 center, double radius, int color, int life) {
		send(level, center.add(0, 0.06, 0), new Options(WAVE, color, (float) radius, 0, 0, 0, life, 0));
	}

	/** A bright flash (impact, muzzle, explosion core). */
	public static void flare(ServerLevel level, Vec3 at, double size, int color, int life) {
		send(level, at, new Options(FLARE, color, (float) size, 0, 0, 0, life, 0));
	}

	/** A beam of light from a to b. */
	public static void beam(ServerLevel level, Vec3 a, Vec3 b, double width, int color, int life) {
		Vec3 d = b.subtract(a);
		send(level, a, new Options(BEAM, color, (float) width, (float) d.x, (float) d.y, (float) d.z, life, 0));
	}

	/** A jagged lightning bolt from a to b (a beam that flickers and zig-zags). */
	public static void bolt(ServerLevel level, Vec3 a, Vec3 b, double width, int color, int life) {
		Vec3 d = b.subtract(a);
		send(level, a, new Options(BEAM, color, (float) width, (float) d.x, (float) d.y, (float) d.z, life, 1));
	}

	/** Fast streaks flying out of a point (sparks / speed lines). */
	public static void burst(ServerLevel level, Vec3 at, int count, double speed, double length, int color) {
		var r = level.random;
		for (int i = 0; i < count; i++) {
			Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian() * 0.7, r.nextGaussian()).normalize().scale(speed * (0.6 + r.nextDouble() * 0.6));
			send(level, at, new Options(STREAK, color, (float) length, (float) v.x, (float) v.y, (float) v.z, 6 + r.nextInt(4), 0));
		}
	}

	/** A streak moving with a given velocity (blocks per tick). */
	public static void streak(ServerLevel level, Vec3 at, Vec3 velocity, double length, int color, int life) {
		send(level, at, new Options(STREAK, color, (float) length, (float) velocity.x, (float) velocity.y, (float) velocity.z, life, 0));
	}

	/** A glowing warning circle on the ground (for telegraphed attacks). */
	public static void warn(ServerLevel level, Vec3 center, double radius, int color, int life) {
		send(level, center.add(0, 0.08, 0), new Options(WARN, color, (float) radius, 0, 0, 0, life, 0));
	}

	/** A crisp circle of light on the ground that fades quickly (what Fx.ring draws now). */
	public static void ring(ServerLevel level, Vec3 center, double radius, int color, int life) {
		send(level, center.add(0, 0.05, 0), new Options(RING, color, (float) radius, 0, 0, 0, life, 0));
	}

	/** A glowing orb flying from a with velocity v (blocks per tick) for life ticks. */
	public static void orb(ServerLevel level, Vec3 a, Vec3 v, double size, int color, int life) {
		send(level, a, new Options(ORB, color, (float) size, (float) v.x, (float) v.y, (float) v.z, life, 0));
	}

	/** A column of light rising from a point (height in dy). */
	public static void pillar(ServerLevel level, Vec3 base, double height, double radius, int color, int life) {
		send(level, base, new Options(PILLAR, color, (float) radius, 0, (float) height, 0, life, 0));
	}

	/** The usual hit: a flash, a few sparks. */
	public static void hit(ServerLevel level, Vec3 at, int color, double size) {
		flare(level, at, size, color, 5);
		burst(level, at, 5, 0.5, 0.6, color);
	}
}

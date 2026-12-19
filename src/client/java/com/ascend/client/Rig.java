package com.ascend.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Keyframe playback for custom-bodied bosses. Clips are generated from modelgen/monarchs.py; values are
 * added on top of each part's rest pose. Interpolation (smoothstep unless the track is linear) matches the
 * Python preview exactly.
 */
public final class Rig {
	private Rig() {}

	public static final class Clip {
		final float length;
		final boolean loop;
		final String[] parts;
		final boolean[] linear;
		final float[][] keys; // per track: [t, rx, ry, rz, ox, oy, oz] * n

		public Clip(float length, boolean loop, String[] parts, boolean[] linear, float[][] keys) {
			this.length = length;
			this.loop = loop;
			this.parts = parts;
			this.linear = linear;
			this.keys = keys;
		}

		public float length() {
			return length;
		}
	}

	/** Looks parts up by name once and caches them. */
	public static final class Parts {
		private final Function<String, ModelPart> lookup;
		private final Map<String, ModelPart> cache = new HashMap<>();

		public Parts(Function<String, ModelPart> lookup) {
			this.lookup = lookup;
		}

		ModelPart get(String name) {
			return cache.computeIfAbsent(name, lookup);
		}
	}

	private static final float[] OUT = new float[6];

	/** Add clip(time) * weight to the parts. */
	public static void apply(Parts parts, Clip clip, float time, float weight) {
		if (clip == null || weight <= 0.001f) return;
		float t = clip.loop && clip.length > 0 ? ((time % clip.length) + clip.length) % clip.length : time;
		for (int i = 0; i < clip.parts.length; i++) {
			ModelPart p = parts.get(clip.parts[i]);
			if (p == null) continue;
			sample(clip.keys[i], t, clip.linear[i]);
			p.xRot += OUT[0] * weight;
			p.yRot += OUT[1] * weight;
			p.zRot += OUT[2] * weight;
			p.x += OUT[3] * weight;
			p.y += OUT[4] * weight;
			p.z += OUT[5] * weight;
		}
	}

	private static void sample(float[] k, float t, boolean linear) {
		int n = k.length / 7;
		if (t <= k[0] || n == 1) {
			copy(k, 0);
			return;
		}
		if (t >= k[(n - 1) * 7]) {
			copy(k, n - 1);
			return;
		}
		for (int i = 0; i < n - 1; i++) {
			float t0 = k[i * 7], t1 = k[(i + 1) * 7];
			if (t >= t0 && t <= t1) {
				float f = (t - t0) / Math.max(1e-6f, t1 - t0);
				if (!linear) f = f * f * (3 - 2 * f);
				for (int c = 0; c < 6; c++) OUT[c] = Mth.lerp(f, k[i * 7 + 1 + c], k[(i + 1) * 7 + 1 + c]);
				return;
			}
		}
		copy(k, n - 1);
	}

	private static void copy(float[] k, int i) {
		System.arraycopy(k, i * 7 + 1, OUT, 0, 6);
	}
}

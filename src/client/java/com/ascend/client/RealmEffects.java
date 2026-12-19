package com.ascend.client;

import com.ascend.Ascend;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Dimension effects for The Abyss and the Monarchs' Domain. Vanilla's overworld effects crush the fog to
 * near-black at night, so distant land fell into a black band under a bright painted sky. Here the fog keeps its
 * biome colour (which matches the sky's horizon), so land and sky meet without a seam.
 */
public final class RealmEffects extends DimensionSpecialEffects {
	private final float fogKeep;

	private RealmEffects(float fogKeep) {
		super(Float.NaN, true, SkyType.NORMAL, false, false);
		this.fogKeep = fogKeep;
	}

	@Override
	public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
		return color.scale(fogKeep);
	}

	@Override
	public boolean isFoggyAt(int x, int z) {
		return false;
	}

	@Override
	public float[] getSunriseColor(float timeOfDay, float partialTick) {
		return null;
	}

	public static void register() {
		DimensionRenderingRegistry.registerDimensionEffects(Ascend.id("abyss"), new RealmEffects(1.0f));
		DimensionRenderingRegistry.registerDimensionEffects(Ascend.id("monarchs_domain"), new RealmEffects(1.0f));
	}
}

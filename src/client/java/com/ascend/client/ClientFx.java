package com.ascend.client;

import net.minecraft.client.Minecraft;

/** Client-only effects: screen shake. */
public final class ClientFx {
	private ClientFx() {}

	private static int shakeTicks;
	private static float shakeStrength;
	private static float lastYaw, lastPitch;

	public static void shake(float strength) {
		shakeTicks = 10;
		shakeStrength = strength;
	}

	static void tick(Minecraft mc) {
		if (mc.player == null) return;
		// undo last tick's offset, then apply a new one, so the camera returns to where you aimed
		if (lastYaw != 0 || lastPitch != 0) {
			mc.player.setYRot(mc.player.getYRot() - lastYaw);
			mc.player.setXRot(mc.player.getXRot() - lastPitch);
			lastYaw = lastPitch = 0;
		}
		if (shakeTicks <= 0) return;
		float s = shakeStrength * (shakeTicks / 10f) * 1.5f;
		lastYaw = (float) (Math.random() * 2 - 1) * s;
		lastPitch = (float) (Math.random() * 2 - 1) * s;
		mc.player.setYRot(mc.player.getYRot() + lastYaw);
		mc.player.setXRot(mc.player.getXRot() + lastPitch);
		shakeTicks--;
	}
}

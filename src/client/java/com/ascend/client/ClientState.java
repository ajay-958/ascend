package com.ascend.client;

import com.ascend.PlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** The client's copy of the player's status, refreshed by the server twice a second. */
public final class ClientState {
	private ClientState() {}

	public static boolean ready = false;
	public static PlayerData d = new PlayerData();
	public static CompoundTag gate = null;   // nearest gate info, or null
	public static CompoundTag inst = null;   // current dungeon/trial/penalty info, or null
	public static CompoundTag realm = null;  // Monarchs' Domain info, or null
	public static long dayTime = 0;
	public static boolean penalty = true;
	public static boolean redMoon = false; // 2.22

	// screen shake
	public static int shakeTicks = 0;
	public static float shakeStrength = 0;

	public static void update(CompoundTag tag) {
		ready = true;
		d = PlayerData.fromTag(tag.getCompound("data"));
		gate = tag.contains("gate") ? tag.getCompound("gate") : null;
		inst = tag.contains("inst") ? tag.getCompound("inst") : null;
		realm = tag.contains("realm") ? tag.getCompound("realm") : null;
		dayTime = tag.getLong("dayTime");
		penalty = tag.getBoolean("penalty");
		redMoon = tag.getBoolean("redMoon");
	}

	/** Count timers down smoothly between server updates. */
	public static void tick(Minecraft mc) {
		if (!ready) return;
		for (int i = 0; i < d.cooldown.length; i++) if (d.cooldown[i] > 0) d.cooldown[i]--;
		if (d.overdrive > 0) d.overdrive--;
		if (d.stealth > 0) d.stealth--;
		if (d.domain > 0) d.domain--;
		if (d.limitBreak > 0) d.limitBreak--;
		dayTime++;
		float max = d.maxMana();
		if (d.mana < max) d.mana = Math.min(max, d.mana + com.ascend.Formulas.manaRegenPerSec(d) / 20f);

		if (shakeTicks > 0 && !d.option(com.ascend.PlayerData.OPT_NO_SHAKE)) shakeTicks = 0; // 2.28 setting
		if (shakeTicks > 0 && mc.player != null) {
			shakeTicks--;
			float s = shakeStrength * (shakeTicks / 10f + 0.2f);
			mc.player.setYRot(mc.player.getYRot() + (mc.player.getRandom().nextFloat() - 0.5f) * s * 2f);
			mc.player.setXRot(mc.player.getXRot() + (mc.player.getRandom().nextFloat() - 0.5f) * s * 1.5f);
		}
	}
}

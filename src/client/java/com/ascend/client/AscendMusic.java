package com.ascend.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * 2.31: plays Ascend's music when the server cues it (boss fights, Gates, special structures), looping, with fades
 * between tracks. While it plays, vanilla music waits (MusicManagerMixin). Uses the Music volume slider, and can be
 * turned off in Settings.
 */
public final class AscendMusic {
	private AscendMusic() {}

	private static String wanted = "";
	private static Loop current;

	public static void cue(String track) {
		wanted = track == null ? "" : track;
	}

	/** True while one of our tracks is audible (vanilla music should wait). */
	public static boolean playing() {
		return current != null && !current.isStopped();
	}

	public static void stopNow() {
		wanted = "";
		if (current != null) {
			Minecraft.getInstance().getSoundManager().stop(current);
			current = null;
		}
	}

	/** Every client tick. */
	public static void tick(Minecraft mc) {
		String want = ClientState.d.option(com.ascend.PlayerData.OPT_NO_MUSIC) ? wanted : "";
		if (mc.level == null) want = "";
		if (current != null && current.isStopped()) current = null;
		if (current != null && current.track.equals(want)) current.fading = false; // cued again while fading: come back
		if (current != null && !current.track.equals(want)) current.fadeOut();
		if (!want.isEmpty() && (current == null || current.fading)) {
			if (current == null || current.isStopped() || current.vol < 0.05f) {
				if (current != null) mc.getSoundManager().stop(current);
				current = new Loop(want);
				mc.getMusicManager().stopPlaying();
				mc.getSoundManager().play(current);
			}
		}
	}

	private static float baseVolume(String track) {
		return switch (track) {
			case "dungeon", "abyss", "domain", "temple", "castle", "sanctum" -> 0.55f; // area themes stay in the background
			default -> 0.85f; // battle themes
		};
	}

	static final class Loop extends AbstractTickableSoundInstance {
		final String track;
		float vol = 0f;
		boolean fading;
		private final float max;

		Loop(String track) {
			super(SoundEvent.createVariableRangeEvent(com.ascend.Ascend.id("music." + track)), SoundSource.MUSIC, RandomSource.create());
			this.track = track;
			this.looping = true;
			this.delay = 0;
			this.relative = true;
			this.attenuation = SoundInstance.Attenuation.NONE;
			this.max = baseVolume(track);
			this.volume = 0.001f;
		}

		void fadeOut() {
			fading = true;
		}

		@Override
		public void tick() {
			if (fading) {
				vol -= max / 30f; // 1.5 s
				if (vol <= 0) {
					stop();
					return;
				}
			} else if (vol < max) {
				vol = Math.min(max, vol + max / 40f); // 2 s
			}
			this.volume = Math.max(0.001f, vol);
		}
	}
}

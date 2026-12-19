package com.ascend.client.mixin;

import com.ascend.client.AscendMusic;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 2.31: vanilla music waits while an Ascend track (boss fight, Gate, structure) is playing. */
@Mixin(MusicManager.class)
public class MusicManagerMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void ascend$waitForAscendMusic(CallbackInfo ci) {
		if (AscendMusic.playing()) ci.cancel();
	}
}

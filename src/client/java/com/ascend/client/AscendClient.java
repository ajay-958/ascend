package com.ascend.client;

import com.ascend.Formulas;
import com.ascend.net.Payloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class AscendClient implements ClientModInitializer {
	public static KeyMapping statusKey, infoKey, dashKey, armyKey, guideKey, achievementsKey, skipTutorialKey;
	/** 2.38: how long (ticks) the skip-tutorial key has been held; 30 = 1.5 s skips. */
	public static int skipHold;
	private static long askedDifficulty;
	/** One key per skill slot: Overdrive, skill A, skill B, ultimate, Ruler's Authority. */
	public static final KeyMapping[] SKILL_KEYS = new KeyMapping[Formulas.SLOTS];

	private static KeyMapping key(String name, int glfw) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.ascend." + name, InputConstants.Type.KEYSYM, glfw, "category.ascend"));
	}

	@Override
	public void onInitializeClient() {
		com.ascend.Content.SHIFT = net.minecraft.client.gui.screens.Screen::hasShiftDown; // 2.40: tooltips show details on Shift
		BossRenderers.register();
		VfxParticle.register(); // 2.25 skill effects
		AbyssSky.register();
		DomainSky.register();
		RealmEffects.register();
		for (net.minecraft.world.level.block.Block b : com.ascend.AbyssBlocks.CUTOUT)
			net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.renderer.RenderType.cutout());
		net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(com.ascend.StructureBlocks.LUMEN_LADDER, net.minecraft.client.renderer.RenderType.cutout());
		net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlocks(net.minecraft.client.renderer.RenderType.cutout(), // 2.30 props
				com.ascend.PropBlocks.BONE_PILE, com.ascend.PropBlocks.RELIC_URN, com.ascend.PropBlocks.MANA_CANDLE, com.ascend.PropBlocks.MANA_WEB);
		for (net.minecraft.world.level.block.Block b : com.ascend.PropBlocks.THEMED.values()) // 2.33 themed props (ice, flames, webs have see-through pixels)
			net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.renderer.RenderType.translucent());
		for (net.minecraft.world.level.block.Block b : com.ascend.AbyssBlocks.TRANSLUCENT)
			net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.renderer.RenderType.translucent());
		// Rebind any of these in Options > Controls > Key Binds > Ascend
		statusKey = key("status", GLFW.GLFW_KEY_V);
		infoKey = key("info", GLFW.GLFW_KEY_TAB); // shows the info panel for 5 seconds
		dashKey = key("dash", GLFW.GLFW_KEY_LEFT_ALT); // 2.25 dodge dash
		armyKey = key("army", GLFW.GLFW_KEY_G); // 2.25 Shadow Army screen
		guideKey = key("guide", GLFW.GLFW_KEY_H); // 2.28 Hunter's Guide
		achievementsKey = key("achievements", GLFW.GLFW_KEY_O); // 2.36 Achievements
		skipTutorialKey = key("skip_tutorial", GLFW.GLFW_KEY_K); // 2.38: hold to skip the tutorial
		SKILL_KEYS[Formulas.OVERDRIVE] = key("overdrive", GLFW.GLFW_KEY_R);
		SKILL_KEYS[Formulas.SKILL_A] = key("skill_a", GLFW.GLFW_KEY_Z);
		SKILL_KEYS[Formulas.SKILL_B] = key("skill_b", GLFW.GLFW_KEY_X);
		SKILL_KEYS[Formulas.ULTIMATE] = key("ultimate", GLFW.GLFW_KEY_C);
		SKILL_KEYS[Formulas.AUTHORITY] = key("authority", GLFW.GLFW_KEY_B);

		ClientPlayNetworking.registerGlobalReceiver(Payloads.Sync.TYPE, (msg, ctx) -> ClientState.update(msg.tag()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.SystemMessage.TYPE, (msg, ctx) -> Hud.push(msg.title(), msg.body(), msg.color()));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((h, sender, client) -> {
			AscendMusic.stopNow();
			Hud.partyData("");
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.AchievementUnlocked.TYPE, (msg, ctx) -> Hud.achievement(msg.id())); // 2.36
		ClientPlayNetworking.registerGlobalReceiver(Payloads.PartyHud.TYPE, (msg, ctx) -> Hud.partyData(msg.data())); // 2.32
		ClientPlayNetworking.registerGlobalReceiver(Payloads.MusicCue.TYPE, (msg, ctx) -> AscendMusic.cue(msg.track())); // 2.31
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Aura.TYPE, (msg, ctx) -> BossRenderers.Auras.set(msg.entityId(), msg.color(), msg.ticks()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Anim.TYPE, (msg, ctx) -> Poses.start(msg.entityId(), com.ascend.Anim.byId(msg.anim())));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Fx.TYPE, (msg, ctx) -> {
			if (msg.kind() == 0) {
				ClientState.shakeTicks = 10;
				ClientState.shakeStrength = msg.strength() * (ClientState.d.fxLevel == 0 ? 0.5f : 1f);
			} else if (msg.kind() == 4) {
				Hud.letterbox((int) msg.strength());
			} else if (msg.kind() >= com.ascend.Fx.SCREEN_DODGE) {
				Hud.screenFx(msg.kind(), msg.strength()); // 2.27
			} else {
				Hud.impact(msg.kind(), msg.strength());
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(DomainSky::tickEmbers);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				ClientState.ready = false;
				Poses.clear();
				BossRenderers.Auras.clear();
				return;
			}
			AscendMusic.tick(client);
			if (!client.isPaused()) {
				ClientState.tick(client);
				if (ClientState.d.awaken > 0 && ClientState.d.cinematic <= 0) ClientState.d.awaken--; // smooth timer between syncs
				if (ClientState.d.cinematic > 0) ClientState.d.cinematic--;
			}
			while (statusKey.consumeClick()) client.setScreen(new StatusScreen());
			while (guideKey.consumeClick()) client.setScreen(new GuideScreen());
			while (achievementsKey.consumeClick()) client.setScreen(new AchievementsScreen());
			// 2.39: first join: choose a difficulty (asked again if somehow still unset a few seconds later)
			if (ClientState.ready && ClientState.d.difficulty < 0 && client.screen == null && System.currentTimeMillis() - askedDifficulty > 4000) {
				askedDifficulty = System.currentTimeMillis();
				client.setScreen(new DifficultyScreen(null));
			}
			// 2.38: hold the skip key for 1.5 s while the tutorial tracker is up to skip the whole tutorial
			while (skipTutorialKey.consumeClick()) { }
			var td = ClientState.d;
			boolean tracker = client.screen == null && td.tutStep >= 0 && td.tutStep < com.ascend.Tutorial.DONE
					&& td.option(com.ascend.PlayerData.OPT_HIDE_TUTORIAL);
			if (tracker && skipTutorialKey.isDown()) {
				if (++skipHold == 30) {
					ClientPlayNetworking.send(new Payloads.SetOption(2, 0));
					client.player.playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 0.8f);
				}
			} else skipHold = 0;
			while (armyKey.consumeClick()) {
				if (ClientState.d.job() == com.ascend.Job.SHADOW) client.setScreen(new ShadowArmyScreen());
				else client.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Only a Shadow Sovereign commands a shadow army."), true);
			}
			while (infoKey.consumeClick()) Hud.showInfo();
			if (infoKey.isDown()) Hud.showInfo(); // stays up while held
			for (int i = 0; i < SKILL_KEYS.length; i++) {
				while (SKILL_KEYS[i].consumeClick()) ClientPlayNetworking.send(new Payloads.UseSkill(i));
			}
			while (dashKey.consumeClick()) { // dash the way you're moving (forward if you're standing still)
				var in = client.player.input;
				double sx = in.leftImpulse, sz = in.forwardImpulse;
				if (Math.abs(sx) < 0.01 && Math.abs(sz) < 0.01) sz = 1;
				double yaw = Math.toRadians(client.player.getYRot());
				double dx = sx * Math.cos(yaw) - sz * Math.sin(yaw), dz = sz * Math.cos(yaw) + sx * Math.sin(yaw);
				int deg = (int) Math.round(Math.toDegrees(Math.atan2(dz, dx)) + 360) % 360;
				ClientPlayNetworking.send(new Payloads.UseSkill(com.ascend.Skills.DASH + deg));
			}
		});

		HudRenderCallback.EVENT.register(Hud::render);
	}

	public static String keyName(KeyMapping key) {
		return key.getTranslatedKeyMessage().getString().toUpperCase();
	}
}

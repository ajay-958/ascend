package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ascend: an anime-style leveling mod.
 * This file wires everything together; each system lives in its own class:
 *   Progress (XP, levels, stats, titles)   Skills + BladeSkills/MageSkills/AssassinSkills/Shadows
 *   Combat (damage rules, crits, numbers)   Gates + Instances + DungeonBuilder (dungeons)
 *   Quests (daily quest)   Rival   Elites   Shop   Commands   Formulas (all the numbers)
 */
public class Ascend implements ModInitializer {
	public static final String MOD_ID = "ascend";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Player data, saved with the player and kept on death. */
	public static final AttachmentType<PlayerData> DATA = AttachmentRegistry.<PlayerData>builder()
			.persistent(PlayerData.CODEC)
			.copyOnDeath()
			.initializer(PlayerData::new)
			.buildAndRegister(id("player_data"));

	@Override
	public void onInitialize() {
		com.ascend.entity.ModEntities.init();
		Content.register();
		ModSounds.register();
		Vfx.register(); // 2.25 skill effects
		// 2.21: Mana Ore in every Overworld biome
		net.fabricmc.fabric.api.biome.v1.BiomeModifications.addFeature(net.fabricmc.fabric.api.biome.v1.BiomeSelectors.foundInOverworld(),
				net.minecraft.world.level.levelgen.GenerationStep.Decoration.UNDERGROUND_ORES,
				net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.PLACED_FEATURE, id("ore_mana")));
		registerNetworking();

		ServerPlayerEvents.JOIN.register(this::onJoin);
		ServerPlayerEvents.LEAVE.register(p -> {
			Shadows.recallAll(p, false);
			Instances.onLeave(p);
			Quests.forget(p);
			Passives.forget(p);
			Music.forget(p);
			Party.onLeave(p);
			Party.forget(p);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, p, alive) -> {
			Instances.onRespawn(p);
			restoreAfterDeath(p);
			p.setHealth(p.getMaxHealth());
			// once more a tick later: the respawned player isn't always fully set up when this event fires
			Fx.later(1, () -> {
				if (!p.isRemoved() && p.isAlive()) {
					restoreAfterDeath(p);
					p.setHealth(p.getMaxHealth());
				}
			});
		});

		ServerLivingEntityEvents.ALLOW_DAMAGE.register(Combat::allowDamage);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(Combat::afterDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(Combat::afterDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(Instances::onDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(HiddenBosses::onDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(AbyssLairs::onDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(Structures::onDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(DomainGuardians::onDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(MobStyles::onDeath);
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer p && Instances.isInside(p)) return Instances.emergencyReturn(p);
			if (entity instanceof ServerPlayer p && RiftThrone.isThrone(p.level())) return RiftThrone.emergencyReturn(p); // 2.35
			return Shadows.allowDeath(entity);
		});
		// keys are soulbound: they stay with you through death (runs last, only when the death really happens)
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer p && !p.serverLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY)) {
				PlayerData d = Progress.data(p);
				var inv = p.getInventory();
				for (int i = 0; i < inv.getContainerSize(); i++) {
					var st = inv.getItem(i);
					if (st.is(Content.ABYSS_KEY)) d.keptAbyssKeys += st.getCount();
					else if (st.is(Content.MONARCH_KEY)) d.keptMonarchKeys += st.getCount();
					else continue;
					inv.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
				}
			}
			return true;
		});

		// dungeon walls can't be broken in survival (no digging past locked doors)
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (world.dimension() != Instances.DUNGEON || player.isCreative()) return true;
			if (player instanceof ServerPlayer sp) Fx.bar(sp, "The dungeon's walls are indestructible.", Fx.RED);
			return false;
		});
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer sp) Quests.onBlockBroken(sp);
		});

		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			// clean up leftovers from a previous session
			if (Combat.isStrayNumber(entity) || (Shadows.isShadow(entity) && !Shadows.isTracked(entity)) || Rival.isStray(entity)
					|| Monarchs.isStray(entity) || AbyssLairs.isStray(entity) || Structures.isStray(entity) || HunterParties.isStray(entity) || WorldBoss.isStray(entity)) {
				entity.discard();
				return;
			}
			HiddenBosses.onLoad(entity, world);
			DomainGuardians.onLoad(entity, world);
			Abyss.onLoad(entity, world);
			Monarchs.onLoad(entity, world);
			RedMoon.onLoad(entity, world);
			RealmBosses.onLoad(entity, world);
			Elites.onLoad(entity, world);
			GateTouched.onLoad(entity, world); // 2.30
			Difficulty.onLoad(entity, world); // 2.39
		});

		ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
		ServerTickEvents.END_SERVER_TICK.register(Difficulty::tick); // 2.39
		ServerPlayerEvents.COPY_FROM.register((oldP, newP, alive) -> {         // 2.39 Easy: keep your items and levels
			if (alive || !Difficulty.keepsInventory(newP) || newP.serverLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY)) return;
			newP.getInventory().replaceWith(oldP.getInventory());
			newP.experienceLevel = oldP.experienceLevel;
			newP.totalExperience = oldP.totalExperience;
			newP.experienceProgress = oldP.experienceProgress;
		});
		ServerLifecycleEvents.SERVER_STARTING.register(HunterAssociation::addToVillages);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			Instances.clearAll();
			Rival.clearAll();
			Monarchs.clearAll();
			AbyssLairs.clearAll();
			Structures.clearAll();
			DomainGuardians.clearAll();
			RealmBosses.clearAll();
			AbyssDungeons.clearAll();
			Fx.clearScheduler();
			TimeFx.reset(server);
			WorldBoss.reset(server);
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> Commands.register(dispatcher));
		LOG.info("[Ascend] The System is online.");
	}

	private void registerNetworking() {
		PayloadTypeRegistry.playS2C().register(Payloads.Sync.TYPE, Payloads.Sync.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.SystemMessage.TYPE, Payloads.SystemMessage.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.Fx.TYPE, Payloads.Fx.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.Anim.TYPE, Payloads.Anim.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.Aura.TYPE, Payloads.Aura.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.MusicCue.TYPE, Payloads.MusicCue.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.PartyHud.TYPE, Payloads.PartyHud.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.AchievementUnlocked.TYPE, Payloads.AchievementUnlocked.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.SpendPoint.TYPE, Payloads.SpendPoint.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.UseSkill.TYPE, Payloads.UseSkill.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.ArmyAction.TYPE, Payloads.ArmyAction.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.ChooseJob.TYPE, Payloads.ChooseJob.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.EquipTitle.TYPE, Payloads.EquipTitle.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.Unequip.TYPE, Payloads.Unequip.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.Buy.TYPE, Payloads.Buy.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.Respec.TYPE, Payloads.Respec.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.ForgeItem.TYPE, Payloads.ForgeItem.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.AutoAssign.TYPE, Payloads.AutoAssign.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.SetOption.TYPE, Payloads.SetOption.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Payloads.SpendPoint.TYPE, (msg, ctx) -> Progress.spendPoints(ctx.player(), msg.stat(), msg.amount()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.UseSkill.TYPE, (msg, ctx) -> {
			if (msg.slot() >= Skills.DASH) Skills.dash(ctx.player(), msg.slot() - Skills.DASH); // 2.25: dodge dash (angle in degrees)
			else Skills.use(ctx.player(), msg.slot());
		});
		ServerPlayNetworking.registerGlobalReceiver(Payloads.ArmyAction.TYPE, (msg, ctx) -> Shadows.armyAction(ctx.player(), msg.action(), msg.index(), msg.text()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.ChooseJob.TYPE, (msg, ctx) -> Instances.startTrial(ctx.player(), Job.byId(msg.job())));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.EquipTitle.TYPE, (msg, ctx) -> Progress.equipTitle(ctx.player(), msg.title()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Unequip.TYPE, (msg, ctx) -> Gear.unequip(ctx.player(), msg.slot()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Buy.TYPE, (msg, ctx) -> Shop.buy(ctx.player(), msg.index()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.ForgeItem.TYPE, (msg, ctx) -> Forge.craft(ctx.player(), msg.index()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.AutoAssign.TYPE, (msg, ctx) -> Progress.autoAssign(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.SetOption.TYPE, (msg, ctx) -> Progress.setOption(ctx.player(), msg.key(), msg.value()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Respec.TYPE, (msg, ctx) -> {
			if (msg.confirm()) Progress.respec(ctx.player());
		});
	}

	/**
	 * After a death: give back the soulbound keys and re-apply the stat bonuses (max health from VIT and level).
	 * Called on respawn, on join and every second as a safety net, so nothing is lost if one of those is missed.
	 */
	static void restoreAfterDeath(ServerPlayer p) {
		if (!p.isAlive() || p.isSpectator()) return;
		PlayerData d = Progress.data(p);
		boolean changed = false;
		if (d.keptAbyssKeys > 0) { // keys don't stack: one is all you ever need
			if (!p.getInventory().contains(new net.minecraft.world.item.ItemStack(Content.ABYSS_KEY)))
				giveOrDrop(p, new net.minecraft.world.item.ItemStack(Content.ABYSS_KEY));
			d.keptAbyssKeys = 0;
			changed = true;
		}
		if (d.keptMonarchKeys > 0) {
			if (!p.getInventory().contains(new net.minecraft.world.item.ItemStack(Content.MONARCH_KEY)))
				giveOrDrop(p, new net.minecraft.world.item.ItemStack(Content.MONARCH_KEY));
			d.keptMonarchKeys = 0;
			changed = true;
		}
		var hp = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
		double want = Formulas.vitHealth(Formulas.stat(d, 2), d.level);
		var mod = hp == null ? null : hp.getModifier(Progress.VIT_ID);
		if (hp != null && Math.abs((mod == null ? 0 : mod.amount()) - want) > 0.01) {
			Progress.applyStats(p);
			changed = true;
		}
		if (changed) Progress.sync(p);
	}

	private static void giveOrDrop(ServerPlayer p, net.minecraft.world.item.ItemStack st) {
		if (!p.getInventory().add(st)) p.drop(st, false);
	}

	private void onJoin(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		restoreAfterDeath(p);
		d.awaken = 0;
		d.cinematic = 0;
		Ultimates.clearBuffs(p);
		Progress.applyStats(p);
		Instances.onJoin(p);
		Abyss.giveKeyIfEarned(p);
		Monarchs.giveKeyIfEarned(p);
		Progress.sync(p);
		if (d.welcomed) {
			Fx.system(p, "[System]", "Welcome back, " + p.getName().getString() + ". " + Formulas.rank(d.level) + ", Level " + d.level + ".", Fx.BLUE);
		} else {
			d.welcomed = true;
			Fx.system(p, "[System]", "You have been chosen as a Player.", Fx.BLUE);
			Fx.system(p, "[System]", "Press V to open your Status window, and H for the Hunter's Guide.", Fx.BLUE);
			Fx.sound(p, SoundEvents.BEACON_ACTIVATE, 0.8f, 1.4f);
		}
	}

	/**
	 * 2.39.1: Ascend has its own per-player difficulty, so Minecraft's is kept at Normal and locked (no double scaling,
	 * and Peaceful can't empty the Gates). Hardcore worlds stay on Hard, as vanilla requires.
	 */
	private static void lockVanillaDifficulty(MinecraftServer server) {
		if (server.getWorldData().isHardcore()) return;
		if (server.getWorldData().getDifficulty() != net.minecraft.world.Difficulty.NORMAL) {
			server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
			LOG.info("Ascend: Minecraft difficulty set to Normal (Ascend uses its own per-player difficulty)");
		}
		if (!server.getWorldData().isDifficultyLocked()) server.setDifficultyLocked(true);
	}

	private void onServerTick(MinecraftServer server) {
		long tick = server.getTickCount();
		Fx.tickScheduler(tick);
		TimeFx.tick(server);
		if (tick % 20 == 0) WorldBoss.tick(server);
		if (tick % 20 == 0) lockVanillaDifficulty(server); // 2.39.1
		RiftThrone.tick(server, tick);
		Combat.tickNumbers();
		Shadows.tickAll(server, tick);
		Instances.tick(server, tick);
		Gates.tick(server, tick);
		RedMoon.tick(server, tick);
		OverworldSites.tick(server, tick);
		HunterParties.tick(server, tick);
		DoubleDungeon.tick(server, tick);
		RealmBosses.tick(server, tick);
		RealmSites.tick(server, tick);
		DragonFight.tick(server, tick);
		Rival.tick(server, tick);
		Monarchs.tick(server, tick);
		Garrison.tick(server);   // 2.42: guards hold their posts
		HiddenBosses.tick(server, tick);
		AbyssLairs.tick(server, tick);
		Structures.tick(server, tick);
		DomainGuardians.tickAll(server, tick);
		MobStyles.tick(server, tick);
		Abyss.tick(server, tick);
		KeyPortals.tick(server, tick);
		Monarchs.tickSpawns(server, tick);
		AbyssDungeons.tick(server, tick);
		Creatures.tick(server, tick);

		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PlayerData d = Progress.data(p);
			Skills.tick(p, d, tick);
			if (tick % 5 == 0) Monarchs.voidRescue(p);
			Quests.trackMovement(p, d);
			if (tick % 20 == 0) {
				Quests.tickSecond(p, d);
				Tutorial.tickSecond(p, d);
				Music.tickSecond(p);
				Party.tickSecond(p);
				FinalQuest.tickSecond(p, d);
				WorldBoss.checkCycle(p, d);
				Achievements.tickSecond(p, d);
			}
			if (tick % 20 == 0) {
				Gear.tickSecond(p, d);
				restoreAfterDeath(p);
			}
			if (tick % 10 == 0) Progress.sync(p);
		}
	}
}

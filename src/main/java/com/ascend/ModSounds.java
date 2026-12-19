package com.ascend;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.Map;

/**
 * Every Ascend mob's own voice (2.19): ambient, hurt and death sound events per mob (see assets/ascend/sounds.json).
 * Normal mobs use re-pitched game sounds that fit them; bosses use their own generated audio. Also the sounds of
 * the mobs' signature moves.
 */
public final class ModSounds {
	private ModSounds() {}

	private static final String[] MOBS = {"goblin", "goblin_archer", "brood_spider", "ghoul", "skeleton_warrior", "hell_knight", "orc_grunt", "demon_imp", "dragonkin", "dragonkin_archer", "crystal_golem", "prism_crawler", "frost_revenant", "rime_archer", "sporeling", "myconid_brute", "void_walker", "void_caster", "neon_crawler", "neon_lurker", "demon_legionnaire", "hellfire_archer", "ice_elf_archer", "frost_giant", "fallen_angel_knight", "seraph_caster", "glass_lynx", "rime_wolf", "glow_mantis", "riftmaw", "ash_stalker", "rime_prowler", "rift_hound", "shardback", "aurora_bear", "spore_toad", "void_strider", "cinder_rhino", "glacier_mammoth", "astral_ram", "prism_stag", "frost_yak", "shroomhog", "void_moth", "lumen_beetle", "cinder_boar", "snow_owl", "star_steed", "ren", "goblin_chief", "spider_queen", "death_knight", "orc_warlord", "vaskar", "behemoth", "azgaroth", "sylvara", "aurelion", "crystal_colossus", "aurora_wraith", "neon_stalker", "void_knight", "prismara", "aurorax", "vorr", "nyxeris", "lumara", "infernal_champion", "frozen_regent", "star_oracle", "hive_mother", "crystal_sentinel"};
	private static final Map<String, SoundEvent[]> BY_ID = new HashMap<>();
	private static final Map<EntityType<?>, SoundEvent[]> BY_TYPE = new HashMap<>();

	public static SoundEvent ICE_SHARD, CRYSTAL_BURST, VOID_ORB, LIGHT_LANCE, SPORE_PUFF, FIRE_BURST, WEB_SPIT, QUAKE;

	private static SoundEvent reg(String path) {
		var id = Ascend.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** 2.31 music tracks (sounds/music/<name>.ogg, streamed). */
	public static final String[] MUSIC = {"battle", "monarch", "infernal_boss", "shadow_boss", "dragon", "dungeon", "abyss", "domain", "temple", "castle", "sanctum",
			// 2.32: a theme per kind of boss, and the calm background music of The Abyss and the Domain
			"red_gate", "seal_boss", "lair_crystal", "lair_aurora", "lair_fungal", "lair_void", "lair_neon", "guardian_flame", "guardian_frost", "guardian_star", "monarch_flame", "monarch_frost", "monarch_light", "rival", "calamity", "abyss_calm", "domain_calm", "calamity_awakened"};

	public static void register() {
		for (String m : MUSIC) reg("music." + m);
		for (String m : MOBS)
			BY_ID.put(m, new SoundEvent[]{reg("entity." + m + ".ambient"), reg("entity." + m + ".hurt"), reg("entity." + m + ".death")});
		ICE_SHARD = reg("move.ice_shard");
		CRYSTAL_BURST = reg("move.crystal_burst");
		VOID_ORB = reg("move.void_orb");
		LIGHT_LANCE = reg("move.light_lance");
		SPORE_PUFF = reg("move.spore_puff");
		FIRE_BURST = reg("move.fire_burst");
		WEB_SPIT = reg("move.web_spit");
		QUAKE = reg("move.quake");
	}

	private static SoundEvent[] of(Entity e) {
		SoundEvent[] s = BY_TYPE.get(e.getType());
		if (s == null) {
			var key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
			if (!key.getNamespace().equals("ascend")) return null;
			s = BY_ID.get(key.getPath());
			if (s != null) BY_TYPE.put(e.getType(), s);
		}
		return s;
	}

	public static SoundEvent ambient(Entity e) {
		SoundEvent[] s = of(e);
		return s == null ? null : s[0];
	}

	public static SoundEvent hurt(Entity e) {
		SoundEvent[] s = of(e);
		return s == null ? null : s[1];
	}

	public static SoundEvent death(Entity e) {
		SoundEvent[] s = of(e);
		return s == null ? null : s[2];
	}
}

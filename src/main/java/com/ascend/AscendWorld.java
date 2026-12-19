package com.ascend;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/** World-wide data saved with the world: open Gates and the mod's settings (/ascend config). */
public class AscendWorld extends SavedData {

	public static class Gate {
		public int id;
		public double x, y, z;
		public int rank;          // 0 = E ... 5 = S
		public int tier = 1;      // Awakening star (S-Rank Gates only, grows with your level)
		public boolean red;
		public long opened;       // game time when it opened
		public transient int instance = -1;
		public transient int abyssBiome = -1; // >= 0: an Abyss Rift dungeon (see AbyssDungeons), never saved
		public boolean warned;    // dungeon break warning sent
		public boolean keyed;     // 2.21: opened with a Dungeon Key (maybe inside a base): leaves no Gate Scar
		public boolean infernal;  // 2.23: an Infernal Gate in the Nether (demon dungeon, better rewards)
	}

	/** A Monarch's throne in the Monarchs' Domain (one per region). */
	public static class Throne {
		public boolean located, built;
		public int x, y, z;
		public long nextSpawn;
		public long readyAtMillis; // real-time cooldown (Monarchs: a real day after a kill)
		public int style;          // arena version: older arenas are rebuilt once with the current blocks
		public boolean garrisonUp, wardenDown; // 2.42: the throne's guards stand this cycle / its Throne Warden has been beaten
	}

	public final Throne[] thrones = {new Throne(), new Throne(), new Throne()};

	public Throne throne(int i) {
		return thrones[i];
	}

	/** Abyss lairs that have been found, keyed "lairIndex:regionX:regionZ" (see AbyssLairs: placed like vanilla structures). */
	public final Map<String, Throne> lairSites = new HashMap<>();
	/** Molten Colosseums whose gauntlet has been beaten (structure start chunk). */
	public final java.util.Set<Long> clearedColosseums = new java.util.HashSet<>();
	/** 2.22: Hunter camps whose ambush has happened, and Double Dungeons that have been beaten (structure start chunk). */
	public final java.util.Set<Long> ambushedCamps = new java.util.HashSet<>(), clearedTemples = new java.util.HashSet<>();
	public final java.util.Set<Long> ambushedRuins = new java.util.HashSet<>(); // 2.23: Shadow Ruins whose remnants have risen
	public final java.util.Set<Long> castleGarrisons = new java.util.HashSet<>(); // 2.42: Demon Castles whose guards were posted

	private static ListTag saveThrones(Throne[] arr) {
		ListTag list = new ListTag();
		for (Throne t : arr) {
			CompoundTag c = new CompoundTag();
			c.putBoolean("located", t.located);
			c.putBoolean("built", t.built);
			c.putInt("x", t.x);
			c.putInt("y", t.y);
			c.putInt("z", t.z);
			c.putLong("nextSpawn", t.nextSpawn);
			c.putLong("readyAt", t.readyAtMillis);
			c.putInt("style", t.style);
			c.putBoolean("garrisonUp", t.garrisonUp);
			c.putBoolean("wardenDown", t.wardenDown);
			list.add(c);
		}
		return list;
	}

	private static void loadThrones(ListTag list, Throne[] arr) {
		for (int i = 0; i < Math.min(arr.length, list.size()); i++) {
			CompoundTag c = list.getCompound(i);
			Throne t = arr[i];
			t.located = c.getBoolean("located");
			t.built = c.getBoolean("built");
			t.x = c.getInt("x");
			t.y = c.getInt("y");
			t.z = c.getInt("z");
			t.nextSpawn = c.getLong("nextSpawn");
			t.readyAtMillis = c.getLong("readyAt");
			t.style = c.getInt("style");
			t.garrisonUp = c.getBoolean("garrisonUp");
			t.wardenDown = c.getBoolean("wardenDown");
		}
	}

	public final List<Gate> gates = new ArrayList<>();
	public int nextGateId = 1;
	public int nextInstance = 1;

	// settings
	public boolean gatesEnabled = true;
	public int gateIntervalMinutes = 10;
	public int maxGates = 4;
	public int gateBreakDays = 3;
	public long redMoonDay = -100, redMoonRolled = -100; // 2.22 Red Moon: the day number it's on, and the last day rolled
	public boolean penaltyEnabled = true;
	public boolean endArenaDone; // 2.24: the End arena's new decorations have been built
	// 2.35: Kamish survives quitting; the Rift Throne arena is built once
	public String wbUuid = "", wbOwner = "";
	public int wbTier;
	public boolean wbThrone, wbAwakened, wbUnbound, throneBuilt;
	public boolean rivalEnabled = true;
	public boolean elitesEnabled = true;

	public static final SavedData.Factory<AscendWorld> FACTORY = new SavedData.Factory<>(AscendWorld::new, AscendWorld::load, null);

	public static AscendWorld get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ascend");
	}

	public Gate gate(int id) {
		for (Gate g : gates) if (g.id == id) return g;
		return null;
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		for (Gate g : gates) {
			CompoundTag t = new CompoundTag();
			t.putInt("id", g.id);
			t.putDouble("x", g.x);
			t.putDouble("y", g.y);
			t.putDouble("z", g.z);
			t.putInt("rank", g.rank);
			t.putInt("tier", g.tier);
			t.putBoolean("red", g.red);
			t.putLong("opened", g.opened);
			t.putBoolean("warned", g.warned);
			t.putBoolean("keyed", g.keyed);
			t.putBoolean("infernal", g.infernal);
			list.add(t);
		}
		tag.put("gates", list);
		tag.put("thrones", saveThrones(thrones));
		ListTag sites = new ListTag();
		for (Map.Entry<String, Throne> e : lairSites.entrySet()) {
			CompoundTag c = saveThrones(new Throne[]{e.getValue()}).getCompound(0);
			c.putString("key", e.getKey());
			sites.add(c);
		}
		tag.put("lairSites", sites);
		tag.putLongArray("clearedColosseums", clearedColosseums.stream().mapToLong(Long::longValue).toArray());
		tag.putLongArray("ambushedCamps", ambushedCamps.stream().mapToLong(Long::longValue).toArray());
		tag.putLongArray("clearedTemples", clearedTemples.stream().mapToLong(Long::longValue).toArray());
		tag.putLongArray("ambushedRuins", ambushedRuins.stream().mapToLong(Long::longValue).toArray());
		tag.putLongArray("castleGarrisons", castleGarrisons.stream().mapToLong(Long::longValue).toArray());
		tag.putInt("nextGateId", nextGateId);
		tag.putInt("nextInstance", nextInstance);
		tag.putBoolean("gatesEnabled", gatesEnabled);
		tag.putInt("gateIntervalMinutes", gateIntervalMinutes);
		tag.putInt("maxGates", maxGates);
		tag.putInt("gateBreakDays", gateBreakDays);
		tag.putLong("redMoonDay", redMoonDay);
		tag.putBoolean("endArenaDone", endArenaDone);
		tag.putString("wbUuid", wbUuid);
		tag.putString("wbOwner", wbOwner);
		tag.putInt("wbTier", wbTier);
		tag.putBoolean("wbThrone", wbThrone);
		tag.putBoolean("wbAwakened", wbAwakened);
		tag.putBoolean("wbUnbound", wbUnbound);
		tag.putBoolean("throneBuilt", throneBuilt);
		tag.putLong("redMoonRolled", redMoonRolled);
		tag.putBoolean("penaltyEnabled", penaltyEnabled);
		tag.putBoolean("rivalEnabled", rivalEnabled);
		tag.putBoolean("elitesEnabled", elitesEnabled);
		return tag;
	}

	public static AscendWorld load(CompoundTag tag, HolderLookup.Provider registries) {
		AscendWorld w = new AscendWorld();
		ListTag list = tag.getList("gates", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag t = list.getCompound(i);
			Gate g = new Gate();
			g.id = t.getInt("id");
			g.x = t.getDouble("x");
			g.y = t.getDouble("y");
			g.z = t.getDouble("z");
			g.rank = t.getInt("rank");
			g.tier = Math.max(1, t.getInt("tier"));
			g.red = t.getBoolean("red");
			g.opened = t.getLong("opened");
			g.warned = t.getBoolean("warned");
			g.keyed = t.getBoolean("keyed");
			g.infernal = t.getBoolean("infernal");
			w.gates.add(g);
		}
		loadThrones(tag.getList("thrones", Tag.TAG_COMPOUND), w.thrones);
		ListTag sites = tag.getList("lairSites", Tag.TAG_COMPOUND);
		for (int i = 0; i < sites.size(); i++) {
			CompoundTag c = sites.getCompound(i);
			Throne t = new Throne();
			ListTag one = new ListTag();
			one.add(c);
			loadThrones(one, new Throne[]{t});
			w.lairSites.put(c.getString("key"), t);
		}
		for (long id : tag.getLongArray("clearedColosseums")) w.clearedColosseums.add(id);
		for (long id : tag.getLongArray("ambushedCamps")) w.ambushedCamps.add(id);
		for (long id : tag.getLongArray("clearedTemples")) w.clearedTemples.add(id);
		for (long id : tag.getLongArray("castleGarrisons")) w.castleGarrisons.add(id);
		for (long id : tag.getLongArray("ambushedRuins")) w.ambushedRuins.add(id);

		w.nextGateId = Math.max(1, tag.getInt("nextGateId"));
		w.nextInstance = Math.max(1, tag.getInt("nextInstance"));
		if (tag.contains("gatesEnabled")) w.gatesEnabled = tag.getBoolean("gatesEnabled");
		if (tag.contains("gateIntervalMinutes")) w.gateIntervalMinutes = Math.max(1, tag.getInt("gateIntervalMinutes"));
		if (tag.contains("maxGates")) w.maxGates = tag.getInt("maxGates");
		if (tag.contains("gateBreakDays")) w.gateBreakDays = tag.getInt("gateBreakDays");
		if (tag.contains("redMoonDay")) w.redMoonDay = tag.getLong("redMoonDay");
		w.endArenaDone = tag.getBoolean("endArenaDone");
		w.wbUuid = tag.getString("wbUuid");
		w.wbOwner = tag.getString("wbOwner");
		w.wbTier = tag.getInt("wbTier");
		w.wbThrone = tag.getBoolean("wbThrone");
		w.wbAwakened = tag.getBoolean("wbAwakened");
		w.wbUnbound = tag.getBoolean("wbUnbound");
		w.throneBuilt = tag.getBoolean("throneBuilt");
		if (tag.contains("redMoonRolled")) w.redMoonRolled = tag.getLong("redMoonRolled");
		if (tag.contains("penaltyEnabled")) w.penaltyEnabled = tag.getBoolean("penaltyEnabled");
		if (tag.contains("rivalEnabled")) w.rivalEnabled = tag.getBoolean("rivalEnabled");
		if (tag.contains("elitesEnabled")) w.elitesEnabled = tag.getBoolean("elitesEnabled");
		return w;
	}
}

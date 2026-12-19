# Ascend backlog (parked, not scheduled)

## Done in 2.19
Purple biome everywhere, sky not matching the biome, only 2 biomes seen, Gate chest vanilla loot, mob sounds,
attack styles (one per normal mob; Seal and Gate bosses deepened), alert duration + chat copy + gate coordinates,
lair ladder, landing pads, broken Seal Stone.

## Still parked
- Structure chests are vanilla `minecraft:chest` (all 9 structures). User chose to keep them for now.
  Option later: custom biome chest block + renderer.
- Gate dungeon interiors (DungeonBuilder) are built from vanilla blocks by design (Overworld Gates). Revisit
  only if asked.
- The generated boss/move audio has not been listened to in-game. Tune it after the user's feedback.

## Overworld plan (done: 2.21 steps 1-4, 2.22 steps 5-8)
5. Red Moon nights + Gate Surges
6. Abandoned Hunter camps + System shrines
7. Wandering Hunter parties
8. Double Dungeon (Commandments statue temple)

## Next ideas
- (done in 2.23) Nether: Demon Castle, Infernal Gates. End: Shadow Ruins, Shadow Sanctum.
- Trophies for the Demon King and the Shadow Echo; Forge recipes using their items.
- Rogue hunter parties (hostile) at higher ranks.

## 2.24 cleared: themed chests, Gate interiors in mod blocks, trophies + forge items for 2.23 bosses, rogue hunters.
Still open:
- Generated mob/boss sounds: need in-game feedback before tuning.
- Gate dungeon *props* (skulls, cobwebs, barrels, candles) are still vanilla; only the building blocks changed.

## Next (from the polish list)
- Tutorial quests, Hunter's Guide screen, settings menu.
- Hit-stop on heavy hits; new passives/upgrades at Lv 40/60/80 per class.
- Restyled Overworld mobs, boss/area music, Ascend dungeon props, armour textures, more Abyss biome variety.
- National-Rank world-boss events, party system.

## 2.27 screen effects done (dodge/Perfect Dodge, crit, state glows, low-HP heartbeat, boss-kill slow motion, /ascend fx).
Watch in playtest:
- Edge-glow strength at Medium; heartbeat sound volume.
- Slow motion (tick rate) feel: Perfect Dodge 9 tps for ~0.45 s, boss kill 6 tps for ~1.1 s, then ease back.
- Possible later: a settings screen (key) instead of /ascend fx; optional hit-stop on heavy finishers only.

## Status after 2.32.1 (all four picked groups done: new-player help, class depth, world look and sound, endgame)
Known limits / possible next steps:
- Everything from 2.17 on is untested in-game; generated mob/boss sounds and all music need ear feedback.
- Parties and an active world boss are not saved across a server restart.
- (2.33) The world boss now has its own model, animations and presence effects.
- Crits have no freeze-frame on purpose (only finishers); Mana Shield / Shadow Guard can't stop a single huge blow.
- The Settings "Ascend music" switch covers boss/structure music only; calm Abyss/Domain tracks follow the Music slider.
- (2.33) Each Gate look has its own themed props (34). NBT structures (Abyss/Domain/Nether/End) keep their own decorations.

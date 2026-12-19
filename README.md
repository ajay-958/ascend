# Ascend 2.41: anime-style leveling for Minecraft 1.21.1 (Fabric)

You are chosen as a Player. Level up, climb from E-Rank to National Level, pick a class, clear Gates, survive the Penalty Zone, beat your rival, and forge gear from the depths of The Abyss.

Progression is tuned to be **fast and fun, not grindy**: roughly Lv 10 in your first hour and Lv 25 in an evening or two.

---

## What's new in 2.42: castle garrisons

- **Guards are already at their posts when you arrive.** The three Monarch arenas and every Demon Castle now have a standing garrison: sentinels holding the gates, archers on towers and walls, patrols walking the causeway, nave or bridges, and an elite captain.
- **Each guard holds its post.** It fights anyone who comes close, gives up if you drag it too far, and walks back to its post. Patrols loop their route.
- **Monarch arenas: beat the Warden first.** Each arena has a Warden: Warden of Cinders, Warden of the Frozen Court or Warden of the Sky Temple. While the Warden lives, the Monarch will not rise, and the bar tells you who to defeat. When it falls you get a System message, and the throne can wake. The garrison comes back with the Monarch after each kill.
- **Demon Castles: a Castle Warden.** Each castle gets its garrison once, the first time you come near. Gate sentinels and patrols are Legionnaires and Hell Knights, Hellfire Archers hold the open walls up high, and a Castle Warden waits mid-castle.
- **Demon arena stair fixed.** The stair up to the throne terrace in the Demon arena is no longer a dead end. This applies to newly built arenas; use a new world.

## What's new in 2.41: Monarch endgame zones, and fixes found by a real test server

### The three Monarch arenas are now huge landmarks (~160 blocks across)
- **Throne of Cinders** (Demon Wastes): a volcanic colosseum on a lava lake. Tiered stands, a 30-high outer wall with
  glowing arches, six 44-high brazier towers, a south gate shaped like a giant horned skull, a causeway lined with bone
  arches and demon statues, and a magma cliff behind the throne topped by a colossal bone throne about 75 high.
- **Ice Cathedral** (Frozen Kingdom): a cross-shaped cathedral. The fight is under a frostglass dome with a spire
  about 112 high. A nave lined with 10 frozen knight statues, flying buttresses, two 90-high front towers, rose
  windows, an ice organ and a statue of the queen. The 8 eclipse-crystal light columns for Absolute Zero are where
  they always were.
- **Sky Temple** (Celestial Highlands): a star-map floor under a halo and two great rings. A grand stairway up to a
  gold-domed temple, side temple islands linked by bridges, angel statues, golden trees, and falls of light pouring
  off the edges.
- The fight floor (radius 20) and every boss attack work exactly as before. Arenas build over a few seconds as you
  approach (within 140 blocks); expect a short stutter the first time. Older worlds rebuild their arenas once.

### Fixes (found by running the mod on a headless test server with a scripted test player)
- **Boss health was capped at 1024.** Minecraft limits max health to 1024, so every big boss was silently cut down
  (Kamish should have ~11,000, the Monarchs 2,600-3,000 and more at higher stars, S-Rank Gate bosses up to 1,700+).
  The cap is now 1,000,000, so **bosses have their real health now and last much longer.**
- **Monarch music:** the battle theme now starts the moment the Monarch rises (it used to wait for the first hit),
  and keeps playing for the whole fight, even while the boss flies.
- **A Monarch could vanish right after rising** if you arrived or logged in at the throne while the area was still
  loading (no boss, no music). It now waits until the area has loaded, and a lost fight restarts. Same guard for lair
  bosses.
- **Gates opened at the bottom of the world (y=-64)** when the spot wasn't loaded yet. Fixed.
- **Rift Crystal** was registered twice (the block and a decoration with the same id), so the Void Scar crystals,
  recipe and drops all turned into the small decoration. The block is back; the decoration is now **Rift Shard
  Cluster**.
- Monsters that were already in an area before you arrived now get level scaling too.
- Area music (Abyss, Domain, structures) no longer restarts again and again when you walk along a structure's edge.
- Ren no longer logs an "empty sound" warning.

## What's new in 2.40: balance, a new Domain sky, readable caves and tooltips

### Stats: diminishing returns, no hidden caps
Points still come 5 per level, but every stat now gives a little less per point the higher it goes. Your points turn
into "effective points": 50 -> 37.5, 100 -> 60, 150 -> 75, 300 -> 100. No point is ever wasted, and spreading pays
off. The Status window shows **"next point: N%"** next to each stat so you can see it.

| Stat | What it does (2.40) |
|---|---|
| Strength | +0.5 attack damage and +0.6 physical skill power per effective point |
| Agility | move speed slowly approaching +40% (70 AGI is about +28%; a Speed II potion is +40%), attack speed approaching +80% |
| Vitality | +2 max health per effective point (+1 per 2 levels as before) |
| Intelligence | mana, mana regen and magic power per effective point; cooldowns approaching -40% |
| Sense | crit chance approaching 60% (50 Sense ~39%, 100 ~49%), **and** +0.6% crit damage per effective point |

### Monsters keep up with your level
Every place is made for a level: Overworld 1, Nether 20, End 35, Abyss 40, Gates 60 (they already follow your rank up
to S), Monarchs' Domain 70. Once you're past that level, monsters and bosses there grow with you: HP x1 at the zone's
level, then +5% of the base curve per level (Overworld at Lv 30 x2, Lv 60 x3.5, Lv 100 x5.5; the Abyss at Lv 60 x1.4,
Lv 100 x2.2), and their hits about half as steeply. The world boss and Ren keep their own scaling. Your difficulty
choice applies on top.

### The Monarchs' Domain sky
Now nothing like the Abyss: a permanent eclipse. A black sun with a burning corona and slow light rays, the Monarchs'
**gold seal** (two rings with runes and six diamonds) turning around it, a horizon that glows like an endless sunset,
slow smoke clouds, fewer and dimmer stars, and cracks of light. Each biome tints it: Demon Wastes fire and ash,
Frozen Kingdom silver and pale blue, Celestial Highlands midnight and gold. The violet planets are gone.

### Readable ground
- **Neonite** (Neon Caverns) and **Abyssal Stone** redrawn: calm stone with soft edges and small crystal flecks
  instead of long streaks, with **4 random versions** per block (and random turning), so cave walls never line up
  into stripes.
- **Celestial Highlands**: Nebula Grass and Skyshard Stone are now midnight blue with gold and white star dust and
  short gold veins (no more purple bands), also with 4 random versions. Its fog and the Frozen Kingdom's are no longer
  purple either.

### Smaller fixes
- Abyss monsters are no longer renamed "Abyssal ___", so no nametag pops up when you look at them.
- Tooltips: material descriptions are wrapped into short lines, and show what the item is for; **hold Shift** to see
  where it drops. Weapon lore, set bonuses and accessory text are wrapped too.

## 2.39.3: sounds and music actually load now
- **Big fix:** one entry in `sounds.json` (Ren's idle sound) had volume 0, which Minecraft rejects, and that made it
  throw away the **whole** file. So every Ascend sound and all the music were silent. Fixed; every entry is now
  checked to be valid and every sound file exists.

## 2.39.2: build fix
- Fixed `LairBossAnims.java: error: code too large`. The boss animation table grew past Java's 64 KB limit for one
  class's static setup when the world boss's two forms were added, so it's now split into holder classes
  (the generator does this automatically from now on).

## What's new in 2.39: difficulty, and System-style inventory screens

### Difficulty (per player)
When you first join, the System asks you to pick a difficulty. **Every player picks their own**, so friends on one
world can play at different levels.

| | Easy | Normal | Hard | Monarch |
|---|---|---|---|---|
| Monster / boss HP | 0.7x | 1x | 1.5x | 2.2x |
| Damage monsters deal to you | 0.6x | 1x | 1.4x | 1.9x |
| Gold and XP from kills | 0.8x | 1x | 1.3x | 1.7x |
| Extra | keep your items and XP when you die | the intended balance | Elites 1.4x as often, Red Gates 1.5x | Elites 1.8x, Red Gates 2x, bosses 15% faster and harder to knock back |

- **Who follows whose difficulty:** a monster's health is set when it spawns, from the nearest player (within 96
  blocks). Inside a Gate, if that player is in a party, the **party leader's** difficulty is used. The damage a monster
  deals is always scaled to the player it hits, so in a mixed group each player takes their own amount.
- **Hardcore** (first pick only): Monarch with one life. If you die, your System resets (level, class, stats, gold,
  quests); achievements are kept and the server is told. It can't be turned off.
- **Changing it:** Settings > Difficulty > Change..., **once per in-game day**. Monsters already alive keep the health
  they spawned with.
- **Minecraft's own difficulty is set to Normal and locked** (2.39.1), whatever was picked when the world was
  created, so it doesn't stack with Ascend's (Minecraft Hard x Monarch would be about 2.85x damage) and Peaceful
  can't empty the Gates. The lock is saved with the world. Vanilla Hardcore worlds stay on Hard, because Minecraft
  forces that.

### System-style inventory, chests, workstations and hotbar
- Minecraft's inventory, chests, barrels, shulker boxes, ender chest, hoppers, dispensers/droppers, crafter, crafting
  table, furnace/smoker/blast furnace, anvil, enchanting table, brewing stand, smithing table, grindstone, loom,
  stonecutter, cartography table, beacon, villager trading, horse inventory and the creative inventory are recoloured
  to dark System glass with blue edges. Arrows, flames and icons keep their colours.
- Their dark-grey labels ("Inventory", "Chest", enchanting text) are drawn light so they stay readable.
- The hotbar is dark glass with a blue frame, and the selected slot glows.
- These are texture overrides, so a resource pack that changes the same screens will win over them.

## 2.38.1: skip the tutorial from the tracker
- The tutorial tracker now says **"Hold K to skip tutorial"**. Hold K for 1.5 s (a red fill shows progress) and the
  whole tutorial is skipped. Holding is needed so a stray tap can't skip it. You can restart it in Settings, which
  still has its own Skip button. The key can be changed in Controls ("Skip Tutorial (hold)").

## 2.38: every bar matches the HP bar
- All bars now share one style: HP, MP, XP, Burst, party health, the tutorial tracker, the bars in the System windows,
  and **boss bars** (ours, plus the Wither and Ender Dragon). They all have a dark cut-corner backing with a hairline
  frame in the place's colour, a dark track, a glossy fill with a bright end cap, and short tick marks along the bottom.
  Only the size and fill colour differ.
- Boss bars and party health bars also get the **white damage trail** that drains after a hit. Boss bars keep their
  notches (6/10/12/20) as tick marks.
- The MP bar in the Tab info panel is 1 px thinner so its frame doesn't touch the XP bar's.
- (Vanilla's green level bar and the hunger row are unchanged.)

## 2.37.1: a new HP bar
- **Look:** cut-corner frame with a glossy red fill, a bright end cap and small 10% ticks. The frame takes the colour of
  the place you're in (blue in the Overworld, orange in the Nether, teal in the Abyss...). HP itself always stays red.
- **Damage trail:** when you're hit, the part you lost turns white, waits a moment, then drains away. The frame flashes
  white on the hit.
- **Healing:** the part being refilled glows green and a shimmer sweeps across the bar.
- **Low HP (under 25%):** the bar and frame pulse red with a heartbeat instead of blinking.
- **Awakened:** a breathing aura in your class colour around the bar, sparks drifting up and a sheen sliding along it.
- The HUD's info, party and tutorial panels also take the place's colour for their frame.

## What's new in 2.37: premium System windows that change with where you are
Every System window (Status, Achievements, Guide, Settings, Shadow Army, class select) got a quieter, more premium look,
and its style now follows the place you're in. The layout never changes, so it still feels like one System.

| Where | Theme | Look | Animated backdrop |
|---|---|---|---|
| Overworld | System | clean blue, dotted corner nodes | none |
| Nether | Ember | orange and gold, flame corners | embers rising, a slow heat glow at the bottom |
| The End | Void | violet, star corners | twinkling stars, a shooting star now and then |
| The Abyss | Deep Tide | teal, wave corners | slow light bands and rising bubbles |
| Monarchs' Domain | Shadow | violet with gold trim, crown corners | drifting smoke, gold motes |
| Gate dungeon | Gate | the gate's rank colour (Red Gate red), rune-ring corners | none |
| Rift Throne | Calamity | black-red, cracked corners | cracks that pulse like a heartbeat, falling ash and sparks |
| Overworld during a Red Moon (and penalty zones) | Red Moon | blood red, crescent corners | red pulse from the edges, falling ash |

- **New frame:** cut corners, a soft outer glow, a double hairline border, fine grain instead of heavy scanlines,
  trim diamonds on the top and bottom edge, and the place's emblem next to "SYSTEM".
- **Open/close animation:** a window unfolds from a bright scan line in about 0.2 s and folds shut when you close it.
  Bars fill up from empty when a window opens.
- **Smoother interactions:** the tab underline slides to the tab you pick, hover glows fade in and out.
- The Shadow Army window now uses the System style too (its old buttons could be drawn over by the window).
- The animated backdrops follow **Settings > Screen effects**: Off turns them off, Low shows fewer particles.
  The HUD keeps the classic blue look.

## 2.36.1: a better Achievements window
- Redone in the same System style as the Status window: **category tabs along the top** (All, Progress, Combat, Gates,
  Bosses, World, Gear), a summary strip (big %, a progress bar, and a **medal per rarity** with your count - click one
  to show only that rarity), and a **two-column grid of cards**.
- Every achievement has a **hexagonal medal**: a frame in its rarity's colour (more gems and light wings the rarer it
  is) with its category's emblem (rising bars, crossed swords, a portal, a horned skull, a compass, a crowned shield),
  or a lock while it's locked. Unlocked cards glow in their colour with System corner brackets; Legendary and Mythic
  medals shimmer. Hover a card for its reward. The unlock pop-up uses the same medal.

## What's new in 2.36: Achievements (press O)

- **74 achievements** in six categories (Progress, Combat, Gates, Bosses, World, Class & Gear) and six rarities:
  Common (8), Uncommon (15), Rare (17), Epic (22), Legendary (8), Mythic (4).
- **Achievements window (O)**: your total and %, a count per rarity, categories on the left with their counts, and
  the list with a rarity-coloured badge (Legendary and Mythic badges shine), what to do and a progress bar.
  Filter All / Unlocked / Locked; scroll with the mouse wheel.
- **Unlock pop-up**: a toast slides in at the top right in the rarity's colour with a flash and a sound (a fanfare
  for Epic and up). Each unlock pays Gold and XP by rarity (Common 50 Gold ... Mythic 8,000 Gold). Legendary and
  Mythic unlocks are announced to everyone on the server.
- New counters behind them: crits landed, Perfect Dodges, skills used, Elites and Gate-touched monsters defeated,
  Awakenings and finishers. Things you've already done count straight away (so a world you continue may pop a few at once).

| Rarity | Category | Achievement | How |
|---|---|---|---|
| Common | Progress | **Chosen by the System** | Reach Level 2 |
| Common | Progress | **D-Rank Hunter** | Reach Level 8 |
| Uncommon | Progress | **C-Rank Hunter** | Reach Level 15 |
| Uncommon | Progress | **B-Rank Hunter** | Reach Level 25 |
| Rare | Progress | **A-Rank Hunter** | Reach Level 40 |
| Epic | Progress | **S-Rank Hunter** | Reach Level 60 |
| Legendary | Progress | **National Level** | Reach Level 80 |
| Mythic | Progress | **Beyond the Limit** | Reach Level 100 |
| Common | Progress | **System Graduate** | Finish the System Tutorial |
| Common | Progress | **Training to Become Strong** | Complete a Daily Quest |
| Rare | Progress | **Discipline** | Complete 10 Daily Quests |
| Epic | Progress | **Iron Will** | Complete 30 Daily Quests |
| Uncommon | Progress | **It Can't Be Helped** | Survive the Penalty Zone |
| Rare | Progress | **Gold Rush** | Hold 10,000 Gold |
| Epic | Progress | **Hunter Tycoon** | Hold 100,000 Gold |
| Uncommon | Progress | **Many Names** | Earn 5 titles |
| Epic | Progress | **Legend in the Making** | Earn 15 titles |
| Legendary | Progress | **The Final Quest** | Unlock the Final Quest's reward: the way to the Rift Throne |
| Common | Combat | **Monster Hunter** | Defeat 100 monsters |
| Uncommon | Combat | **Monster Slayer** | Defeat 1,000 monsters |
| Rare | Combat | **Army of One** | Defeat 5,000 monsters |
| Epic | Combat | **Calamity Walking** | Defeat 20,000 monsters |
| Uncommon | Combat | **Chain Reaction** | Reach a 10-kill combo |
| Rare | Combat | **Unstoppable** | Reach a 25-kill combo |
| Epic | Combat | **Massacre** | Reach a 50-kill combo |
| Uncommon | Combat | **Precision** | Land 100 critical hits |
| Rare | Combat | **Weak Point** | Land 1,000 critical hits |
| Uncommon | Combat | **Untouchable** | Pull off a Perfect Dodge |
| Rare | Combat | **Dancing on the Edge** | Pull off 50 Perfect Dodges |
| Epic | Combat | **Ghost** | Pull off 250 Perfect Dodges |
| Common | Combat | **Skilled** | Use skills 100 times |
| Rare | Combat | **Mana Overflowing** | Use skills 1,000 times |
| Uncommon | Combat | **Elite Hunter** | Defeat 25 Elite monsters |
| Epic | Combat | **Bane of Elites** | Defeat 250 Elite monsters |
| Uncommon | Combat | **Rift Cleaner** | Defeat 50 Gate-touched monsters |
| Rare | Combat | **Awakening** | Awaken for the first time |
| Epic | Combat | **Final Form** | Land 10 Awakening finishers |
| Uncommon | Combat | **Flash** | Use Overdrive 50 times |
| Common | Gates | **Gatebreaker** | Clear a Gate |
| Uncommon | Gates | **Raid Regular** | Clear 10 Gates |
| Rare | Gates | **Gate Hunter** | Clear 50 Gates |
| Epic | Gates | **The Gate Closer** | Clear 200 Gates |
| Rare | Gates | **Red Gate Survivor** | Clear a Red Gate |
| Epic | Gates | **Frozen Hell Veteran** | Clear 10 Red Gates |
| Epic | Gates | **S-Rank Raid** | Clear an S-Rank Gate |
| Legendary | Gates | **Beyond S-Rank** | Clear a ★5 S-Rank Gate |
| Uncommon | Bosses | **Rivalry** | Beat Ren Kurogane once |
| Epic | Bosses | **No Longer a Rival** | Beat Ren Kurogane all four times |
| Epic | Bosses | **Dragon Slayer** | Slay the Ender Dragon |
| Epic | Bosses | **Regicide** | Defeat the Demon King |
| Epic | Bosses | **Heir of Shadows** | Defeat the Shadow Echo |
| Rare | Bosses | **Lair Delver** | Defeat an Abyss lair boss |
| Legendary | Bosses | **Ruler of the Abyss** | Defeat all five Abyss lair bosses |
| Rare | Bosses | **Guardian Breaker** | Defeat a Domain guardian |
| Legendary | Bosses | **Wardens Fallen** | Defeat all three Domain guardians |
| Epic | Bosses | **Monarch Slayer** | Slay a Monarch |
| Legendary | Bosses | **King of Monarchs** | Slay all three Monarchs |
| Mythic | Bosses | **Above the Monarchs** | Slay a ★5 Monarch |
| Epic | Bosses | **Commandments Obeyed** | Survive the Double Dungeon |
| Legendary | Bosses | **Calamity Breaker** | Defeat Kamish |
| Mythic | Bosses | **Conqueror of the Rift Throne** | Defeat Kamish on the Rift Throne |
| Mythic | Bosses | **The Calamity Ends Here** | Face Kamish's third return (Tier 4) |
| Uncommon | World | **Into the Abyss** | Enter The Abyss |
| Rare | World | **Realm Walker** | Enter the Monarchs' Domain |
| Rare | World | **Under the Red Moon** | Survive a Red Moon night |
| Epic | World | **Blood Moon Veteran** | Survive 5 Red Moon nights |
| Rare | World | **Hunter Hunter** | Wipe out a rogue hunter party |
| Epic | World | **Bane of Rogues** | Wipe out 3 rogue hunter parties |
| Common | Class & Gear | **A New Job** | Choose your class |
| Rare | Class & Gear | **A Small Army** | Command 10 shadow soldiers |
| Epic | Class & Gear | **Army of the Dead** | Command 30 shadow soldiers |
| Uncommon | Class & Gear | **Suited Up** | Wear a full Ascend armour set |
| Legendary | Class & Gear | **Monarch's Regalia** | Wear the full Monarch armour set |
| Epic | Class & Gear | **Peak Human** | Have 500 stat points spent |

Untested in-game: everything in this section.

---

## What's new in 2.35: the Final Quest and the Rift Throne

Kamish no longer drops into the Overworld at random. You earn the fight.

**The Final Quest: "The Rift Calamity"** (Status > Quest > **Final Quest**, a checklist with progress)
- Clear an S-Rank Gate, clear a Red Gate, slay all three Monarchs, the Ender Dragon, the Demon King, the Shadow Echo,
  all five Abyss lair bosses and all three Domain guardians.
- When the last one falls: a "FINAL QUEST" title and the **Calamity Key**. There is **no time limit**: right-click the
  key whenever you are ready and a **Calamity Gate** opens nearby (like the Abyss/Monarch keys).

**The Rift Throne** (a new realm)
- A broken floating arena in a void of rift light: a ringed sigil floor with eight crying-obsidian spokes, broken
  pillars crowned with rift crystals, debris drifting all around, a black horned throne on a three-step dais at the
  north end, and an exit portal at the south end.
- Walk toward the throne and **Kamish rises** (cinematic bars and title). It scales with the hunters fighting it.
- Leave any time through the exit portal or the key. A fatal blow on the Throne **pulls you out instead of killing
  you** (you keep your items). Fall off the edge and the rift throws you back on. If everyone leaves for a minute,
  Kamish returns to its seat fully healed. After a win the throne stays empty for 2 minutes; you can re-fight after.

**The Calamity cycle** (after you conquer the Throne)
- "FINAL QUEST COMPLETE - Conqueror of the Rift Throne". From then on, **every 5 levels** Kamish tears back into the
  Overworld 60-100 blocks from you, **one tier stronger each time**: +40% health, +20% damage and more armour per tier,
  and bigger rewards (+50% XP and Gold and +1 stat point per tier). The boss bar shows the tier.
- It **hunts you**: if you get more than 70 blocks away, every 45 s it rift-steps to 30-45 blocks from you.
- It is **saved with the world**: quit and log back in and it is still there, at the same health and form.
- To escape it (not enough gear yet), **leave the Overworld** (Abyss, Domain, Nether, End or a Gate). It waits.
  If it's already out when your next return is due, that return waits until this one is dealt with.
- The Final Quest page shows your next return level and tier.

**Removed:** the random world boss spawns from 2.32.

Untested in-game: everything in this section. Ops can still test with `/ascend worldboss start` (spawns the next tier
near you in the Overworld) and `/ascend worldboss where`.

---

## What's new in 2.34: Kamish becomes a real raid boss

**Two forms, three phases**
- **Form 1 - the Rift Calamity** (100% to 55%).
- **Awakening** at 55%: about 3.5 s of cinematic (bars, "AWAKENING - Kamish, the Calamity Unbound"), it rises in a storm
  of rift light and is untouchable, everyone near it is thrown back, then it lands in its **second body**: huge rift
  wings, burning blade-claws, a bigger blazing halo, rift fire pouring off its shoulders. +30% damage, purple boss bar.
- **The rift collapses** at 20%: a pulsing magenta aura, faster movement and an attack every 3 seconds.

**Its own moves, each with its own animation and warning**
- Form 1: **Rift Slam** (fists land with the hit), **Rift Meteors**, **Claw Rend** (a glowing line to one hunter,
  then a lunging double rake down it), **Shard Barrage** (the halo shards fly out of its back at everyone),
  **Rift Eruption** (claws into the ground, four rings of rift fire burst outward one after another - jump or dash
  through), **Tail Sweep** (a full turn that throws you away), **Rift Hounds** (max 8 alive).
- Awakened: **Rift Breath** (head back, then a beam from its jaw sweeps across your side and sets you alight),
  **Sky Crash** (it takes off on its wings and comes down on a hunter), **Calamity Pull**, **Wing Tempest** (a
  bigger, harder sweep), **Shard Storm** (twice the shards), plus the stronger slam, rend and eruption.
- Collapse: **Rift Collapse** - three rings race outward across the whole field. Dash through them (a Perfect Dodge
  works).

**Its own music**
- Two new tracks written for it, both built on one leitmotif: **"Calamity"** (slow and heavy: tolling bells, low
  brass, taiko, choir, building over two minutes) and **"Calamity Unbound"** for the awakened form (double-time
  drums, distorted bass, choir chants and the motif at full speed). It switches with the transformation, and starts
  as soon as you're within 72 blocks of it.

Untested in-game: everything in this section.

---

## What's new in 2.33: Kamish gets its own body, and every Gate gets its own props

**Kamish, the Rift Calamity (world boss) - its own model and style**
- A new body instead of the borrowed Rift Herald: a towering rift titan with a cracked obsidian hide that bleeds
  magenta rift light, a bone skull-mask with burning eyes and a fanged jaw, two pairs of swept horns, a crown of
  floating rift shards, an open ribcage around a glowing rift core, crystal spikes bursting from the shoulders,
  long arms with huge claws, a halo of broken shards behind its back and a heavy spiked tail. About 7 blocks tall.
- Its own animations: a breathing idle with the halo and crown drifting, a heavy walk, claw swipes, **Rift Slam**
  (both fists come down exactly when the hit lands), a sky roar for **Rift Meteors** (jaw open, halo flaring), a
  summoning pose where the core spins for **Rift Hounds**, and **Calamity Pull** (arms flung wide, claws dragging,
  then clenched as the blast goes off).
- Its presence: a magenta rift light shoots into the sky above it (follow it from far away), the core flares, and
  three shards orbit it. Where it lands it leaves a big crater of Gate Scar Stone with Mana Ore.

**34 themed dungeon props: every Gate look has its own set**
- Goblin Den: Goblin Totem, Loot Sacks, Cook Pot (lit), Bone Rack.
- Spider Nest: glowing Egg Cluster, Silk Cocoon, Webbed Bones.
- Undead Crypt: Coffin, Tombstone, Candelabra with blue flames, Ash Urn.
- Orc Fortress: Weapon Rack, War Drum, Spiked Barricade, Meat Rack.
- Demon Castle: Hell Brazier, Chained Cage (with a prisoner's skull), Horned Demon Skull, Demon Rune Altar.
- Dragon's Lair: Pile of Gold, Dragon Egg Nest, Treasure Heap, Dragonbone Spike.
- Frozen Hell (Red Gates): Ice Crystal Cluster, Frozen Hunter (someone trapped in ice), Snow Drift.
- The five Abyss Gate looks: Rift Crystal, Mana Geode, Glowcap Cluster, Broken Relic Statue, Aurora Lamp (each look
  mixes them differently; they used to get the Frozen Hell snow props by mistake).
- Temple of Trials: Offering Bowl (lit), Broken Pillar. Penalty Zone: Sun-bleached Bones.
- The 2.30 props (bone pile, crate, urn, mana candles, mana web) still fill in. Rooms pick from their look's set,
  placed at random angles. All props are in the Ascend creative tab, so you can decorate with them too.

Untested in-game: everything in this section.

---

## 2.32.1 fixes
- The world boss could vanish the moment it spawned (the leftover-cleanup check ran before it was registered). Fixed.
- The world boss can no longer roll as an Elite or get the Red Moon buff on top of its own stats.

---

## What's new in 2.32: more music, parties and world bosses

**A theme for every kind of boss** (15 new battle tracks, on top of 2.31's)
- Each Monarch has its own: **Azgaroth** (organ, choir and taiko, phrygian), **Sylvara** (icy strings, bells and a
  march), **Aurelion** (heroic brass and choir).
- Each Abyss lair boss: **Prismara** (crystal bells and arps), **Aurorax** (harp, strings and taiko), **Mycelord Vorr**
  (bouncy plucks), **Nyxeris** (dark and off-balance), **Lumara** (neon synth).
- Each Domain guardian: **Infernal Champion**, **Frozen Regent**, **Star Oracle**.
- **Red Gates** (frantic), **Seal bosses**, your **rival Ren** (a fast duel) and the new **world boss**.
- The 2.31 themes still play for the Demon King, the Shadow Echo, the Ender Dragon and ordinary Gate bosses.

**Calm background music in The Abyss and the Domain**
- 4 calm tracks for The Abyss (soft piano, harp and crystal bells) and 4 for the Monarchs' Domain (piano, choir and
  strings). They play at random with 3-8 minute gaps, the way Minecraft's own music does, and follow the Music volume
  slider. Battle and structure music still take over when they should.

**Parties** (up to 4 hunters)
- `/ascend party invite <name>`, then they click **[Accept]**. Also `leave`, `kick <name>`, `list`.
- No friendly fire (melee or arrows). When a member kills a monster, everyone in the party within 48 blocks also gets
  60% of its XP and Gold (the killer loses nothing). Members' health, level and distance show on the left of the
  screen. Parties last until the server restarts.

**World boss: Kamish, the Rift Calamity** (National-rank event)
- Once someone is Lv 60+, about every 3 in-game days it tears into the Overworld 250-400 blocks from the strongest
  hunter. Everyone gets the coordinates; `/ascend worldboss where` repeats them. A red boss bar shows within 128 blocks.
- A giant version of the Rift Herald with about 8,000 health that grows by 45% for each extra hunter fighting it.
  Attacks (with glowing warning circles): **Rift Slam**, **Rift Meteors** under every hunter, **Rift Hounds**, and
  below half health **Calamity Pull** followed by a blast. It attacks faster below 25%.
- Everyone who dealt at least 1% of its health: 25,000 XP, 15,000 Gold, +5 stat points, 3 Essence, 2 Prismatic Cores,
  Lairforged gear and a chance at Monarch gear (better for top damage), and the **Calamity Breaker** title (+4 to every
  stat). It leaves after 20 minutes if nobody comes.
- Ops can test it with `/ascend worldboss start`.
- The guide has a new "Parties & World Bosses" chapter.

Untested in-game: everything in this section. Notes: the calm tracks use the Music volume slider (the Settings
"Ascend music" switch only covers boss and structure music); the world boss is not saved across a server restart.

---

## What's new in 2.31: music for fights and special places, more Abyss biomes

**Music** (made with a synthesizer, so it sounds more like game music than an orchestra)
- It does **not** play everywhere: in the open world you keep vanilla Minecraft's music. Ascend music only plays in
  boss fights, inside Gates and in the special structures, and vanilla music waits while it plays.
- **Battle themes that match the fight** (start when a boss hits you or you hit it, and end about 12 s after the
  fight stops or when the boss dies):
  - Gate, lair, guardian and hidden bosses, the rival: a driving D-minor battle theme (150 bpm).
  - The Monarchs: an epic theme with choir, taiko drums and brass.
  - The Demon King and Infernal Gate bosses: fast and heavy, with a distorted bass riff and choir hits.
  - The Shadow Echo: dark bells, a cold pulse and choir.
  - The Ender Dragon: fanfares and timpani.
- **Area themes** (quieter, in the background): inside a Gate (tense drone and a slow heartbeat), Abyss structures
  (crystal bells), Domain structures (ominous choir), the Double Dungeon (an organ that feels wrong), the Demon Castle
  (war drums) and the Shadow Sanctum/Ruins (void pads). Camps and shrines stay quiet.
- Tracks loop and fade between each other. They follow Minecraft's **Music** volume slider, and there is an
  "Ascend music" switch in Settings.

**More Abyss biomes**
- Each Abyss land now has a rarer variant in parts of it:
  - **Prism Shardlands** (in the Crystal Expanse): open fields of crystal spires, eclipse crystals and floating shards.
  - **Rift Glacier** (in the Aurora Tundra): glacier spires, frost thorns, rift pools and void tendrils, blue-violet fog.
  - **Glowcap Grove** (in the Neon Fungal Forest): giant cyan mushrooms, glowing crystals, thick green fog and spores.
  - **Bone Hollows** (in the Void Scar): giant ribcages, ruined giants and charred trees in ash.
- They use their parent's monsters, materials, lairs and sky, with their own features, fog, water, plant colours and
  particles. Existing worlds only get them in new chunks (you make a new world each update anyway).

Untested in-game: everything in this section.

---

## What's new in 2.30: a new look for the Overworld monsters, armour and dungeons

**Overworld monsters restyled** (same shapes as vanilla, new skins in the mod)
- Zombies: grey-green ghouls in torn dark clothes with **glowing red eyes**. Husks: sand-wrapped mummies with amber
  eyes. Drowned: sea-rotted with barnacles and cyan eyes.
- Skeletons: ash-grey bones with a strap and belt, cracked skull, red eyes. Strays: frosted blue bones, icy eyes.
- Creepers: dark moss with glowing green mana flecks and a crack running down the body, about to burst.
- Spiders: black-violet chitin with a red rune on the back and red eyes. Cave spiders: dark teal with a glowing blue rune.
- The eyes glow in the dark (like vanilla spider eyes).

**Gate-touched monsters**
- At night about **1 in 4** of those monsters spawns touched by Gate mana: **pulsing blue cracks** all over the body,
  +60% health, +20% damage, **x1.5 XP and Gold**, and a 35% chance to drop 1-2 Mana Shards. Look at one to see
  its name ("Gate-touched Zombie").

**Armour**
- All five Ascend armour sets (Hunter, Riftborn, Abyssal, Lairforged, Monarch) were repainted: bevelled plates,
  pauldrons and bracers, belts, trims, a gem or runes per set, open-face helmets (your face shows), a crown on the
  Monarch helm and a royal cape panel on the Monarch chestplate.

**Gate dungeon props**
- Five new Ascend props replace the vanilla clutter inside Gates: **Bone Pile** (instead of skulls), **Hunter
  Supply Crate** (barrels), **Relic Urn** (decorated pots), **Mana Candles** with blue flames (candles) and **Mana
  Web** (cobwebs; slows you like a cobweb). Piles, urns and candles are placed at random angles. All are in the
  Ascend creative tab.

Untested in-game: everything in this section. Note: the monster skins are in the mod itself, so a resource pack
that changes those monsters can override them.

---

## What's new in 2.29: class passives at Lv 40 / 60 / 80

Every class gets three new passives, one at **A-Rank (Lv 40)**, **S-Rank (Lv 60)** and **National Level (Lv 80)**.
They change how the class plays more than they add numbers. See them in **Status > Skills > Passives**; the System
announces each one when you reach its level.

| Class | Lv 40 | Lv 60 | Lv 80 |
|---|---|---|---|
| Blade Master | **Sword Intent**: every 4th melee hit on the same enemy releases a free slash (+60%) | **Unbroken Edge**: kills cut Z/X cooldowns by 1.5 s and give 4 MP | **Sword Saint**: crits deal +100% instead of +50% and cleave enemies within 3 blocks for 40% |
| Archmage | **Spell Echo**: 20% chance Flame Lance / Chain Lightning casts again for free | **Mana Shield**: with over 20% MP, 30% of damage taken is paid with MP (2 MP each) | **Arcane Mastery**: skills +25% damage, class cooldowns 20% shorter |
| Assassin | **Shadow Rush**: kills give Speed II for 3 s and reset the dash | **Bleed**: crits make the enemy bleed for 3 s (4% max health a second, capped so bosses don't melt) | **Death's Shadow**: once a minute a killing blow misses and you vanish into Stealth |
| Shadow Sovereign | **Monarch's Command**: shadows deal +25% | **Shadow Guard**: 25% of damage you take goes to your nearest shadow | **Sovereign**: +2% damage per summoned shadow (max +40%) |

Notes: Mana Shield and Shadow Guard give back part of a hit as health right after it lands, so they don't save you
from a single blow bigger than your health. Bleed and the Sword Saint cleave can't crit or chain.

**Hit-stop on finishers**
- The big hit of each Awakening finisher (Heaven Splitter: Final Form, Meteor Storm, Phantom Requiem, Army of the
  Monarch) now freezes time for a split second. It follows the same rules as the 2.27 slow motion (nobody far away
  is slowed, the Slow motion setting turns it off), and a boss kill's longer slow motion takes over from it.

Untested in-game: everything in this section.

---

## What's new in 2.28: help for new Players

**System Tutorial**
- A short chain of 11 steps shown in a small box on the right of the screen, each with a hint that uses your own
  key bindings: open the Status window, read the Guide, defeat 5 monsters, spend stat points, dodge (Left Alt),
  use Overdrive (explains mana), enter a Gate (the System gives you a free Gate Compass for this step), clear it,
  change your Job, use your class skill, visit the Hunter Association.
- Every step pays a little Gold and XP; finishing gives **+5 stat points** and the **System Graduate** title
  (+1 to every stat). Steps you've already done tick off by themselves.
- Skip or restart it in Settings.

**Hunter's Guide (H)**
- A System-style book with 14 chapters: getting started, stats and ranks, **mana and skills** (what MP is, which
  key does what, how to refill it), dodging and Perfect Dodge, classes, the Daily Quest, Gates, the Hunter
  Association, Overworld events, gear and Gold, The Abyss, the Domain, the Nether and End, and settings.
  Scroll with the mouse wheel. Also opens from a "Guide" button on the Status window.

**Settings screen**
- From the Status window ("Settings" at its top right) or the Guide. Saved with your character.
- Screen effects (Off / Low / Medium / High), heartbeat sound, camera shake, slow motion, the tutorial tracker and the
  skill bar can each be turned on or off. Skip or restart the tutorial.
- Slow motion only happens if nobody nearby has turned it off.

Untested in-game: everything in this section.

---

## What's new in 2.27: screen effects

Coloured screen effects for the big moments, kept to the **edges of the screen** so the middle (and the fight)
stays clear. Default strength is Medium; change it any time with `/ascend fx off | low | medium | high`
(saved per player). `off` turns off every flash, glow and slow motion, including the older impact frames (cinematic bars still show).

**Dodge and Perfect Dodge (Left Alt)**
- Every dash: a quick cool-white rim and wind streaks at the sides.
- **Perfect Dodge**: if an attack would have hit you during the dash's invincibility, the screen goes cool blue,
  "PERFECT DODGE" pops up, the dash's mana is refunded and your **next hit within 3 s is a guaranteed crit**.
  Time slows for about half a second (see "Slow motion" below). Once per dash.

**Crits**
- A short burst at the edges in your class colour, a light camera jolt and a small "CRITICAL" by the crosshair.
  Multi-hit skills give one flash, not a strobe.

**State glows**
- Soft pulsing edges while a power is active: red for Limit Break, your class colour while Awakened, violet in
  Sovereign's Domain, dark for Stealth, light blue for Overdrive.
- Under 25% health: red edges that beat like a heart (faster under 10%) with a quiet heartbeat sound
  (Medium and High only). Not in Creative.

**Boss kills**
- A white flash, cinematic bars and about a second of slow motion when any boss dies (Gate, Seal, lair, guardian,
  Monarch, Demon King, Shadow Echo, Ender Dragon, Wither, rival) for everyone within 64 blocks.

**Slow motion**
- Real slow motion, using the game's own tick rate (the same thing `/tick rate` uses), so it is smooth.
- It only happens when nobody else is affected: every player on the server must be within 80 blocks of the moment,
  and none of them may have effects off. In multiplayer, players far apart never get slowed. It never overrides a
  `/tick` rate you set yourself, and it always returns to normal (also on server stop).
- Perfect Dodge slow motion can trigger at most once every 4 seconds.

**Fixes**
- The skill bar was drawn twice (an older bar under the 2.25 one). Only the 2.25 bar is left; it now also
  glows gold while Overdrive, Stealth or Domain is running.
- Cinematic bars no longer flicker when a second letterbox starts while bars are already up.
- The mod's version number is now 2.27.0, so the jar is `ascend-2.27.0.jar` (it had stayed at 2.20.0).

Not done on purpose: a freeze-frame (hit-stop) on every crit. Crits are frequent, and pausing the game on each one
made fights feel sticky, so crits use the camera jolt instead. Real slow motion is kept for Perfect Dodge and boss
kills.

Untested in-game: everything in this section.

---

## What's new in 2.26: boss effects and timing

**Glowing boss effects everywhere**
- Every boss and monster attack that used dust/flame/spark circles and lines now draws the new glowing shapes:
  crisp light circles, beams, zig-zag lightning, and explosions with a real flash and shockwave. (This covers the
  Gate bosses, Seal bosses, Abyss lair bosses, Domain guardians, the Monarchs, the Demon King, the Shadow Echo,
  the Ender Dragon, the Double Dungeon and the monster attack styles.)
- Big moments were redone by hand: fire geysers, falling stars and Supernova (Star Oracle), Meteor Rain falling
  meteors, icicles and ice pillars (Sylvara), judgement light columns (Aurelion), eruptions, crystal spikes, the
  final-form burst of the Monarchs, and the Double Dungeon God's gaze (a red beam) and strikes (a red pillar).
- Boss melee hits now show a slash through you and an impact flash.

**Telegraphs that stay until the hit**
- A boss's warning circle now glows and pulses for the whole wind-up and disappears as the hit lands (it used to
  vanish half a second in). Move out of the glowing circle.

**Hits land with the animation**
- Slams, cleaves and stabs used to hit 1-3 ticks before the weapon came down. They now land on the clip's
  impact frame (Gate bosses, Seal bosses, lair bosses, guardians, Monarchs, Shadow Echo).

Untested in-game: everything in this section.

---

## What's new in 2.25: skill bar, dodge dash, shadow army, new skill effects

**New skill effects**
- Skills no longer look like fireworks on the ground. They now draw real glowing shapes: crescent sword slashes that
  sweep through the cut, shockwave rings, impact flashes, light beams, zig-zag lightning, fireballs that fly to the
  target, a meteor that falls from the sky, speed lines and light pillars.
- Every class skill, Overdrive, Ruler's Authority and all the Awakening finishers were redone with them. Hits flash
  where they land.
- The Demon King, Shadow Echo and Ender Dragon now show glowing warning circles before their area attacks.

**Skill bar**
- Five slots to the right of your hotbar (above it on narrow screens): Z, X, C, R, B with icons, a cooldown sweep
  and seconds left, MP cost (red if you can't afford it), the Ultimate gauge (gold frame when ready), and a lock
  with the unlock level for skills you don't have yet.

**Dodge dash (Left Alt, every class)**
- Dash the way you're moving (forward if standing still): 5 MP, 1.5 s cooldown, a moment of invincibility and no
  fall damage. Agility makes it go a little further.

**Shadow army (Shadow Sovereign)**
- Shadows now **level up from their own kills** (up to half your level, max 50), getting more health and damage.
- **Grades**: Soldier, Knight (Lv 25), Elite, Elite Knight (Lv 25), and **Commander**. Bosses you Arise become
  named Commanders (Kael, Varn, Mourn...) with a gold name, a violet aura and a sweeping shadow cleave. You can lead
  1 Commander, +1 every 25 levels (max 4).
- **Shadow Army screen (G)**: see every soldier's grade and level; give orders (**Follow**, **Guard** this spot,
  **Hunt** freely); Summon or Recall the army; rename or release a soldier.
- Balance: base shadow stats from your level were lowered a little so levels and grades carry the strength.

**2.25.1: effects lined up with the body animations**
- Slashes now sweep the same way the arm swings: forehand cuts go right-to-left, backhands left-to-right
  (Thousand Cuts alternates them with the arms), and Heaven Splitter chops top-to-bottom with the overhead swing.
- Effects fire on the pose's key moment: Flame Lance on the thrust, Overdrive's burst when the arms fling out,
  Arise's shadows rise when the hand comes up, and the finisher cuts land with the Lunge/Spin.
- The dodge dash now plays the dash lean.

Untested in-game: everything in this section.

---

## What's new in 2.24: backlog cleared, a new Ender Dragon

**Name tags**
- Monsters, elites, shadows, hunters and bosses no longer show their name above their head all the time. You see
  a name when you look straight at the mob (bosses still have their boss bar). The Association staff keep theirs.

**The Ender Dragon**
- **New look**: an obsidian-scaled void dragon with glowing violet veins, crystal spines down its back and tail, a
  crown of horns and huge membrane wings.
- **Stronger**: scaled to the strongest hunter in the End when the fight starts (1500 + 50 per level HP), and its
  hits grow with that level too. Every ~9 s: **Void Meteors** (circles, then blasts that leave dragon's breath),
  **Wing Tempest** (knocks everyone near it away), and below 66% **Call of the Dragonkin**. At 33%, **Ender Wrath**:
  three End Crystals re-form on the pillars and it attacks faster.
- Rewards: big XP and Gold, a **Dragon Heartscale** (+3 stat points, or forge it), Prismatic Cores, high-tier gear,
  and a trophy.
- **Arena**: a glowing rune circle round the exit portal, ten void spires between the pillars, and crying-obsidian
  bands near the pillar tops (built the first time you arrive).

**Themed chests**
- Six new chests that work like vanilla ones (double chests too): Abyssal, Demon, Frost, Celestial, Shadow and Gate.
  Every Abyss/Domain/Nether/End structure and the Double Dungeon now uses its matching chest; Gate reward chests are
  Gate Chests.

**Gate dungeons built from Ascend blocks**
- Every Gate/Rift dungeon look is now made of the mod's own blocks: 24 new ones for the Goblin Den, Spider Nest,
  Undead Crypt, Orc Fortress, Dragon's Lair and Penalty Zone (floor, wall, pillar, lamp each); the Demon Castle,
  Frozen Hell, Temple of Trials and the five Abyss looks reuse the Domain, temple and Abyss blocks.

**Finishing 2.23**
- Trophies for the Demon King, the Shadow Echo and the Ender Dragon.
- Forge accessories from the boss items: **Demon King's Crown** (Crown Shard), **Sovereign's Signet**
  (Sovereign's Echo), **Dragonheart Amulet** (Dragon Heartscale, +6 to every stat).
- **Rogue hunters**: from Lv 30 some passing parties are rogues (more at night). They hunt you instead of monsters;
  each one pays Gold and can drop a Dungeon Key or gear. Wipe out 3 parties: **Bane of Rogues**.

Untested in-game: everything in this section.

---

## What's new in 2.23: the Nether and the End

**Infernal Gates (Nether)**
- Once you're Lv 15+, Gates also tear open in the Nether, 25-50 blocks from you on open floor (up to 3 at a time).
  Orange-red, flames instead of portal sparks, no sky beam (the Nether has a ceiling). Always C-Rank or higher.
- Inside: the Demon Castle halls and the demon roster (imps, Hell Knights, legionnaires) at the Gate's rank, and
  **x1.5 XP and Gold**. Dungeon Breaks pour demons into the Nether. The Gate Compass and the HUD work in the Nether.

**Demon Castle (Nether)**
- A crimson fortress standing over the lava sea in its own cavern: curtain wall with corner towers, a gatehouse,
  lava channels in the courtyard, and a five-floor keep. Demons keep coming while you're inside (Hell Knights and
  legionnaires on the upper floors). Chests on floors 2-4, two vault chests in the throne room.
- **The Demon King** sits on the throne at the top (new model: horned crown, bat wings, cape, lightning spear).
  He wakes when you come within 8 blocks: Lightning Lash (jumps between hunters), Thunder Spear (thrown at where you
  stood - move!), Wings of the Castle (leaps and crashes down), Summon the Legion, and when enraged, Storm Crown
  (warning circles everywhere, then lightning). Recommended Lv 45+.

**Shadow Ruins (outer End islands)**
- Small floating ruins of obsidian and black crystal with a chest. The first time anyone steps in, Shadow Remnants
  rise from the floor (once per ruin).

**Shadow Sanctum (outer End)**
- A dark cathedral on its own island: obsidian pillars, purple glass, an altar. Shadow soldiers wander the nave.
- **The Shadow Echo** kneels at the altar (new model: hooded black armour, violet flames, twin daggers): Shadow
  Step (appears behind you), Blade Storm (pulls you into the blades), ARISE (raises shadow soldiers), Monarch's
  Domain (darkness and slowness), and when enraged, Shadow Exchange. Recommended Lv 55+.

**Rewards**
- Both bosses: big XP and Gold, Prismatic Cores, Awakening Essence, Lairforged (and a chance at Monarch) gear, and
  a unique item: **Demon Crown Shard** / **Sovereign's Echo** (right-click: +3 stat points; a Shadow Sovereign's
  Echo also adds 2 shadow soldiers to their army, up to 3 Echoes).
- Titles: **Conqueror of the Demon Castle**, **Heir of Shadows**.

Untested in-game: everything in this section.

---

## What's new in 2.22: the Overworld wakes up (part 2)

**Red Moon nights**
- About one night in ten (from day 3, once someone is Lv 10+, never twice within 4 days) the **moon rises red**:
  red sky and fog, a huge blood-red moon, red embers in the air.
- **Gate Surge**: two Gates tear open near every hunter at dusk.
- **Crimson monsters** (Gate monsters of your rank) keep crawling out of the dark around you, and every monster that
  spawns that night is stronger. Kills give **+50% XP and Gold**.
- Slay 10+ monsters and still be in the Overworld at dawn: Red Moon reward (XP, Gold, Monster Cores) and the
  **Red Moon Survivor** title. The crimson monsters crumble at sunrise.
- Ops: `/ascend redmoon` starts one now (skips to dusk).

**Abandoned Hunter camps**
- Torn tents, a cold campfire, bones, a supply chest and the Gate Scar that broke on them. The first time anyone
  walks in, the monsters crawl back out of the Scar (once per camp). Chest: Mana Shards, cores, potions, supplies,
  sometimes Hunter gear or a Dungeon Key.

**System shrines**
- A stone ring around a glowing **System Monolith**. Right-click it once per shrine: a 5-minute blessing (Strength,
  Swiftness, Mana, Fortune = +50% XP, or Iron Skin) and **+1 stat point** for your first 10 shrines. Title for 10:
  **Pilgrim of the System**.

**Wandering Hunter parties**
- Every few minutes a party of 2-4 hunters from a guild (around your rank) may pass nearby. They fight any monster
  they meet, with flash-step slashes. You can't hurt them and they never hurt you.
- Right-click one: **[Rumours]** (nearest open Gate, nearest System shrine, a lost party's camp, and at Lv 25+ the
  direction of a Double Dungeon) or **[Hire the party]** (they follow you and fight with you for 10 minutes).

**The Double Dungeon**
- A rare temple deep underground (one roughly every 1.5 km). A broken colonnade on the surface, a long stair down,
  a first room, then the great hall: a seated stone God at the far end, musician statues before it, warrior statues
  along the walls, and a tablet with the Commandments. When you step into the hall the doors seal.
  1. **Worship the God**: sneak on the golden prayer tiles in front of it. Until everyone in the hall kneels for
     3 seconds, its eyes burn whoever is standing.
  2. **Praise the God**: the six musicians play a melody, lighting up one by one. Hit them in the same order.
     Three melodies (3, 4, 5 notes). A wrong note draws a beam.
  3. **Prove your faith**: the warriors come alive. Survive 75 seconds (or destroy them) while the God strikes the
     ground where you stand: watch for the red circle and move.
- Win: the seals open, a treasure chest appears, and each survivor gets **+5 stat points**, big XP and Gold, 2
  Awakening Essence, a guaranteed gear drop and the **Survivor of the Double Dungeon** title. One clear per temple.
  If everyone dies or leaves, the temple resets. Recommended Lv 30+.

Untested in-game: everything in this section.

---

## What's new in 2.21: the Overworld wakes up (part 1)

**Gates you can see from far away**
- Every open Gate in the Overworld now shoots a **beam of light into the sky** in its rank colour (blue E ... gold S,
  red for Red Gates). Visible across your whole view distance.
- Gates now open **120-250 blocks away** (kept inside your view distance), so you spot the beam and travel to it.
- **Gate Compass** (craft: a compass with 4 Mana Shards around it). Hold it and an arrow at the top of the screen turns
  toward the nearest open Gate, with its rank and distance. Right-click for its coordinates.

**Mana Ore**
- **Mana Ore** and **Deepslate Mana Ore** generate in every Overworld biome (about as common as iron, more in deepslate).
  Any pickaxe from stone up. Drops **Mana Shards** (Fortune works, Silk Touch keeps the ore).
- Mana Shard: right-click for +20 MP, or craft: glass bottle + 3 shards = Mana Potion; 8 shards around an amethyst shard
  = Mana Crystal; 4 shards + compass = Gate Compass.

**Gate Scars**
- When a Gate closes (cleared, Dungeon Break or collapsed) it leaves a **crater of Gate Scar Stone**: charred rock with
  glowing mana cracks that spark, and Mana Ore showing in the floor. Higher ranks leave bigger craters and more ore.
  They stay forever. Gates opened with a Dungeon Key leave no scar (so your base stays intact).

**Hunter Association**
- Some villages now have a **Hunter Association office** (dark stone building with a blue Gate emblem over the door).
  Three staff work there. Right-click them; their options are clickable [buttons] in chat.
  - **Association Clerk**: three **bounties** a day (slay a Gate monster type, clear a Gate of your rank, slay any
    monsters). Gold + XP; every 5th bounty also gives a Dungeon Key.
  - **Appraiser**: **buys your monster materials** for Gold (sell the stack in hand or all at once; gear and keys are
    never sold). Hold a weapon or armour to have it appraised.
  - **Rank Examiner**: take the **Rank Exam** whenever you reach a new rank (D at Lv 8, C 15, B 25, A 40, S 60,
    National 80). Each certification pays Gold and Dungeon Keys (skipped ranks pay out too).
- New titles: **Licensed Hunter** (get certified) and **Bounty Hunter** (15 bounties).

Untested in-game: everything in this section.

---

## What's new in 2.20: a cleaner HUD and real Monarch fights

**HUD**
- **The info panel is hidden by default.** Press **Tab** to show it for 5 seconds (it also stays up while you hold
  Tab, and pops up by itself when you level up). While it's hidden, only a slim `Lv` + MP bar sits in the corner.
  You can rebind it in Controls > Ascend.
- **Health is a single bar with numbers** (like `184 / 220`) in place of the hearts, so lots of max health no longer
  fills the screen. Absorption shows as a gold line, and the bar changes colour when you're poisoned, withered or
  frozen. Your armor sits right above it.

**Monarchs**
- **Real arenas:**
  - Azgaroth: the **Throne of Cinders**, a colosseum over a lava moat.
  - Sylvara: the **Ice Cathedral**, with eight ice columns whose lights are Absolute Zero's safe spots.
  - Aurelion: the **Sky Temple**, a star-map platform with four floating satellite platforms and a halo overhead.
  - The arena is twice as wide as before, and arenas in existing worlds are rebuilt the next time you go near.
- **Three forms each:**
  - Normal.
  - **Awakened** at 2/3 health: bigger, with an aura and a new move.
  - **Final Form** at 1/3 health: a transformation, then a **new body** and two more moves.
- **New moves:**
  - Azgaroth: Meteor Rain; then Hellgate Sweep (walls of hellfire, find the gap) and Apocalypse Blade (rings of fire, jump them).
  - Sylvara: Blizzard Wall; then Shatterstorm and Glacier Spiral.
  - Aurelion: Seraphic Lances; then Heaven's Gate and Wings of Judgment.
- **Aurelion no longer uses the Evoker's fangs and Vexes:** every attack is his own.
- Note: Monarchs (like all Ascend bosses) don't use their moves on players in **Creative** mode. Test them in
  Survival (`/gamemode survival`).

## What's new in 2.19: biomes, skies, sounds and fighting styles

**The Abyss**
- **Crystal Expanse is now pale rose-quartz pink and white** with rainbow-glint crystals, so it no longer looks like
  the Void Scar. Its stone, turf, bricks, glass, wood, leaves and flowers were all recoloured.
- **Biomes are about half as large**, so you cross from one to the next much sooner.
- **The sky follows the biome** and fades between them as you walk:
  - Crystal Expanse: a rose sky with a great prismatic halo and drifting crystal glints.
  - Aurora Tundra: the aurora curtains, which no longer show anywhere else.
  - Neon Fungal Forest: cyan and magenta spore lights rising from a glowing horizon.
  - Void Scar: a darker sky, dimmer stars and a huge glowing rift torn across it.

**Every normal mob has its own fighting style** (bosses keep full move sets)
- Gate monsters: Goblin hit-and-run, Goblin Archer 3-arrow volley, Brood Spider web spit, Ghoul leap and drain,
  Skeleton Warrior shield (hit it while it swings, or from the side), Hell Knight flaming charge, Orc Grunt
  stomp, Demon Imp fireballs, Dragonkin fire breath, Dragonkin Archer burning arrows.
- The Abyss: Crystal Golem shard burst when hit, Prism Crawler near-invisible approach, Frost Revenant ice
  shards, Rime Archer freezing arrows, Sporeling spore clouds (also when it dies), Myconid Brute spore slam,
  Void Walker blink, Void Caster homing void orbs, Neon Crawler drop from above, Neon Lurker invisible ambush.
- The Domain: Demon Legionnaire shield charge, Hellfire Archer fire rain, Ice Elf Archer keeps its distance with
  piercing ice arrows, Frost Giant ice boulders, Fallen Angel Knight dive, Seraph Caster lance of light.
- Predators: Glass Lynx invisible stalk, Rime Wolf pack howl, Glow Mantis blinding flash, Riftmaw drag-in
  bite, Ash Stalker ember dash, Rime Prowler freezing pounce, Rift Hound teleport pounce.
- Neutral giants, once provoked: Shardback spiked roll, Aurora Bear maul, Spore Toad tongue pull, Void Strider
  and Glacier Mammoth stomps, Cinder Rhino charge, Astral Ram launching headbutt.

**Deeper bosses**
- **Gate bosses** now each have two moves of their own on top of slam, summon and leap: Goblin Chief bomb toss;
  Spider Queen brood burst; Orc Warlord war cry; Vaskar flame breath; Behemoth magma quake. The Death Knight has
  a new kit (Soul Harvest and Grave Rise) and no longer shares the Behemoth's charge.
- **Seal bosses** each gain two more moves:
  - Crystal Colossus: shard barrage, and a Crystal Shell that sprays shards back at you if you hit it.
  - Aurora Wraith: ice lances, and a whiteout in which she vanishes and reappears behind you.
  - Neon Stalker: web volley, and a ceiling drop that leaves a venom pool.
  - Void Knight: void rend, and a gravity collapse.

**Sounds**
- **Every Ascend mob has its own voice** (ambient, hurt and death):
  - Normal mobs use reshaped game sounds that fit them (crystal chimes, ice, spores, void, beasts), so they no
    longer sound like zombies and skeletons.
  - All 23 bosses and the signature moves have their own **generated audio**. It's synthesised, so it may need
    tuning once you've heard it.

**Gates and alerts**
- **Gate chests have Ascend loot**: that rank's monster materials, Monster Cores, potions and scrolls, a chance at
  accessories, Essence and Shards, and Hunter gear (Riftborn from A-Rank up). No more bones and saddles.
- **System pop-ups stay readable for about 5 seconds** and are also kept in chat (press T to scroll back).
- **The HUD's nearest-Gate line shows coordinates**, and **`/ascend gates`** lists every open Gate.

**Own blocks instead of vanilla**
- A touched Seal Stone becomes a **Shattered Seal** instead of crying obsidian.
- Lair shafts use a glowing **Lumen Ladder** instead of a vanilla ladder.
- Emergency landing pads are built from the **local biome's bricks**.

## 2.18.2 fix
- After dying (for example to Ren Kurogane), you could come back without your Abyss or Monarch Key and with fewer
  hearts: the keys were held for you but not handed back, and your VIT/level health bonus wasn't re-applied.
  Both are now restored on respawn, on joining a world, and checked again every second. A save that already lost
  them gets them back the next time you load it (one key of each kind you were holding).

## 2.18.1 fix
- Fixed the crash when creating a world ("Failed to load registries"). 12 worldgen features (the biome ruins, moss
  and frost patches, ember vents, brimstone fields) named their blocks without the `ascend:` prefix, so Minecraft
  couldn't find them and refused to load any world.

## What's new in 2.18: Domain guardians and a gear ladder for both dimensions

**The three Monarchs' Domain structures now have guardians of their own** (own bodies, moves, trophies, drops).
They sit between the Abyss lair bosses and the Monarchs in power.
- **The Infernal Champion** (Molten Colosseum): a demon gladiator with a chained flail and a burning tower shield.
  He drops into the pit as the gauntlet's **fifth wave**, and the Ember Seals break only when he dies. Moves: Chain Hook
  (drags you in), Bulwark Charge (his shield blocks hits from the front, so get behind him), Arena Eruption (lava geysers),
  Rally the Legion, and when enraged, Chain Whirl.
- **The Frozen Regent** (Frozen Court): frozen on his throne inside a shell of rime glass until you step onto the dais.
  Moves: Glacial Spikes, Winter's Grasp (cages you in ice for 3 s), Royal Decree (wakes the frozen knights and raises more),
  Blizzard, and when enraged, ice armor and Absolute Throne. The vault behind the throne now has Guardian Seals that break when he dies.
- **The Star Oracle** (Sky Sanctum observatory): a floating astral seer that keeps its distance and throws starlight.
  Moves: Starfall, Gravity Well, Inversion (levitation), Astral Blink (leaves star mines), and when enraged, Supernova
  (run more than 9 blocks away). The three observatory chests are sealed until it dies.
- Each guardian drops its own material (Champion's Brand, Regent's Eternal Rime, Oracle's Starheart), Prismatic Cores and
  a chance at Lairforged or Monarch gear. The first kill of each gives its trophy.
- Each structure has one guardian: once it's dead, that copy of the structure stays cleared.

**Gear now follows the monsters, across both dimensions: five tiers.**

| Tier | Comes from | Weapons (Blade / Mage / Assassin / Shadow) | Set bonus |
|---|---|---|---|
| 1 Hunter | Gate monsters (E-B) | Hunter's Blade / Staff / Dagger / Scythe | Speed I, +10% XP |
| 2 Riftborn (new) | ordinary Abyss monsters and creatures | Riftborn Saber / Rod / Shiv / Sickle | Night Vision, Haste I, +15% XP in The Abyss |
| 3 Abyssal | Abyss predators and giants, A/S Gates, Prismatic Cores | Abyssal Katana, Aurora Staff, Neon Fang, Void Reaper | Night Vision, Resistance I, +25% XP in The Abyss |
| 4 Lairforged (new) | the five Abyss lair bosses' trophy materials | Titanshard Claymore, Rift Herald's Staff, Empress Stinger, Mycelord's Harvester | Resistance I, Strength I, +10% skill damage |
| 5 Monarch | Domain monsters, the 3 Domain guardians, Monarch Sigils | Monarch Greatblade, Starfall Scepter, Phantom Kris, Monarch Scythe | Strength I, Regeneration I, Fire Resistance, +20% skill damage |

- Class weapon bonus by tier: +15 / 22 / 30 / 40 / 50% skill damage.
- Every Forge recipe was re-costed so each tier needs drops from that tier's monsters. Riftborn needs no Prismatic Cores or
  diamonds. Each lair boss now drops its own trophy material (Heartshard, Crown-Antler, Root Heart, Rift Plume, Venom Stinger).
- Rare gear drops (your class weapon or an armor piece):
  - Riftborn from ordinary Abyss monsters.
  - Abyssal from Abyss predators, the Seal guardians, the Hive Mother, and (rarely) Domain monsters.
  - Lairforged from lair bosses and Domain guardians.
  - Monarch from the Monarchs and, rarely, the Domain guardians.
- **Structure chests now hold low-to-mid gear.**
  - Abyss chests: Hunter and Riftborn.
  - Abyss vaults: Riftborn and Abyssal.
  - Domain chests: Abyssal.
  - Domain vaults: Abyssal and Lairforged.
  - Monarch gear is never in a chest.

## What's new in 2.17: structure guardians
- **The four Seal Stone bosses have bodies of their own**, each designed for its structure and biome:
  | Boss | Guards | Design |
  |---|---|---|
  | Crystal Colossus | Prism Spire (a new crystal crown chamber at the top) | A floating crystal construct: faceted core, crowned head, two great fists that hover free of its body, a spinning shard halo, a crystal spike instead of legs |
  | Aurora Wraith | Frozen Leviathan (the frozen heart chamber) | A ghost queen of the northern lights: icicle crown, clawed arms, a frost veil, and a skirt of hanging aurora curtains instead of legs. She shoots frost bolts |
  | Neon Stalker | Geode Heart (beside the heart crystal) | A long-legged cave stalker: a small armoured body slung between eight spindly legs with glowing knees, a cluster of neon eyes. It climbs walls |
  | Void Knight | Shattered Citadel (the top vault) | Black plate cracked open to the void, a burning violet visor, a torn cape and a great rift-crystal sword |
- **Each guardian waits in its structure's vault room, still as a statue, until you come close.** Then it wakes as a full boss fight scaled to your level.
- **Guardian Seals** sit on top of the vault chests so they can't be opened. They break when the guardian dies. The Spore Hive's core chests are sealed the same way until the Hive Mother dies.
- Seal Stones still appear in the wild as rare surprise fights against the same four bosses, now with their new bodies. Rift dungeons use the new bodies too, and so do their trophies.

## What's new in 2.16: structures of The Abyss and the Monarchs' Domain
Nine structures that generate naturally in their own biomes, like Bastions and End Cities do. Each is built from its biome's blocks, keeps spawning its own mobs while you're inside, has its own loot, and has one feature you won't find anywhere else. Find them with `/locate structure ascend:<name>`.
| Structure | Biome | What makes it special |
|---|---|---|
| **Prism Spire** (`prism_spire`) | Crystal Expanse | A huge hollow crystal tower. Climb a spiral of floating crystal platforms past two landings to the vault at the top, guarded by **Crystal Sentinels**: floating obelisks that charge up and fire beams (break line of sight to dodge). |
| **Frozen Leviathan** (`frozen_leviathan`) | Aurora Tundra | A colossal beast frozen in a glacier, its ribs breaking out of the ice. Walk in through its open jaws and follow the ice caves between its ribs to its glowing frozen heart. |
| **Spore Hive** (`spore_hive`) | Neon Fungal Forest | A giant hollow mushroom. A ramp climbs the stem into the cap, whose halls are full of **Spore Pods** that burst into Sporelings when you get close. **The Hive Mother**, a brood queen mini-boss, waits at the core. Root tunnels lead to pod cellars underground. |
| **Shattered Citadel** (`shattered_citadel`) | Void Scar | A fortress that broke apart and **floats** over the scar. Climb floating rift-crystal steps from fragment to fragment up to the vault. Don't fall. |
| **Lost Lumen Mine** (`lumen_mine`) | Neon Caverns | An abandoned neon mining colony (no vanilla blocks): galleries with neonite frames and hanging neon lamps, cart chests in side rooms, **Crawler Nests** that keep hatching Neon Crawlers until you break them, and a crystal-vein chamber below. |
| **Geode Heart** (`geode_heart`) | Neon Caverns | A vast hollow geode, crystal-lined inside, with a glowing **Heart Crystal** hanging in the middle, reached by four bridges. |
| **Molten Colosseum** (`molten_colosseum`) | Demon Wastes | A ruined arena on its own floating island. Step into the pit and a **gauntlet of 4 waves** of demons begins. Win, and the **Ember Seals** on the vault under the stands break. Leave and it resets. |
| **The Frozen Court** (`frozen_court`) | Frozen Kingdom | A half-buried ice palace whose nave is lined with knights **frozen in rime glass. They wake up when you walk past.** Frozen giants flank the throne, and the court's vault is hidden behind it. |
| **Sky Sanctum** (`sky_sanctum`) | Celestial Highlands | A spiral of small floating islands climbing into the sky, joined by starglass bridges, with an observatory at the top: a star-map floor, a great telescope, and the Domain's best treasure. |

- New blocks: Spore Pod, Crawler Nest, Ember Seal, Heart Crystal. New mobs: Crystal Sentinel, The Hive Mother.
- Structures appear only in newly generated land: explore new areas of the Abyss or the Domain.

## What's new in 2.15: boss lairs and tougher Monarchs
- **Every Abyss biome has a lair boss**, each with its own body, four moves and a signature attack:
  | Lair | Boss | Moves (signature in bold) |
  |---|---|---|
  | Crystal Expanse | Prismara, the Shard Titan | Shard Rain, Crystal Prison (roots you), summons crawlers, leap, **Prism Beam** (a beam from its chest: step out of the line) |
  | Aurora Tundra | Aurorax, the Frost Stag King | Aurora Curtains (walls of light), Antler Quake (**jump** over the frost wave), Blizzard Howl + Rime Wolves, leap, **Stampede** (3-4 charges) |
  | Neon Fungal Forest | Mycelord Vorr | Spore Clouds (poison pools), Cap Slam, Brood, leap, **Root Eruption** (roots burst up under marked spots) |
  | Void Scar | Nyxeris, the Rift Herald | Void Orbs, Gravity Collapse (lifts you, slams you down), Blink Strikes, **Rift Pull** (drags you in, then implodes: run!) |
  | Neon Caverns | Lumara, the Cavern Empress | Acid Spray (cone), Claw Crush, Brood, Burrow (vanishes and erupts under you), **Neon Sting** |
  - Each lair is an arena built from its biome's blocks. **Step inside and the fight starts.** The boss never leaves its lair: walk out and it stops chasing, then heals and waits.
  - **Lairs are rare and spread naturally, like vanilla structures** (2.15.1). Each lair type gets one hidden candidate spot per ~1,200 x 1,200 blocks, randomly placed from your world seed. A lair only appears if that spot lands in or right next to its own biome. Expect to cross several patches of a biome (often 2,000+ blocks) before you find another lair of that biome. Lairs exist across the whole endless world and are found as you explore.
  - A light pillar marks each lair from far away, and every 20 seconds the System points to the nearest lair it knows about (the lair of the biome you're in comes first). The Neon Caverns lair is underground, reached by a ladder shaft ringed with glowing moss.
  - **No cooldown:** a beaten lair boss returns after one minute, so you can fight it as often as you like. It gets faster at half health and frenzied at a quarter. The first kill gives its trophy.
- **Monarchs are harder:**
  - Each Monarch has two new moves:
    - Azgaroth: Chains of Hell and Infernal Eruption.
    - Sylvara: Glacial Prison and **Absolute Zero**. In Absolute Zero, stand by a glowing pillar or take huge damage.
    - Aurelion: Halo of Judgment and **Divine Shield**. Divine Shield makes him invulnerable until you kill his two glowing Seraphs.
  - Each Monarch has a **Final Form** at 25% health and attacks more often.
  - Each Monarch stays on its throne arena. Leave and it returns to its throne, then heals after 30 seconds.
  - After you beat a Monarch it **rests for one real day** (24 hours, even with the game closed). The HUD shows the time left.
  - Throne arenas are rebuilt from the Domain's own blocks: crimson bricks and demon bone, glacier bricks and eclipse crystal, starlit bricks and aether wood.
- **Seal Stone hidden bosses** still appear as surprises, but they now guard their seal: they won't chase you more than about 18 blocks away from it, and they heal if you leave.

## What's new in 2.14: full block sets, more creatures, a stocked Shop
- **Every biome now has a full block set** (37 new blocks, 120+ Ascend blocks in total). Each biome has its own wood or stone, bricks, ground patches, plants and landmarks:
  | Biome | New blocks | New landmarks |
  |---|---|---|
  | Crystal Expanse | Prismwood Log/Planks, glowing Prism Leaves, Prism Bricks, Prism Glass | Crystal-leaf prismwood trees, prism-brick ruins |
  | Aurora Tundra | Rimestone, Rime Bricks, glowing Aurora Moss, Frost Lily | Rimestone boulders, aurora moss fields, rime-brick ruins |
  | Neon Fungal Forest | Fungal Planks, pink Spore Moss, Mycelite Bricks, Glowshroom | Spore moss patches, mycelite ruins |
  | Void Scar | Nullwood Log/Planks/Leaves, Void Bricks, Polished Voidstone, Voidglass, Rift Bloom | Twisted nullwood trees, void-brick ruins |
  | Neon Caverns | Neonite Bricks, Lumen Moss, Glowroot | Glowing moss carpets on cave floors |
  | Demon Wastes | Brimstone, Demon Bone, Charred Planks, Ember Grass | **Giant demon ribcages** with burning eye sockets, brimstone fields, crimson ruins |
  | Frozen Kingdom | Shadow Pine Log/Planks/Needles, Hoarfrost, Glacier Bricks | Tall shadow pine forests, hoarfrost fields, glacier-brick ruins |
  | Celestial Highlands | Aether Log/Planks, glowing golden Aether Leaves, Starglass, Starlit Bricks | Great golden aether trees, starlit ruins |
  Ruins come in three shapes (broken arches, crumbling walls, rings of fallen pillars) and are built from each biome's own bricks.
  Logs make planks (planks work for sticks, crafting tables and tools), 4 stone make 4 bricks (or use a stonecutter), and the glass is smelted (Prismstone, Rift Crystal, Skyshard Stone).
- **New Abyss creatures: a neutral giant and a predator for each biome**, coloured to match their ground:
  | Biome | Neutral (breeds with the biome's flower) | Predator |
  |---|---|---|
  | Crystal Expanse | Shardback, a crystal-shelled tortoise (Shard Scutes, Shardback Eggs) | Glass Lynx: its strike blinds you (Lynx Claws) |
  | Aurora Tundra | Aurora Bear (Bear Haunch) | Rime Wolf: hunts in packs and slows you (Rime Wolf Fangs) |
  | Neon Fungal Forest | Spore Toad, its bite poisons (Toad Legs) | Glow Mantis: neon scythes that weaken you (Mantis Blades) |
  | Void Scar | Void Strider, a long-legged star beast (Strider Flank, Strider Sinew) | Riftmaw: its bite makes you float (Riftmaw Teeth) |
  The new drops are needed for Abyssal gear (katana, Neon Fang, Void Reaper, armour, Ring of Swiftness).
- **Abyss mobs now match their biomes:** the Crystal Golem and Prism Crawler are lavender and pink like the Crystal Expanse, and the Sporeling and Myconid Brute have cyan neon moss instead of green.
- **Only Ascend creatures in the Domain:** vanilla cows, sheep, polar bears and rabbits no longer spawn there.
- **The Shop sells everyday essentials** (23 new offers): Ender Pearls, Golden Apples, Enchanted Golden Apple, Totem of Undying, Bottles o' Enchanting, Golden Carrots, Steak, Torches, Arrows, Fire Resistance / Slow Falling / Night Vision / Water Breathing potions, Recovery Compass, Firework Rockets, Elytra, Shulker Box, Ender Chest, Obsidian, Name Tag, Saddle, and Mending and Unbreaking III books. Diamonds, netherite and the rare Ascend drops still can't be bought.
- **Old worlds:** the new trees, ruins and blocks only appear in newly generated land. Travel far from explored areas (over 1,000 blocks) or start a new world.

## What's new in 2.13: an endgame Domain
- **The Monarchs' Domain is built from its own blocks now** (17 new blocks, no vanilla ground left), lit to match the eclipse sky:
  | Region | Ground | Landmarks and plants |
  |---|---|---|
  | Demon Wastes (ashen hellscape) | Ash Turf over Cinderstone, with smoking Ember Vents | Dead Charred trees, broken Crimson Brick ruins, Ashblooms |
  | Frozen Kingdom (eclipse glacier) | Eclipse Snow over dark Glacial Ice (slippery) | Glacial Ice spires tipped with glowing Eclipse Crystal, giant Ruinstone pillars, Frostthorns |
  | Celestial Highlands (shattered sky) | Nebula Grass over Skyshard Stone (faintly glowing cracks) | Glowing Astral Crystal spires, Cosmic Rift pools, floating Skyshard fragments, Starflowers |
  Under the islands is Monarch Stone, with the usual ores in it.
- **A neutral giant and a predator in every region** (each with its own body and attack animation):
  | Region | Neutral (fights back if hit or if you go near its young) | Predator (hunts you) |
  |---|---|---|
  | Demon Wastes | Cinder Rhino: drops Rhino Brisket (Strength) and Rhino Hide | Ash Stalker: its bite sets you on fire. Drops Stalker Fangs |
  | Frozen Kingdom | Glacier Mammoth (huge): drops Mammoth Shank (Resistance) and Mammoth Tusks | Rime Prowler: a sabertooth whose bite slows and chills you. Drops Prowler Pelts |
  | Celestial Highlands | Astral Ram: drops Astral Mutton (Regeneration) and Astral Fleece | Rift Hound: blinks through a rift to land behind you, and its bite brings Darkness. Drops Rift Essence |
  The giants breed with their region's flower (Ashbloom, Frostthorn, Starflower). The predators get the Domain's monster stat boost.
- **Food from every Abyss creature:** Void Moths now drop Moth Nectar (Slow Falling) and Lumen Beetles drop Lumen Grubs (Night Vision).
- **Monarch gear needs the new drops:** Monarch armour pieces each need one of the new materials, the Phantom Kris needs Stalker Fangs, the Monarch Scythe and Monarch's Amulet need Rift Essence.
- **Old worlds:** places in the Domain you already explored keep their old look. Go far from them (over 1,000 blocks) or start a new world to see the new Domain.

## What's new in 2.12: a real alien Abyss
- **The Abyss is built from its own blocks now** (23 new blocks, no more recoloured overworld):
  | Biome | Ground | Landmarks and plants |
  |---|---|---|
  | Crystal Expanse | Prism Turf over Prismstone | Glowing Prism Crystal spires (some in clusters), Prism Blooms |
  | Aurora Tundra | Rimefrost (icy blue with aurora shimmer), Frostglass patches | Frostbark trees with glowing Aurora Leaves, Frostglass shards, Aurora Ferns |
  | Neon Fungal Forest | Neon Moss over Mycelite | Giant glowing mushrooms (cyan domes and magenta flat caps), Neon Sprouts |
  | Void Scar | Void Turf over starry Voidstone | Black Voidstone spires tipped with Rift Crystal, glowing Rift Crystal pools, Void Tendrils |
  | Neon Caverns (underground) | Every cave floor and ceiling is glowing Neonite | Neon Crystal clusters |
  Under everything is Abyssal Stone, with Neonite veins and Abyssal Ore inside it.
- **Wilder terrain:** The Abyss uses amplified-style shaping, with towering cliffs, deep valleys and huge peaks, so it no longer looks like normal hills.
- **A much bigger sky:** five great aurora curtains with moving rays, a river of stars with teal, violet and pink nebula clouds, a huge ringed planet on the horizon, a pale moon, and shooting stars every few seconds.
- All the new blocks can be mined and built with (Frostbark Logs make Frostbark Planks).
- **Keys are soulbound:** the Abyss Key and Monarch Key stay with you when you die.
- **Old worlds:** places in The Abyss you already explored keep their old look. Go far from them (over 1,000 blocks) or start a new world to see the new Abyss.

## What's new in 2.11: families, creatures and trophies
- **Every monster family has its own drop** (35-50%, Elites and Gate Champions drop 2-3, Gate bosses drop 4-6 of their rank's material):
  | Where | Family | Drop |
  |---|---|---|
  | E-Rank Gates | Goblins, Goblin Archers | Goblin Fang |
  | D-Rank Gates | Brood Spiders | Brood Silk |
  | C-Rank Gates | Skeleton Warriors, Ghouls | Grave Dust |
  | B-Rank Gates | Orc Grunts | Orcish Iron |
  | A-Rank Gates | Demon Imps, Hell Knights | Demon Ember |
  | S-Rank Gates | Dragonkin | Dragon Scale |
  | Demon Wastes | Demon Legionnaire / Hellfire Archer | Infernal Plate / Hellfire Fletching |
  | Frozen Kingdom | Ice Elf Archer / Frost Giant | Elven Frostweave / Giant's Heartice |
  | Celestial Highlands | Fallen Angel Knight / Seraph Caster | Fallen Halo Shard / Seraph Quill |
  | The Abyss (since 2.8) | each biome's two families | Crystal Shard, Aurora Frost, Glowspore, Void Fragment, Neon Gland |
- **Peaceful creatures**, one kind per biome, each with its own body and animations. They graze, wander, flee when hit, can be bred (with wheat, carrots or seeds, like their vanilla cousins), and drop food and a material:
  | Biome | Creature | Like a... | Drops |
  |---|---|---|---|
  | Crystal Expanse | Prism Stag (crystal antlers) | cow | Prism Venison, Crystal Antler |
  | Aurora Tundra | Frost Yak (aurora stripe) | cow | Yak Steak (Resistance), Aurora Wool |
  | Neon Fungal Forest | Shroomhog (glowing mushrooms on its back) | pig | Glowcap Pork (Night Vision), Shroom Bristle |
  | Void Scar | Void Moth | chicken | Void Silk |
  | Neon Caverns | Lumen Beetle | pig | Lumen Shell |
  | Demon Wastes | Cinder Boar (ember mane) | pig | Cinder Ham (Fire Resistance), Ember Tusk |
  | Frozen Kingdom | Snow Owl (turns its head) | chicken | Frost Feather |
  | Celestial Highlands | **Star Steed** (winged, star mane) | horse: tame it, saddle it and **ride it** | Starlight Hair |
- **New Forge requirements:** every weapon, armour piece, accessory and relic now needs some of these drops. Hunter gear needs Gate drops, Abyssal gear needs Abyss biome and creature drops plus A/S-Gate drops, and Monarch gear needs the Domain's family and creature drops.
- **New accessories:** Antler Charm (+4 Agility, +4 Sense), Ember Tusk Ring (+7 Strength, +2 Vitality), Owl Feather Ring (+7 Agility, +2 Sense), Starlight Amulet (+6 Intelligence, +3 Vitality).
- **Boss trophies:** beating a hidden Abyss boss (Crystal Colossus, Aurora Wraith, Neon Stalker, Void Knight) or a Monarch gives everyone who fought its trophy. Place it and you get a pedestal with a small, slowly moving, glowing statue of the boss, turned to face you. Collect all seven for your base.

## What's new in 2.10: Gate bosses reborn, skies that match the land
- **All six Gate bosses have bodies of their own**, with their own animations and a new signature move each:
  | Boss | Body | Signature move |
  |---|---|---|
  | Goblin Chieftain (E) | A fat goblin king with huge ears, a bone crown and a spiked club | **Whirlwind Club**: club out, two full spins that knock everyone around him away |
  | Spider Queen (D) | Half queen, half spider: a crowned upper body with sickle claws on a giant eight-legged spider body | **Web Storm**: her abdomen swings under her and webs land on every player, with venom |
  | Death Knight (C) | A tall armoured knight with a horned great helm, a tattered cape and a glowing soul greatsword held point-down | **Soul Charge**: blade levelled, a straight charge through you |
  | Orc Warlord (B) | A hulking orc with spiked pauldrons, a war banner on his back and a double-bladed war axe | **Earthsplitter**: an overhead chop that sends a line of eruptions forward |
  | Demon Lord Vaskar (A) | A floating demon lord in a long coat, with huge wings, forward-curling horns and fire orbs in his claws | **Hellfire Dive**: rises on his wings, then dives onto you in an explosion of fire |
  | Ancient Behemoth Ignarok (S) | A four-legged lava beast with great horns, a burning back and a club tail | **Molten Charge**: horns down, a burning charge |
- The hidden Abyss bosses use these bodies in their own colours: Void Knight (Death Knight body), Neon Stalker (Spider Queen), Crystal Colossus (Behemoth), and Aurora Wraith (the Sylvara body).
- **The sky and land now match in The Abyss and the Monarchs' Domain:**
  - The fog no longer turns almost black at night, so distant land fades into the sky's own colours instead of a black band.
  - The bottom of the sky takes the fog colour of the biome you're in, so the horizon has no seam.
  - Grass, leaves, water and fog in each biome are tinted to the sky above: aurora greens and violets in The Abyss, crimson and violet in the Domain.
  - The ground glows in the sky's colours: glow lichen and green froglight pools in the Aurora Tundra, pearl-violet pools in the Crystal Expanse, violet veins in the Void Scar (which is now dark blackstone and crying obsidian instead of pale end stone), magma veins in the Demon Wastes, violet-lit ice in the Frozen Kingdom, and glowing lichen in the Celestial Highlands.
  - New glowing ground only appears in newly generated areas.

## What's new in 2.9: the Monarchs rise
- **The three Monarchs have bodies of their own** (no more giant zombies), each with its own animations:
  - **Azgaroth, Monarch of Flames:** a horned demon titan on digitigrade legs, with burning wings, a tail and a huge flaming greatsword. Heavy stomping walk, two-handed overhead smash, roar with wings spread. **New move: Inferno Cleave**, a giant horizontal cut that burns and throws back everyone in front of him.
  - **Sylvara, Monarch of Frost:** a floating ice empress in a long gown, with crystal wings, an ice crown, a bow of ice and frozen shards orbiting her. She glides, draws and aims her bow, and spins up a blizzard. **New move: Glacial Volley**, three fans of slowing frost arrows while she rises.
  - **Aurelion, Monarch of Light:** a six-winged seraph with a halo, a spear of light and two rings of light spinning around him. **New move: Radiance**: his wings wrap around him, then burst open in a blast that blinds and throws everyone back.
  - They are bigger now (about 7-8 blocks tall) and summon the Domain's new monsters.
- **Keys open portals instead of teleporting you.** Right-click the Abyss Key or Monarch Key and a Gate tears open 50-120 blocks away. The System shows the distance and an arrow on screen, and a pillar of light only you can see marks the spot. Walk into it with the key in your inventory to cross. Using the key inside the dimension opens a way back the same way. The portal closes if you drop the key, or after 10 minutes.
- **The Monarchs' Domain is now floating islands over a void**, under an eternal eclipse: a black sun with a burning corona, crimson and violet nebulae, a huge ringed planet, a pale moon, glowing cracks across the sky, and embers drifting up. Island undersides match their region (blackstone, packed ice, calcite). Thrones that would float over the void get their own island. Fall off and the System pulls you back onto an island, but it costs 30% of your health.
- **The Domain's own monster families** (no more renamed vanilla mobs there):
  | Region | Monsters |
  |---|---|
  | Demon Wastes | Demon Legionnaire (sets you on fire), Hellfire Archer (flaming arrows) |
  | Frozen Kingdom | Ice Elf Archer (slowing arrows), Frost Giant (huge, slow, launches you) |
  | Celestial Highlands | Fallen Angel Knight (black wings, weakens you), Seraph Caster (fangs of light) |
  About 14 are kept around each player. They drop their region's material as before.
- **Abyss Rifts (dungeons in The Abyss):** every few minutes a Rift opens near a player in The Abyss (the System gives the direction and coordinates; it stays open 10 minutes). Inside is a dungeon in the style of the biome it opened in (Crystal Hollow, Aurora Vault, Glowshroom Warren, Void Sanctum, Neon Grotto), full of that biome's monsters, with a biome boss at the end (Crystal Colossus, Aurora Wraith, Myconid King, Void Knight, Neon Stalker). Clearing one gives the normal Gate rewards plus 10-20 of the biome's material, Abyss Shards, Prismatic Cores (A and S rank), and a chance at the biome's relic weapon.
- **Old worlds:** parts of the Domain you already explored keep their old terrain; new areas are floating islands. A new world shows it best.

## What's new in 2.8: a living Abyss
- **Every Abyss biome has its own monsters**, each with its own model and skin (no more vanilla zombies, creepers or endermen down there):
  | Biome | Monsters | What they do |
  |---|---|---|
  | Crystal Expanse | Crystal Golem, Prism Crawler | Golems are slow, heavy and launch you; crawlers' bites blind |
  | Aurora Tundra | Frost Revenant, Rime Archer | Freezing touch; slowing frost arrows |
  | Neon Fungal Forest | Sporeling, Myconid Brute | Small poisonous swarms; a hulking mushroom that poisons and dizzies |
  | Void Scar | Void Walker, Void Caster | Walkers blink behind you and wither; casters summon void fangs and keep their distance |
  | Neon Caverns (underground) | Neon Crawler, Neon Lurker | Venom; arrows that make you glow for every monster nearby |
- **Many more monsters:** The Abyss now keeps about 18 monsters around each player (on the surface and in the caves), topping up every 2 seconds with the families of the biome you're in. Hidden bosses summon the local families too.
- **Biome drops:** each family drops its own material: **Crystal Shard, Aurora Frost, Glowspore, Void Fragment, Neon Gland** (50%, Elites always and more).
- **Relic weapons (Forge > Weapons, any class):** one per biome, made from its material; each has an on-hit power. They can also drop straight from that biome's monsters (rare).
  | Weapon | Power |
  |---|---|
  | Prism Edge | 30% of hits split into 2 nearby enemies |
  | Frostbite Glaive | Slows and freezes; hitting a slowed enemy shatters it for +4 damage |
  | Sporebloom Cleaver | Poison II; hitting a poisoned enemy heals you 1.5 hearts |
  | Voidrend | Wither II plus true damage equal to 6% of the target's max health |
  | Neon Stinger | Every hit arcs to 2 more enemies for 35% damage and marks them |
- **Abyssal class weapons and armor now need biome drops too** (Katana: Crystal Shards, Aurora Staff: Aurora Frost, Neon Fang: Neon Glands, Void Reaper: Void Fragments; each armor piece uses a different biome), so you have to explore the whole Abyss.
- **Gates look solid now:** a Gate is a spinning, opaque oval of its rank's colour with a glowing rim and bright wisps, instead of a see-through ring of particles. Dungeon exits use the same look.

## What's new in 2.7: real dungeons and real monsters
- **Gates are no longer one straight tunnel.** Each Gate is a branching map: a main route from the entrance to the boss that winds in different directions, plus side rooms off it.
- **Shaped rooms:** rectangular halls, octagons, cross-shaped chambers and round arenas, in different sizes. Some halls are tall, with a balcony running round the walls.
- **Two floors:** halfway through, the route goes down a staircase to a lower level, and the boss waits on that lower floor.
- **Side rooms:** every Gate has a **Treasure Vault** behind a sealed door that opens when you clear the room it branches from. From C-Rank up there are **Champion arenas** (an elite with escorts, plus a chest when you win), and higher ranks also have **Shrines** that give you a buff when you step on them.
- **New regular monsters with their own bodies** (no more renamed zombies and skeletons):
  | Rank | Monsters |
  |---|---|
  | E: Goblin Den | Goblin, Goblin Raider, Goblin Archer (hooded, small) |
  | D: Spider Nest | Brood Spider, tiny Spiderling, Nest Hunter |
  | C: Undead Crypt | Skeleton Warrior (sword and shield), Ghoul, Bone Archer |
  | B: Orc Fortress | Orc Grunt, big Orc Berserker, Orc Scout |
  | A: Demon Castle | Demon Imp, Greater Imp, Hell Knight (charred, crimson armour) |
  | S: Dragon's Lair | Dragonkin, Dragonkin Sharpshooter, Drake Knight |
- Gate breaks (unattended Gates spilling out) now release these monsters too, and boss summons use them.
- They don't burn in daylight, don't turn into Drowned or Strays, and don't wear vanilla armour over their models.

## 2.6.2: weapons come from everywhere
- **Mixed materials:** high-tier gear now needs drops from several places. Abyssal weapons and armor: Abyss Shards, Monster Cores, a Prismatic Core and Overworld diamonds. Monarch weapons and armor: Monarch Sigils and Domain materials plus Prismatic Cores, Abyss Shards, Monster Cores (and a Netherite Ingot for weapons).
- **Rare weapon drops for your class:** Gate bosses can drop your Hunter-tier weapon (15% from C-Rank up, 6% below), hidden Abyss bosses your Abyssal weapon (12%), Monarchs your Monarch weapon (8%, more at higher stars).

## What's new in 2.6

**Ultimates reworked (C key, Lv 25+).**
- An **Ultimate gauge** fills as you land hits (a little when you get hit too). No cooldown, no mana.
- Full gauge + C = **Awakening** for 20 s: an aura in your class colour and big boosts (you don't grow).
  Blade Master +50% damage, +40% attack speed and slash waves on every swing; Archmage free spells and 3x faster cooldowns;
  Assassin +35% speed, +40% crit, every hit a backstab; Shadow Sovereign buffs the whole army and weakens enemies around you.
- While awakened, a **Burst gauge** fills. Fill it before the 20 s end and press C again for a **3-4 second cinematic finisher**
  (black cinematic bars, you can't be hurt): Heaven Splitter: Final Form, Meteor Storm, Phantom Requiem, Army of the Monarch.
- Your arm now swings in first person on skill hits.

**Crafting overhaul (Forge tab now has categories).**
- **Class weapons** in 3 tiers for each class (swords, staves, daggers, scythes). In the hands of their own class they give +15% / +30% / +50% skill damage **and bonus stats** (e.g. Blade weapons: Strength + Agility; Archmage: Intelligence + Sense; Assassin: Agility + Sense; Shadow: Intelligence + Strength; +4/+2, +8/+5, +14/+8 by tier). Any class can use them, but other classes only get the base damage.
- **3 armor sets** (Hunter, Abyssal, Monarch) with 4-piece set bonuses.
- **Accessories**: one ring + one amulet slot (right-click to wear, the Status tab shows them with an x to take off).
- **Consumables**: mana potions, Healing Elixir, Elixir of Fury, XP Scroll, Burst Crystal.
- New rare material **Prismatic Core** (hidden bosses, rarely Abyss monsters).
- The **Shop** no longer sells rare drops or plain vanilla items: consumables, starter class weapons and keys only.

**The Abyss, rebuilt.** Open land under a permanent night sky with **animated northern lights**, four surface biomes
(Crystal Expanse, Aurora Tundra, Neon Fungal Forest, Void Scar) and **Neon Caverns** underneath with glowing veins, vines and spore blossoms.
Rare glowing **Seal Stones** on the surface hold **hidden bosses** (Crystal Colossus, Aurora Wraith, Neon Stalker, Void Knight):
right-click one to wake it. They drop Prismatic Cores, Essence and sometimes a ring or amulet.
> If you already visited the old Abyss in a world, its old chunks stay as they were. To get the new Abyss everywhere,
> close the game and delete `saves/<your world>/dimensions/ascend/abyss`.

**Pacing.** Past Lv 20, XP from Overworld, Nether and End monsters drops off quickly: grind in The Abyss and Gates.
The Job Change trial reward was lowered. Falling into the void when entering the Monarchs' Domain is fixed.

**Test commands (cheats on):** `/ascend ult` fills your Ultimate (or Burst) gauge. Seal Stones are in the Ascend creative tab.

---

## 2.5.2 fixes
- **Dash Slash hits reliably:** it now cuts every enemy along the path you actually dash through (each one once), not only what was in the line at the moment you pressed the key.

## 2.5.1 fixes
- **Job Change trial is fair at Lv 10 with no gear:** while inside you get the System Blessing (Strength II, Resistance II, Regeneration). Waves are now 3 squires with wooden swords, then 2 archers and 2 squires, then a lighter Knight of Trials. Your health is restored between waves.
- **Status and Job Change windows shrink to fit** big GUI scales and small screens.

## What's new in 2.5: endless Awakening

There is no level cap and no "game over". Every 10 levels, the strongest enemies **reawaken one star stronger**:

| Your level | Monarchs | S-Rank Gates | Ren Kurogane |
|---|---|---|---|
| 50-59 | ★1 (original power) | - | - |
| 60-69 | ★2 | ★1 | S-Rank (4th fight) |
| 70-79 | ★3 | ★2 | returns at ★2 |
| 80-89 | ★4 | ★3 | returns at ★3 |
| ...and so on forever | +1 star per 10 levels | +1 star | +1 star |

- **Each star:** +40% health, +22% damage, and more of everything they throw at you. From ★3 the Monarchs attack more often and move faster, and from ★4 they summon extra minions.
- **Rewards grow too:** +50% XP and Gold per star, plus more Sigils, region materials and Essence from Monarchs, and more Monster Cores from S-Rank Gates.
- **Thrones reopen right away** when you reach a new star, so the Monarchs reappear the moment you level into it. Between stars they still return 10 minutes after each kill.
- The Monarch's star is set by the strongest player standing at the throne when it awakens. Names and boss bars show the star, for example "Azgaroth, Monarch of Flames ★3".
- **New titles:** Reawakened Conqueror (beat a ★2 Monarch), Beyond S-Rank (clear an S-Rank ★3 Gate), The Endless (beat a ★5 Monarch).
- The Quest tab's Records now show your best Monarch and S-Rank Gate stars.

---

## What's new in 2.4: anime fight animations

**Your character strikes a pose for every skill** (press F5 to watch in third person; other players see it too):
- Overdrive: gather power, then burst outward. Ruler's Authority: both arms rise, then slam down.
- Blade Master: Dash Slash is a wide lunging cut, Thousand Cuts a blur of alternating strikes, Heaven Splitter a two-handed overhead chop.
- Archmage: Flame Lance is a straight thrust, Chain Lightning both hands forward, Meteor a hand raised to the sky that points down as it lands.
- Assassin: Stealth drops low, Shadow Step is a ninja lean, Phantom Dance spins you with blades out at every blink.
- Shadow Sovereign: Arise is a palm to the ground that rises, Shadow Exchange a quick command gesture, Sovereign's Domain arms spread wide.

**Bosses telegraph their moves.** They raise their weapons before a ground slam (the hit lands about half a second later, so you can dodge), lift their arms to summon, channel spells, roar when enraged and tuck up when they leap. Winged bosses flare their wings, the Spider Queen rears up and the Behemoth rears its head before goring the ground. Ren lunges with a slash trail.

**Anime screen effects (medium strength):**
- Speed lines at the edges of the screen while you sprint in Overdrive, plus cyan afterimages behind you.
- Impact frames on big hits: a quick flash, darkened edges and burst lines (white for your hits, red when a boss slams you, violet for shadow skills).
- Crescent slash trails for blade skills, afterimages on dashes and blinks, energy rings for ultimates.

**Shadow soldiers rise out of the ground** when summoned and melt back into it when recalled or defeated.

---

## What's new in 2.3

**Custom boss models.** Every boss now has its own 3D model, texture and glowing parts instead of a renamed vanilla mob:
- **The 3 Monarchs:** Azgaroth (horned flame knight with a molten core), Sylvara (ice queen archer with a crystal crown), Aurelion (radiant seraph whose wings slowly beat).
- **The 6 Gate bosses:** Goblin Chieftain, Spider Queen, Death Knight, Orc Warlord, Demon Lord Vaskar (bat wings that flap faster as he moves) and the Ancient Behemoth Ignarok.
- **Ren Kurogane,** your rival, in his black-and-red coat.
- **Your shadow soldiers** now look like living shadows: a dark silhouette with a swirling violet aura.

**Fancier dungeons.** Gates are now themed places:
- Rooms come in different layouts: pillar halls with a carpet runner, sunken pools (fenced fire pits in Demon and Dragon Gates), storerooms full of barrels and bookshelves, and candle-lit shrines. Every room gets hanging lanterns, banners and themed clutter (skulls, cobwebs, pots, gold heaps...).
- **Traps** you can see and dodge: spike plates, flame vents (smoke warns you first), arrow dispensers that click before they fire, and poison gas vents. They switch off once a room is cleared.
- **Hidden vaults:** one room has a barred door in its north wall that opens when you clear the room. Inside are treasure chests... and sometimes one of them is a **Mimic**. Kill it and it leaves a better chest behind, plus Gold.
- **Champions:** from C-Rank up, the room before the boss has a glowing Champion with 4x health.
- **Throne rooms:** the boss room has a raised dais and throne, braziers, a red carpet, chandeliers and glowing strips under glass (lava in fire dungeons).
- A floating sign in the first room shows the Gate's rank, name, room count and boss.

**New look for the UI.** The Status window, Job Change screen, HUD and System pop-ups use a glassy "System window" style with bright corner brackets and glossy bars. The Status tab shows your character, every skill has its own icon (in the skill bar and the Skills tab), System messages unfold and type themselves out, and levelling up plays a big "LEVEL UP!" splash.

---

## 1. Build the mod (one time)

1. Install **Java 21 (JDK)**. The easiest option is "Temurin 21" from adoptium.net. During install, tick "Set JAVA_HOME".
2. Unzip this folder. Open the `ascend` folder, click the address bar, type `cmd` and press Enter.
3. Run `gradlew.bat build`
   - The first build downloads Minecraft and the Fabric tools, so it takes 5 to 10 minutes. You need internet.
   - When it says `BUILD SUCCESSFUL`, your mod is at `build\libs\ascend-2.20.0.jar`. Use that file, not the `-sources` one.
4. If you see red errors, copy them and paste them to Claude to fix.

**Quick test without any launcher:** `gradlew.bat runClient` starts Minecraft with the mod already loaded.

## 2. Play it on TLauncher

1. Open TLauncher. In the version list, choose **Fabric 1.21.1** and press Install/Enter once so it downloads.
2. Open your mods folder. In TLauncher, click the folder icon at the bottom, or press Win+R and type `%appdata%\.minecraft\mods` (create `mods` if it isn't there).
3. Put **two files** in `mods`:
   - `ascend-2.20.0.jar` (from `build\libs`)
   - **Fabric API** for 1.21.1, from modrinth.com/mod/fabric-api (choose a 1.21.1 Fabric file)
4. Launch **Fabric 1.21.1**. You should see "You have been chosen as a Player" when you join a world.

Works in singleplayer and on servers. For a server, put the same two jars in the server's `mods` folder, and every player needs them too.

---

## 3. Controls (rebind in Options > Controls > Key Binds > Ascend)

| Key | What it does |
|---|---|
| **V** | Status window: Status, Skills, Quest, Titles, Shop, Forge (plus Guide and Settings buttons) |
| **H** | Hunter's Guide |
| **O** | Achievements |
| **K** (hold 1.5 s) | Skip the tutorial (while its tracker is on screen) |
| **Left Alt** | Dodge dash |
| **G** | Shadow Army (Shadow Sovereign) |
| **Tab** | Full info panel |
| **R** | Overdrive: speed burst (Lv 5) |
| **Z** | Class skill A (after Job Change at Lv 10) |
| **X** | Class skill B (Lv 15) |
| **C** | Class ultimate (Lv 25) |
| **B** | Ruler's Authority: lift and slam enemies (Lv 30) |

Z, X and C also do small things in **creative** mode (vanilla toolbar keys). Rebind them if that bothers you.

## 4. How it all works

**Levels and stats.** Kills give XP (monsters more, Elites 3x, dungeon monsters 2x, The Abyss 3x). Each level gives 5 stat points and fully heals you. Stats:
- **Strength** adds attack damage and powers physical skills.
- **Agility** adds move and attack speed and makes Overdrive last longer.
- **Vitality** adds max health.
- **Intelligence** adds mana and mana regen, shortens cooldowns, and powers magic.
- **Sense** adds crit chance (crits deal +50%).

You can refund your points any time with "Reset points" in the Status window. Press **Auto** to spend all your points on a build that suits your class.

**Kill combos.** Kills less than 5 seconds apart chain into a combo, adding +3% XP and Gold per kill (up to +50%). A 20-kill combo earns the "Unstoppable" title.

**Power aura.** From A-Rank (Lv 40), hold sneak to charge a glowing aura in your rank's colour. At S-Rank it crackles with lightning.

**Ranks:** E (Lv 1), D (8), C (15), B (25), A (40), S (60), National Level (80).

**Overdrive (R):** Speed II for 5 s at Lv 5, growing to Speed V + Jump + Haste + Resistance for 10 s at Lv 40. No fall damage while active.

**Job Change (Lv 10).** Open Status > Job Change, pick a class, and survive the 3-wave Temple of Trials.

| Class | Z | X (Lv 15) | C ultimate (Lv 25) | Passive |
|---|---|---|---|---|
| Blade Master | Dash Slash | Thousand Cuts | Heaven Splitter | +15% damage, +10% attack speed |
| Archmage | Flame Lance | Chain Lightning | Meteor | +30% mana, +25% regen |
| Assassin | Stealth (first hit x3) | Shadow Step | Phantom Dance | +10% speed, backstabs +80% |
| Shadow Sovereign | Arise (raise killed monsters) | Shadow Exchange (summon or recall army) | Sovereign's Domain | Shadows scale with your level |

**Shadow Sovereign details:**
- Raising a dungeon boss or an Elite gives an *Elite Shadow* that keeps its name ("Elite Shadow Death Knight"), is bigger, and has double health.
- Shadows never truly die: when defeated they melt back into your shadow, and you can summon them again.
- When your army is full, Arise releases your oldest ordinary soldier to make room. Elite shadows are never released.

Change class with `/ascend job reset`, then take the trial again.

**Limit Break (Lv 20, passive):** below 25% health you get Strength II, Speed II, Regeneration II and Resistance for 12 s (3 min cooldown). The screen glows red.

**Gates.** Every ~10 minutes a Gate may open 120 to 250 blocks from you (since 2.21), marked by a beam of light. Its rank is near yours, and you get an alert with its direction and coordinates. Walk into the swirling portal to enter.
- Each room locks until you clear it.
- The boss is 2x size with abilities: shockwave, summoning minions, leaping, and an enrage at half health.
- Clearing a Gate gives XP, Gold and loot chests, and an exit portal appears.
- **Red Gates** (7%) lock you in, have a frozen theme with tougher monsters, and give double rewards.
- **Dungeon Break:** leave a Gate open for 3 Minecraft days and its monsters pour out near it.
- **Materials:** B-rank and higher Gates also drop Monster Cores, and S-rank and Red Gates drop Essence of Awakening, for the Forge.
- **Instance Dungeon Key** (Shop, 300 Gold): opens a Gate of your rank right in front of you, so you don't have to wait for a random one.
- **Dungeon walls are indestructible** in survival, so you can't dig past locked doors.
- **Emergency Return:** a fatal blow inside a dungeon, the trial or the Penalty Zone doesn't kill you. The System pulls you out at low health with Weakness for a minute, and you **keep your items**.

**Daily Quest.** Every Minecraft day you get three tasks: kill monsters, run, and mine blocks. Completing them gives XP, 3 stat points, 100 Gold and full health. If you skip it after playing at least 15 minutes of that day, you're dragged into the **Penalty Zone**: survive 90 seconds against giant centipedes. Turn this off with `/ascend config penalty false`.

**Titles.** You earn 13 titles by playing, like "Gatebreaker", "Unbreakable Will" and "Dragon Slayer". Equip one in Status > Titles for bonus stats.

**Rival: Ren Kurogane.** He challenges you at Lv 12, 25, 40 and 60, gets stronger every time, and talks trash. Beat him for big rewards and titles.

**Elite monsters.** 7% of monsters (20% in The Abyss) are bigger and tougher, and give 3x XP and Gold.

**Shop (Status > Shop).** Spend Gold from kills, quests and Gates on potions, golden apples, totems, diamonds, netherite, stat elixirs, the Abyss Key and Instance Dungeon Keys.

**Creative tab.** All mod items are in the "Ascend" creative tab.

## 5. The Abyss (new dimension)

- **Getting there:** at **Lv 15** you receive the **Abyss Key** (also in the Shop for 500 Gold). Right-click it to open an Abyss Gate nearby, then walk into it (see What's new in 2.9).
- **What it's like:** an open surface under a permanent aurora sky (Crystal Expanse, Aurora Tundra, Neon Fungal Forest, Void Scar) above glowing Neon Caverns. Each biome has its own two monster families (see What's new in 2.8). Monsters are much harder: 3x health, +5 damage, armor and faster. One in five is an Elite. In return, everything gives **3x XP and Gold**.
- **Rare materials you can't get anywhere else:**

| Material | Where | Use |
|---|---|---|
| Abyss Shard | Mine **Abyssal Ore** (glowing purple, needs a diamond pickaxe) | Forge |
| Monster Core | 35% from Abyss monsters (Elites always) | Forge, or right-click for XP |
| Mana Crystal | 12% drop | Right-click: full mana |
| Essence of Awakening | 1.5% drop (10% from Elites) | Right-click: +1 stat point, or Forge |
| Crystal Shard / Aurora Frost / Glowspore / Void Fragment / Neon Gland | 50% from that biome's monsters | Relic weapons, Abyssal gear |

- **System Forge (Status > Forge):** turns materials into gear beyond vanilla limits:
  - Abyssal class weapons and armor (need biome drops, see 2.8)
  - Relic weapons, one per biome
  - Abyssal Pickaxe (Efficiency VII, Fortune IV) and Abyssal Bow (Power VII)

## 6. The Monarchs' Domain (endgame dimension)

Floating islands under an eternal eclipse (since 2.9), split into three huge regions. The monster lists below are from before 2.9; see What's new in 2.9 for the current families.

| Region | Look | Monsters | Material |
|---|---|---|---|
| **Demon Wastes** | Crimson grass, red sand and blackstone, basalt spires, lava deltas, crimson forests, a red sky with falling ash | Demon Knights, Infernal Imps, Demon Grunts, Hellboars, Lava Slimes, Wailing Demons | Demon Horn |
| **Frozen Kingdom** | Snowfields, packed-ice mountains, giant ice spikes, snowy spruce forests, a pale aurora-blue sky | Ice Elf Archers, Frost Giants (huge zombies), Frozen Soldiers, Frost Weavers, Snow Witches | Frost Heart |
| **Celestial Highlands** | Lavender grass, white calcite and quartz cliffs, cherry forests, meadow flowers, a pink-gold sky with drifting petals | Fallen Angel Knights in gold, Seraph Casters, Heavenly Archers, Void Walkers, Star Witches | Celestial Feather |

- **Getting there:** reach **Lv 50** and you receive the **Monarch Key** (also 3000 Gold in the Shop). Right-click it to open a Monarch Gate nearby, then walk into it.
- **The hardest monsters in the game:** 4x health, +9 damage, heavy armor, faster, and they spawn even in daylight. One in four is an Elite. Everything gives **5x XP**.
- **Drops:**
  - The region's own material: 30% from any monster, 100% from Elites.
  - Also Monster Cores, Abyss Shards, Mana Crystals and Essence of Awakening.
- **The three Monarchs:** each region has a throne arena (the HUD shows the direction and distance). Step onto it and its Monarch awakens:
  - **Azgaroth, Monarch of Flames:** a giant Demon Knight. Hellfire Ring, summons Demon Knights, calls meteors down on you.
  - **Sylvara, Monarch of Frost:** a giant Ice Elf archer. Blizzard (slows and freezes), Frozen Spikes under your feet, summons Ice Elves.
  - **Aurelion, Monarch of Light:** a giant Seraph. Judgment lightning on every player, Ascension (lifts you into the air), summons Fallen Angels and heals.
  - Each enrages at half health. Each drops a **Monarch's Sigil**, 6 of its region's material, 2 Essence, 15,000 XP and 8,000 Gold.
  - A Monarch returns 10 minutes after being defeated, so you can farm Sigils. If everyone leaves mid-fight, it rests and fully heals.
- **New titles:**
  - Realm Walker: enter the Domain.
  - Slayer of Flames, Frostbreaker, Heaven's Challenger: one per Monarch.
  - **King of Monarchs:** defeat all three, for +15 to every stat. The whole server is told.
- **Monarch-tier Forge** (Status > Forge, pages 3 and 4):

| Item | Highlights |
|---|---|
| Azgaroth's Greatsword | Sharpness XII, Fire Aspect IV |
| Sylvara's Longbow | Power X, Punch III |
| **Celestial Wings** | An elytra with Unbreaking X and Mending |
| Monarch's Pickaxe | Efficiency X, Fortune V |
| Full Monarch armor set | Protection VIII, plus Thorns, Swift Sneak V and Feather Falling X |

## 7. Commands

Everyone:
- `/ascend respec`: refund your stat points.
- `/ascend leave`: leave a normal Gate or the trial.
- `/ascend job reset`: change your class.

Cheats on (for testing):
- `/ascend level 30`, `/ascend xp 500`, `/ascend gold 5000`
- `/ascend gate C` or `/ascend gate S red`: open a Gate in front of you.
- `/ascend rival`, `/ascend penalty`, `/ascend reset`

Settings (cheats on):
- `/ascend config gates true|false`
- `/ascend config gateInterval <minutes>`
- `/ascend config maxGates <n>`
- `/ascend config breakDays <days>`
- `/ascend config penalty true|false`
- `/ascend config rival true|false`
- `/ascend config elites true|false`

## 8. Changing things yourself

| I want to change... | Edit |
|---|---|
| XP curve, stat effects, cooldowns, skill unlock levels, gate rewards | `Formulas.java` |
| Class names, skill names, cooldowns, mana costs | `Job.java` |
| What a skill does | `BladeSkills.java`, `MageSkills.java`, `AssassinSkills.java`, `Shadows.java`, `Skills.java` |
| Dungeon monsters, bosses, loot | `Instances.java` (`RANK_MOBS`, `RANK_BOSS`, `clearGate`) |
| Dungeon look | `DungeonBuilder.java` (block themes) |
| Titles | `Titles.java` |
| Shop items | `Shop.java` |
| Forge recipes | `Forge.java` |
| Abyss monster strength and drops | `Abyss.java` |
| Abyss terrain, spawns, ore amount | `src/main/resources/data/ascend/worldgen/` |
| Monarchs' Domain monsters, bosses, drops, thrones | `Monarchs.java` |
| Monarchs' Domain terrain blocks and colours | `worldgen/noise_settings/monarchs_domain.json` (surface blocks), `worldgen/biome/*.json` (sky, grass, trees, spawns) |
| HUD and Status window | `src/client/java/com/ascend/client/` (`Ui.java` holds the colours and panel style) |
| Boss models and renderers | `client/model/ModModels.java` (shapes), `client/BossRenderers.java`, textures in `assets/ascend/textures/entity/` |
| Skill icons | `assets/ascend/textures/gui/skills/*.png` (32x32, replace with your own art if you like) |
| Dungeon decorations, traps, vaults | `DungeonDecor.java`, `Traps.java`, `Instances.java` |
| Ultimates (Awakening buffs, finishers, gauge rates) | `Ultimates.java` |
| Weapons, armor, accessories, consumables | `Gear.java` (stats), `Forge.java` (recipes), `Shop.java` |
| The Abyss terrain | `data/ascend/worldgen/` (biomes, features, noise settings), sky in `client/AbyssSky.java` |
| Hidden bosses | `HiddenBosses.java` |
| Awakening stars (scaling per star, base levels) | `Formulas.java`, search for `Awakening` |
| Fight animations (poses, timings) | `client/Poses.java` (poses), `Anim.java` (lengths in ticks), `Anims.java` (which skill plays which) |
| Screen effects (speed lines, impact frames) | `client/Hud.java`, search for `drawImpact` and `drawSpeedLines`; lower the alpha numbers to make them subtler |

After any change, run `gradlew.bat build` again and copy the new jar into your mods folder.

## 9. How this version was checked

The mod was type-checked against the real decompiled Minecraft 1.21.1 code, using stand-ins for the Fabric API that match Fabric's 1.21.1 signatures. Every method call, argument and constant in all mod files compiles cleanly. Text values the compiler can't check were read directly from Minecraft's code: damage-number fields, dimension, biome and ore formats, loot table and tag folders, and the mob spawn rules used in The Abyss and the Monarchs' Domain. The Domain's biome features were also checked for feature-order cycles, a common cause of crashes in custom dimensions. The 2.3 boss models were checked part-by-part against the vanilla model classes they plug into (every part name those classes look up exists), and previewed with a software renderer before packaging. The 2.7 dungeon layouts were run through a simulation of the layout code (1,200 Gates, 200 of each rank) to check that rooms never overlap and every staircase is walkable, and the new monster models were previewed the same way as the bosses. The 2.8 Abyss monsters were previewed the same way, and the Gate look was checked as a flat mock-up of its textures (not in 3D). The 2.9 Monarch animations were previewed frame by frame from the same keyframe data the game plays, and the Domain sky was checked with a mock-up renderer of the same geometry.

It has not yet been run inside the game. If anything misbehaves, describe what happened, or paste the crash log or red build errors to Claude.

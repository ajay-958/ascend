# Ascend

**An RPG progression mod for Minecraft 1.21.1: levels, classes, dungeons, bosses and two new dimensions.**

You have been chosen as a Player. Level up from E-Rank to National Level, pick a class and learn its skills, clear Gates that open across the world, survive the Penalty Zone, beat your rival, and fight your way through two new dimensions to the Monarchs and the final calamity.

Progression is fast, not grindy: about Lv 10 in your first hour and Lv 25 in an evening or two.

![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-green) ![Fabric](https://img.shields.io/badge/loader-Fabric-blue) ![Version](https://img.shields.io/badge/version-2.42.0-purple) ![License: MIT](https://img.shields.io/badge/license-MIT-yellow)

---

## Screenshots

### The Abyss (Lv 15)
An alien dimension under a permanent aurora, with four surface biomes and glowing caverns below:

![Abyss biomes](docs/images/abyss_biomes.png)

### The Monarchs' Domain (Lv 50)
Floating islands under an eclipse, split into three regions:

![Domain biomes](docs/images/domain_biomes.png)

![Domain skies](docs/images/domain_skies.png)

### Structures to explore in both dimensions

![Dimension structures](docs/images/dimension_structures.png)

### The three Monarch arenas
Each is about 160 blocks across and guarded by a garrison and a Warden:

![Monarch arenas](docs/images/monarch_arenas.png)

### Bosses
The Monarchs (Azgaroth, Sylvara and Aurelion) and the Abyss lair bosses:

![Monarchs](docs/images/monarchs.png)

![Abyss lair bosses](docs/images/abyss_lair_bosses.png)

*These pictures are rendered from the mod's own world generation, structure files and models. In-game screenshots are coming soon.*

---

## Features

**The System**
- Levels, ranks (E, D, C, B, A, S, National Level) and 5 stats: Strength, Agility, Vitality, Intelligence and Sense. Stats have diminishing returns, so no stat breaks the game.
- System windows, an HP/mana HUD, pop-ups and a "LEVEL UP!" splash. The UI changes theme with the dimension you're in.
- Daily Quests, with a Penalty Zone if you skip them.
- Titles, 74 achievements, a Shop and the System Forge.
- Per-player difficulty: Easy, Normal, Hard, Monarch, or Hardcore with one life. Friends on one world can each play at their own difficulty.

**Classes and combat**
- A Job Change at Lv 10 with a trial: Blade Master, Archmage, Assassin or Shadow Sovereign.
- Each class has 3 skills, an ultimate and passives at Lv 40, 60 and 80. The Shadow Sovereign raises defeated monsters into a shadow army.
- Dodge dash, Overdrive, Limit Break, Ruler's Authority, kill combos, anime fight animations and screen effects.

**Gates and dungeons**
- Gates open 120 to 250 blocks away, marked by a beam of light. Enter them to clear multi-room dungeons that end in a boss.
- Red Gates lock you in. Leave a Gate open too long and its monsters break out into the world.
- Parties, world bosses, and a rival hunter, Ren Kurogane, who challenges you as you grow.

**A bigger world**
- **The Overworld:** Mana Ore, Hunter Association offices in villages, abandoned hunter camps, System shrines and Red Moon nights.
- **The Nether and the End:** guarded Demon Castles ruled by the Demon King, plus Shadow Ruins and the Shadow Sanctum in the End.
- **The Abyss (Lv 15):** an alien dimension under a permanent aurora. It has glowing caverns, a monster family for each biome, five lair bosses and rare Forge materials.
- **The Monarchs' Domain (Lv 50):** floating islands under an eclipse. Each region has a huge arena that a Warden guards. Defeat the Warden to wake its Monarch: Azgaroth, Sylvara or Aurelion.
- **The Final Quest:** defeat every great boss to earn the Calamity Key and face Kamish on the Rift Throne.

**Sound and music:** original battle themes for every kind of boss, calm music for the new dimensions, and boss voices. All of it was generated for this mod.

The full list of changes in every version is in [CHANGELOG.md](CHANGELOG.md).

---

## Installing (players)

You need:
- **Minecraft Java 1.21.1** with the **Fabric Loader** (0.16 or newer). TLauncher's "Fabric 1.21.1" version works.
- **Fabric API** for 1.21.1, from [Modrinth](https://modrinth.com/mod/fabric-api) or CurseForge.
- **Java 21.** Minecraft 1.21.1 already uses it.

Steps:
1. Get `ascend-2.42.0.jar` from this repo's **Releases** page, or build it yourself (see below).
2. Open your mods folder. On Windows, press Win+R and type `%appdata%\.minecraft\mods`. Create the `mods` folder if it isn't there.
3. Put `ascend-2.42.0.jar` and the Fabric API jar in that folder. Remove any older `ascend-*.jar`.
4. Start **Fabric 1.21.1** and create a **new world**. The System greets you and asks you to pick a difficulty.

**Servers:** put the same two jars in the server's `mods` folder. Every player also needs both jars.

> Updating? Big updates change world generation, so start a new world after updating.

---

## Building from source

1. Install a **Java 25 JDK** (or newer), for example [Temurin 25](https://adoptium.net). Tick "Set JAVA_HOME" during install. The build tools need Java 25, but the mod itself still runs on Minecraft's Java 21.
2. Clone this repo, or download it as a ZIP from the green **Code** button and unzip it.
3. Open a terminal in the project folder and run:

   **Windows**
   ```
   gradlew --stop
   gradlew clean build
   ```
   **Linux / macOS / WSL**
   ```
   chmod +x gradlew
   ./gradlew clean build
   ```
4. The first build downloads Minecraft and the Fabric tools, which takes 5 to 10 minutes. When it says `BUILD SUCCESSFUL`, the mod is at `build/libs/ascend-2.42.0.jar`. Use that file, not the `-sources` one.

To test without a launcher, run `gradlew runClient`. It starts Minecraft with the mod already loaded.

---

## Controls

Rebind them in **Options > Controls > Key Binds > Ascend**.

| Key | Action |
|---|---|
| **V** | Status window: status, skills, quests, titles, Shop, Forge, Guide, Settings |
| **H** | Hunter's Guide |
| **O** | Achievements |
| **K** (hold) | Skip the tutorial while its tracker is on screen |
| **Left Alt** | Dodge dash |
| **R** | Overdrive (Lv 5) |
| **Z / X / C** | Class skill, second skill (Lv 15), ultimate (Lv 25) |
| **B** | Ruler's Authority (Lv 30) |
| **G** | Shadow Army (Shadow Sovereign) |
| **Tab** | Full info panel |

---

## Getting started

1. **Pick a difficulty** when the System asks. You can change it later in Settings, once per in-game day.
2. **Kill monsters and do the Daily Quest** (V, then Quest) to level up. Every level gives 5 stat points: open V to spend them, or press **Auto**.
3. **Look for beams of light** in the sky. Each one is a Gate. Its rank is shown in its colour, and you get an alert with its direction.
4. **At Lv 10, do your Job Change** (V, then Job Change) and survive the trial to pick a class.
5. **At Lv 15** you get the **Abyss Key**, and **at Lv 50** the **Monarch Key**. Right-click a key to open a gate to that dimension.
6. **Press H** whenever you're unsure. The Hunter's Guide explains everything in the game.

---

## Commands

For everyone:
- `/ascend respec`: refund your stat points.
- `/ascend leave`: leave a normal Gate or the trial.
- `/ascend job reset`: change your class, then take the trial again.

With cheats on (for testing):
- `/ascend level 30`, `/ascend xp 500`, `/ascend gold 5000`
- `/ascend gate C` or `/ascend gate S red`: open a Gate in front of you.
- `/ascend rival`, `/ascend penalty`, `/ascend reset`
- `/ascend config gates|penalty|rival|elites true|false`
- `/ascend config gateInterval <minutes>`, `maxGates <n>`, `breakDays <days>`

---

## Project layout (for modders)

| Path | What's there |
|---|---|
| `src/main/java/com/ascend/` | Game logic: levels and stats (`Formulas.java`), classes (`Job.java`), Gates (`Instances.java`, `DungeonBuilder.java`), the Abyss (`Abyss.java`), the Domain and Monarchs (`Monarchs.java`), guards (`Garrison.java`), the Shop and Forge |
| `src/client/java/com/ascend/client/` | HUD, System windows, skies, animations and screen effects |
| `src/main/resources/assets/ascend/` | Textures, models, sounds, music and language files |
| `src/main/resources/data/ascend/` | World generation, structures, loot tables and tags |

After a change, rebuild and copy the new jar into your mods folder.

---

## License and credits

Made by **Ajay**. Released under the [MIT License](LICENSE). You can use, change and share it, as long as you keep the copyright notice.

All music and sounds in this mod were generated for it. No audio was taken from anime or other games.

*Ascend is a fan-made mod inspired by "solo leveling" anime and manhwa. It is not affiliated with or endorsed by the creators of any anime, or by Mojang or Microsoft.*

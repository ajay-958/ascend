package com.ascend;

/**
 * The four classes you can pick at the Job Change trial (Level 10).
 * Each has 3 skills: A (Z key, from Lv 10), B (X key, from Lv 15), Ultimate (C key, from Lv 25).
 */
public enum Job {
	NONE("none", "None", 0xFFAAAAAA,
			"Reach Level 10 to take the Job Change trial.",
			"",
			new String[]{"-", "-", "-"},
			new String[]{"", "", ""},
			new int[]{0, 0, 0}, new int[]{0, 0, 0}),

	BLADE("blade", "Blade Master", 0xFFFF6B6B,
			"A swordsman who cuts through everything.",
			"+15% attack damage, +10% attack speed",
			new String[]{"Dash Slash", "Thousand Cuts", "Sword Saint Awakening"},
			new String[]{
					"Dash 8 blocks forward, slashing everything in your path.",
					"A flurry of 8 lightning-fast slashes in front of you.",
					"Gauge fills as you land hits. 20 s Awakening: +50% damage, +40% attack speed, slash waves. Fill Burst, press again: Heaven Splitter: Final Form."},
			new int[]{6, 14, 45}, new int[]{15, 30, 60}),

	MAGE("mage", "Archmage", 0xFF7AA8FF,
			"A spellcaster who rains destruction from afar.",
			"+30% max mana, +25% mana regeneration",
			new String[]{"Flame Lance", "Chain Lightning", "Arcane Overflow"},
			new String[]{
					"A beam of fire that pierces your target and sets it ablaze.",
					"Lightning that jumps between up to 5 enemies.",
					"Gauge fills as you land hits. 20 s Awakening: free spells, 3x faster cooldowns, +50% magic damage. Fill Burst, press again: Meteor Storm."},
			new int[]{3, 10, 40}, new int[]{12, 30, 70}),

	ASSASSIN("assassin", "Assassin", 0xFFB07CFF,
			"A shadow that strikes before the enemy can react.",
			"+10% move speed, backstabs deal +80% damage",
			new String[]{"Stealth", "Shadow Step", "Phantom Mode"},
			new String[]{
					"Turn invisible and drop all aggro. Your first hit deals triple damage.",
					"Teleport behind the enemy you are looking at. Next hit is a guaranteed crit.",
					"Gauge fills as you land hits. 20 s Awakening: +35% speed, +40% crit, every hit a backstab. Fill Burst, press again: Phantom Requiem."},
			new int[]{20, 8, 40}, new int[]{25, 20, 55}),

	SHADOW("shadow", "Shadow Sovereign", 0xFF8A5CFF,
			"Commands an army of the dead.",
			"Shadows grow stronger as you level up",
			new String[]{"Arise", "Shadow Exchange", "Monarch's Presence"},
			new String[]{
					"Raise monsters you recently killed as loyal shadow soldiers.",
					"Summon your whole shadow army, or recall it into your shadow.",
					"Gauge fills as you land hits. 20 s Awakening: shadows get Strength II and Speed II, enemies weaken. Fill Burst, press again: Army of the Monarch."},
			new int[]{4, 3, 60}, new int[]{20, 10, 70});

	public final String id;
	public final String displayName;
	public final int color;
	public final String description;
	public final String passive;
	public final String[] skillNames;

	/** Skill icon texture names (textures/gui/skills/<id>.png). */
	public String[] iconIds() {
		return switch (this) {
			case BLADE -> new String[]{"dash_slash", "thousand_cuts", "heaven_splitter"};
			case MAGE -> new String[]{"flame_lance", "chain_lightning", "meteor"};
			case ASSASSIN -> new String[]{"stealth", "shadow_step", "phantom_dance"};
			case SHADOW -> new String[]{"arise", "shadow_exchange", "sovereign_domain"};
			default -> new String[]{"locked", "locked", "locked"};
		};
	}
	public final String[] skillDescriptions;
	public final int[] cooldownSeconds;
	public final int[] manaCosts;

	Job(String id, String displayName, int color, String description, String passive,
		String[] skillNames, String[] skillDescriptions, int[] cooldownSeconds, int[] manaCosts) {
		this.id = id;
		this.displayName = displayName;
		this.color = color;
		this.description = description;
		this.passive = passive;
		this.skillNames = skillNames;
		this.skillDescriptions = skillDescriptions;
		this.cooldownSeconds = cooldownSeconds;
		this.manaCosts = manaCosts;
	}

	public static Job byId(String id) {
		for (Job j : values()) if (j.id.equals(id)) return j;
		return NONE;
	}
}

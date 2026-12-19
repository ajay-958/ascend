package com.ascend;

/**
 * Fight animations. The server picks one when something happens (a skill, a boss move) and tells
 * nearby clients; each client poses that entity's model for {@link #ticks} ticks.
 */
public enum Anim {
	// ---- player skills
	POWER_UP(16),     // Overdrive
	AUTHORITY(32),    // Ruler's Authority: arms rise for 24 ticks, then slam
	LUNGE(12),        // Dash Slash
	FLURRY(34),       // Thousand Cuts
	OVERHEAD(22),     // Heaven Splitter: raise for 12 ticks, then chop
	THRUST(12),       // Flame Lance
	CAST_FORWARD(16), // Chain Lightning
	SKY_CAST(36),     // Meteor: hand up while it falls, point at 32
	CROUCH(12),       // Stealth
	DASH(12),         // Shadow Step
	SPIN(26),         // Phantom Dance
	ARISE(26),        // Arise
	SNAP(12),         // Shadow Exchange
	DOMAIN(30),       // Sovereign's Domain
	// ---- bosses
	SLAM(22),         // raise both arms, smash down at ~55%
	SUMMON(30),       // arms up and wide, trembling
	CAST(24),         // arms forward, channelling
	LEAP(16),         // arms back, legs tucked
	ROAR(28),         // head back, arms out
	// ---- Monarch signature moves
	CLEAVE(26),       // Azgaroth: one huge horizontal greatsword cut
	VOLLEY(30),       // Sylvara: three fast shots while rising
	RADIANCE(30),     // Aurelion: wings wrap, then burst open
	// ---- Gate boss signature moves
	WHIRL(30),        // Goblin Chieftain: club out, two full spins
	REAR(26),         // Spider Queen: abdomen swings under her, web storm
	CHARGE(24),       // Death Knight / Behemoth: levelled blade or lowered horns, a straight charge
	CHOP(26),         // Orc Warlord: Earthsplitter overhead chop
	DIVE(30),         // Vaskar: rise on spread wings, then dive
	// ---- Abyss lair boss signature moves (appended: ids are sent as ordinals)
	BEAM(34),         // Prismara: Prism Beam from the chest core
	ERUPT(32),        // Mycelord Vorr: fists into the ground, roots erupt
	VORTEX(40),       // Nyxeris: Rift Pull, arms and wings flung wide
	STING(22),        // Lumara: the tail stabs forward over the head
	// ---- 2.18 Domain structure guardians
	CHAIN(24),        // Infernal Champion: Chain Hook
	DECREE(30),       // Frozen Regent: Royal Decree
	STARFALL(36);     // Star Oracle: Starfall

	public final int ticks;

	Anim(int ticks) {
		this.ticks = ticks;
	}

	public static Anim byId(int id) {
		Anim[] all = values();
		return id >= 0 && id < all.length ? all[id] : null;
	}
}

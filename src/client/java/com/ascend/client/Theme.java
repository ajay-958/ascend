package com.ascend.client;

import com.ascend.Ascend;
import com.ascend.Formulas;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * 2.37: the System window's look changes with where you are. Same layout everywhere; the colours, background tint,
 * corner ornaments, emblem and (in some places) a quiet animated backdrop change.
 */
public record Theme(String id, String name, int accent, int trim, int bgTop, int bgBot, int text, int muted, Fx fx) {

	public enum Fx { NONE, EMBERS, STARS, BUBBLES, SMOKE, CRACKS, ASH }

	public static final Theme SYSTEM = new Theme("system", "System", 0xFF4FC3F7, 0xFFA8E6FF, 0x0E1D36, 0x050A14, 0xFFE8F4FF, 0xFF9AA8B8, Fx.NONE);
	public static final Theme EMBER = new Theme("ember", "Ember", 0xFFFF8A3D, 0xFFFFD27A, 0x2A1309, 0x0C0503, 0xFFFFF1E4, 0xFFC4A690, Fx.EMBERS);
	public static final Theme VOID = new Theme("void", "Void", 0xFFC77DFF, 0xFFF0E0FF, 0x1B0F33, 0x07040F, 0xFFF5EDFF, 0xFFAA9EC4, Fx.STARS);
	public static final Theme TIDE = new Theme("tide", "Deep Tide", 0xFF2EE6C8, 0xFF9FFFF0, 0x06262A, 0x020A0D, 0xFFE6FFFB, 0xFF8FB8B2, Fx.BUBBLES);
	public static final Theme SHADOW = new Theme("shadow", "Shadow", 0xFF9B5CFF, 0xFFE8C468, 0x160C25, 0x050309, 0xFFEFE7FF, 0xFFA69DBA, Fx.SMOKE);
	public static final Theme CALAMITY = new Theme("calamity", "Calamity", 0xFFFF2E4D, 0xFFFF9A5C, 0x22060A, 0x080102, 0xFFFFE9EB, 0xFFC4979E, Fx.CRACKS);
	public static final Theme RED_MOON = new Theme("redmoon", "Red Moon", 0xFFFF4A4A, 0xFFFFB0A0, 0x260909, 0x0A0202, 0xFFFFECE8, 0xFFC49C98, Fx.ASH);

	/** A Gate dungeon takes the gate's rank colour. */
	static Theme gate(int color) {
		int c = color & 0xFFFFFF;
		return new Theme("gate", "Gate", 0xFF000000 | c, 0xFF000000 | Ui.lighten(c, 0.55f),
				Ui.mix(0x141A22, c, 0.16f), Ui.mix(0x05070A, c, 0.06f), 0xFFF2F4F8, 0xFF000000 | Ui.mix(0x9AA2AE, c, 0.25f), Fx.NONE);
	}

	/** The theme for the player's current place. */
	public static Theme now() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return SYSTEM;
		ResourceLocation dim = mc.level.dimension().location();
		if (dim.getNamespace().equals("minecraft")) {
			return switch (dim.getPath()) {
				case "the_nether" -> EMBER;
				case "the_end" -> VOID;
				default -> ClientState.redMoon ? RED_MOON : SYSTEM;
			};
		}
		if (dim.getNamespace().equals(Ascend.MOD_ID)) {
			switch (dim.getPath()) {
				case "abyss" -> { return TIDE; }
				case "monarchs_domain" -> { return SHADOW; }
				case "rift_throne" -> { return CALAMITY; }
				case "dungeon" -> {
					var t = ClientState.inst;
					if (t != null && t.getString("kind").equals("GATE")) return gate(Formulas.gateColor(Math.min(5, t.getInt("rank")), t.getBoolean("red")));
					if (t != null && t.getString("kind").equals("PENALTY")) return RED_MOON;
					return gate(0xFFB07CFF);
				}
				default -> { }
			}
		}
		return SYSTEM;
	}

	ResourceLocation corner(char layer) {
		return Ascend.id("textures/gui/theme/corner_" + id + "_" + layer + ".png");
	}

	ResourceLocation emblem() {
		return Ascend.id("textures/gui/theme/emblem_" + id + ".png");
	}
}

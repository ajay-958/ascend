package com.ascend.client;

import com.ascend.PlayerData;
import com.ascend.Tutorial;
import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 2.28: Ascend settings, saved per player with your character (so they follow you to a server).
 * Screen effects strength, heartbeat sound, camera shake, slow motion, the tutorial tracker, the skill bar,
 * and skip / restart the System Tutorial.
 */
public class SettingsScreen extends FitScreen {
	private static final int W = 300, H = 282, ROW = 22;
	private final int BLUE = theme.accent(), WHITE = theme.text(), GREY = theme.muted();
	private static final String[] FX = {"Off", "Low", "Medium", "High"};
	private final Screen parent;
	private int left, top;
	private boolean confirmSkip;

	public SettingsScreen(Screen parent) {
		super(Component.literal("Ascend Settings"));
		this.parent = parent;
	}

	private record Row(String label, String help) {}

	private static final Row[] ROWS = {
			new Row("Screen effects", "Dodge/crit flashes, edge glows, impact frames"),
			new Row("Heartbeat sound", "Under 25% health"),
			new Row("Camera shake", "Big hits, slams, explosions"),
			new Row("Slow motion", "Perfect Dodge and boss kills"),
			new Row("Tutorial tracker", "The step on the right of the screen"),
			new Row("Skill bar", "Next to the hotbar"),
			new Row("Ascend music", "Boss fights, Gates and special places"),
	};
	private static final int[] FLAGS = {0, PlayerData.OPT_NO_HEARTBEAT, PlayerData.OPT_NO_SHAKE, PlayerData.OPT_NO_SLOWMO,
			PlayerData.OPT_HIDE_TUTORIAL, PlayerData.OPT_HIDE_SKILLBAR, PlayerData.OPT_NO_MUSIC};

	private static String value(int row) {
		PlayerData d = ClientState.d;
		if (row == 0) return FX[Math.max(0, Math.min(3, d.fxLevel))];
		return d.option(FLAGS[row]) ? "On" : "Off";
	}

	private void cycle(int row) {
		PlayerData d = ClientState.d;
		if (row == 0) {
			d.fxLevel = (d.fxLevel + 1) % 4; // shown at once; the server confirms with the next sync
			ClientPlayNetworking.send(new Payloads.SetOption(0, d.fxLevel));
		} else {
			d.options ^= FLAGS[row];
			ClientPlayNetworking.send(new Payloads.SetOption(1, d.options));
		}
		rebuild();
	}

	private void rebuild() {
		clearWidgets();
		init();
	}

	@Override
	protected void init() {
		fit(W, H);
		left = (vw - W) / 2;
		top = (vh - H) / 2;
		for (int i = 0; i < ROWS.length; i++) {
			final int row = i;
			addRenderableWidget(new Ui.SysButton(left + W - 82, top + 30 + i * ROW, 70, 16, value(i), () -> cycle(row), BLUE, false));
		}
		int y = top + 30 + ROWS.length * ROW + 8;
		PlayerData d = ClientState.d;
		if (d.tutStep < Tutorial.DONE) {
			addRenderableWidget(new Ui.SysButton(left + W - 122, y, 110, 16, confirmSkip ? "Really skip?" : "Skip tutorial", () -> {
				if (confirmSkip) {
					ClientPlayNetworking.send(new Payloads.SetOption(2, 0));
					confirmSkip = false;
				} else confirmSkip = true;
				rebuild();
			}, BLUE, false));
		} else {
			addRenderableWidget(new Ui.SysButton(left + W - 122, y, 110, 16, "Restart tutorial", () -> {
				ClientPlayNetworking.send(new Payloads.SetOption(2, 1));
				rebuild();
			}, BLUE, false));
		}
		// 2.39 difficulty
		int dc = d.difficulty < 0 ? BLUE : com.ascend.Difficulty.COLORS[Math.min(3, d.difficulty)];
		addRenderableWidget(new Ui.SysButton(left + W - 122, y + 24, 110, 16, d.hardcore ? "Hardcore (locked)" : "Change...",
				() -> Minecraft.getInstance().setScreen(new DifficultyScreen(this)), dc, false));
		addRenderableWidget(new Ui.SysButton(left + W - 62, top + H - 22, 52, 14, "Done", this::onClose, BLUE, false));
	}

	@Override
	public void tick() {
		// the server's sync can change things (tutorial skipped/finished): keep the buttons in step
		if (ClientState.d.tutStep < Tutorial.DONE != hasSkipButton) {
			hasSkipButton = !hasSkipButton;
			rebuild();
		}
	}

	private boolean hasSkipButton = ClientState.d.tutStep < Tutorial.DONE;

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		Ui.window(g, font, left, top, W, H);
	}

	@Override
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderScaled(g, mouseX, mouseY, partialTick);
		Ui.glowText(g, font, "SETTINGS", left + W / 2, top + 8, BLUE);
		for (int i = 0; i < ROWS.length; i++) {
			int y = top + 30 + i * ROW;
			g.drawString(font, ROWS[i].label(), left + 12, y + 1, WHITE);
			g.drawString(font, ROWS[i].help(), left + 12, y + 11, GREY);
		}
		int y = top + 30 + ROWS.length * ROW + 8;
		PlayerData d = ClientState.d;
		String tut = d.tutStep >= Tutorial.DONE ? (d.tutSkipped ? "Tutorial: skipped" : "Tutorial: complete")
				: "Tutorial: step " + (d.tutStep + 1) + " of " + Tutorial.DONE;
		g.drawString(font, tut, left + 12, y + 4, WHITE);
		String diff = d.difficulty < 0 ? "not chosen" : (d.hardcore ? "Hardcore" : com.ascend.Difficulty.NAMES[Math.min(3, d.difficulty)]);
		g.drawString(font, "Difficulty: " + diff, left + 12, y + 28, d.difficulty < 0 ? WHITE : com.ascend.Difficulty.COLORS[Math.min(3, d.difficulty)]);
		g.drawString(font, "Keys: Options > Controls > Key Binds > Ascend", left + 12, top + H - 19, GREY);
	}

	@Override
	protected void finishClose() {
		Minecraft.getInstance().setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}

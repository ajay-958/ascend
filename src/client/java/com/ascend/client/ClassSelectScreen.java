package com.ascend.client;

import com.ascend.Job;
import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pick your class. Choosing one starts the Job Change trial. */
public class ClassSelectScreen extends FitScreen {
	private static final Job[] JOBS = {Job.BLADE, Job.MAGE, Job.ASSASSIN, Job.SHADOW};
	private static final int CARD_W = 170, CARD_H = 122, GAP = 8;
	private int left, top;

	public ClassSelectScreen() {
		super(Component.literal("Job Change"));
	}

	@Override
	protected void init() {
		int totalW = CARD_W * 2 + GAP, totalH = CARD_H * 2 + GAP + 24;
		fit(totalW + 8, totalH + 44);
		left = (vw - totalW) / 2;
		top = (vh - totalH) / 2 + 20;
		for (int i = 0; i < JOBS.length; i++) {
			Job job = JOBS[i];
			int x = left + (i % 2) * (CARD_W + GAP), y = top + (i / 2) * (CARD_H + GAP);
			addRenderableWidget(new Ui.SysButton(x + 10, y + CARD_H - 24, CARD_W - 20, 18, "Choose " + job.displayName, () -> {
				ClientPlayNetworking.send(new Payloads.ChooseJob(job.id));
				onClose();
			}, job.color, false));
		}
		addRenderableWidget(new Ui.SysButton(vw / 2 - 40, top + CARD_H * 2 + GAP + 6, 80, 18, "Back",
				() -> minecraft.setScreen(new StatusScreen()), theme.accent(), false));
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		for (int i = 0; i < JOBS.length; i++) {
			Job job = JOBS[i];
			int x = left + (i % 2) * (CARD_W + GAP), y = top + (i / 2) * (CARD_H + GAP);
			boolean hover = mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
			Ui.panel(g, x, y, CARD_W, CARD_H, job.color, hover ? 1f : 0.85f);
			if (hover) g.fillGradient(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, (0x30 << 24) | (job.color & 0xFFFFFF), 0);
		}
	}

	@Override
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderScaled(g, mouseX, mouseY, partialTick);
		g.drawCenteredString(font, Component.literal("[JOB CHANGE QUEST] Choose your class").withStyle(ChatFormatting.BOLD), width / 2, top - 30, 0xFFB07CFF);
		g.drawCenteredString(font, "You will be taken to the Temple of Trials. Survive 3 waves to awaken.", width / 2, top - 16, theme.muted());
		for (int i = 0; i < JOBS.length; i++) {
			Job job = JOBS[i];
			int x = left + (i % 2) * (CARD_W + GAP) + 8, y = top + (i / 2) * (CARD_H + GAP) + 7;
			g.drawString(font, Component.literal(job.displayName).withStyle(ChatFormatting.BOLD), x, y, job.color);
			g.drawWordWrap(font, Component.literal(job.description), x, y + 12, CARD_W - 16, 0xFFFFFFFF);
			g.drawWordWrap(font, Component.literal(job.passive), x, y + 34, CARD_W - 16, 0xFF9FDFFF);
			for (int s = 0; s < 3; s++) {
				String key = s == 0 ? "Z" : s == 1 ? "X" : "C";
				String icon = job.iconIds()[s];
				Ui.drawIcon(g, icon, x, y + 54 + s * 11, 10, 1f);
				g.drawString(font, key + ": " + job.skillNames[s], x + 13, y + 55 + s * 11, theme.muted());
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}

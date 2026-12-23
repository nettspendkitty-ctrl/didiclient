package dev.didiclient.client.hud;

import dev.didiclient.client.gui.Buddy;
import dev.didiclient.client.gui.HudEditScreen;
import dev.didiclient.client.gui.Sunset;
import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.module.Setting;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** A small panel with names on the left and values on the right. It hides while there is nothing to tell. */
public class InfoHud extends HudModule {
	/** With an empty value it is a title. */
	public record Line(String name, String value) {
	}

	private static final int LINE = 11;
	private static final int PAD = 7;
	private final BooleanSupplier shown;
	private final Supplier<List<Line>> lines;
	private final List<Line> example;

	public InfoHud(String id, String name, String description, BooleanSupplier shown,
			Supplier<List<Line>> lines, List<Line> example, Setting... settings) {
		super(id, name, description, Category.SKYBLOCK, true, true, 0, 0, settings);
		this.shown = shown;
		this.lines = lines;
		this.example = example;
	}

	private List<Line> lines() {
		if (this.shown.getAsBoolean()) return this.lines.get();
		return Minecraft.getInstance().gui.screen() instanceof HudEditScreen ? this.example : List.of();
	}

	@Override
	public boolean visible() {
		return !this.lines().isEmpty();
	}

	/** Panels with a title have room for a buddy who walks on them. */
	private static int head(List<Line> lines) {
		return !lines.isEmpty() && lines.getFirst().value.isEmpty() ? Buddy.HEIGHT - 1 : 0;
	}

	@Override
	public int width() {
		int widest = 70;
		for (Line line : this.lines()) widest = Math.max(widest, Theme.width(line.name) + (line.value.isEmpty() ? 0 : Theme.width(line.value) + 12));
		// In steps, so it does not twitch with every digit.
		return (widest + PAD * 2 + 15) / 16 * 16;
	}

	@Override
	public int height() {
		List<Line> lines = this.lines();
		return lines.size() * LINE + PAD * 2 - 3 + head(lines);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, int x, int y) {
		List<Line> lines = this.lines();
		if (lines.isEmpty()) return;
		int w = this.width();
		int head = head(lines);
		int h = this.height() - head;
		int top = y + head;
		Sunset.framed(g, x, top, w, h);

		if (head > 0) {
			// Back and forth along the edge.
			boolean walking = Modules.ANIMATIONS.enabled();
			int path = w - Buddy.WIDTH - 6;
			int at = walking ? (int) (Util.getMillis() / 45 % (path * 2L)) : path;
			Buddy.draw(g, x + 3 + (at > path ? path * 2 - at : at), y, 1, walking);
		}

		int titles = head > 0 ? LINE : 0;
		if (lines.size() * LINE > titles) Sunset.tile(g, x + 3, top + 3 + titles, w - 6, h - 6 - titles);
		int lineY = top + PAD;

		for (Line line : lines) {
			if (line.value.isEmpty()) {
				Theme.text(g, line.name, x + PAD, lineY - 1, Theme.pick(Theme.CREAM, Theme.INK));
			} else {
				boolean ready = line.value.equals("Ready");
				Theme.text(g, line.name, x + PAD, lineY, Theme.muted());
				Theme.text(g, line.value, x + w - PAD - Theme.width(line.value), lineY, ready ? Theme.accent() : Theme.text());
			}

			lineY += LINE;
		}
	}
}

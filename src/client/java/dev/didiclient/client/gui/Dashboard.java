package dev.didiclient.client.gui;

import dev.didiclient.client.skyblock.Session;
import dev.didiclient.client.skyblock.SkyBlock;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** What you are earning on SkyBlock: a full page in the normal menu, and a small panel in the dropdown one. */
public final class Dashboard {
	private static final int TILE_H = 42;
	private static final int GAP = 12;
	private static final int STATUS_H = 32;
	private static final int BUTTON_W = 44;
	private static final int BAR = 8;
	private static final int LINE = 14;
	static final int SMALL_HEIGHT = 5 + LINE * 4 + 15;

	/** Whether the graph shows experience instead of coins. */
	private static boolean graphXp;

	private final Map<Object, Anim> anims = new HashMap<>();

	private Anim anim(Object key) {
		return this.anims.computeIfAbsent(key, _ -> new Anim(0));
	}

	/** Short enough to read at a glance: 950, 12.3K, 4.56M. */
	public static String number(double value) {
		if (Double.isNaN(value)) return "-";
		if (value < 999.5) return String.valueOf(Math.round(value));
		if (value < 999_950) return String.format(Locale.ROOT, "%.1fK", value / 1e3);
		if (value < 999_995_000) return String.format(Locale.ROOT, "%.2fM", value / 1e6);
		return String.format(Locale.ROOT, "%.2fB", value / 1e9);
	}

	/** Numbers count up to their new value. */
	private String rolling(String key, double value) {
		return number(Double.isNaN(value) ? value : this.anim(key).to((float) value, 10));
	}

	void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, int mouseX, int mouseY) {
		Session session = SkyBlock.session();
		int tile = (w - GAP * 2) / 3;
		this.tile(g, "Coins/h", this.rolling("Coins/h", session.coinsPerHour()), x, y, tile, mouseX, mouseY, !graphXp);
		this.tile(g, "XP/h", this.rolling("XP/h", session.xpPerHour()), x + tile + GAP, y, tile, mouseX, mouseY, graphXp);
		this.tile(g, "Session", SkyBlock.time(session.active()), x + (tile + GAP) * 2, y, tile, -1, -1, false);

		// These stand right on the background, so not everything is a box.
		int gap = GAP + Math.min(6, Math.max(0, h - 180) / 8);
		int totalsY = y + TILE_H + gap;
		this.total(g, "Purse", SkyBlock.purse(), x, totalsY, tile);
		this.total(g, "Earned", session.coins(), x + tile + GAP, totalsY, tile);
		this.total(g, "XP", session.xp(), x + (tile + GAP) * 2, totalsY, tile);

		int graphY = totalsY + 8 + gap;
		int statusY = y + h - STATUS_H;
		this.graph(g, session, x, graphY, w, statusY - gap - graphY);

		Theme.box(g, x, statusY, w, STATUS_H, 3, Theme.card());
		int textW = w - BUTTON_W - 24;
		Theme.fitted(g, SkyBlock.skillLine(), x + 8, statusY + 7, textW, Theme.text());
		Theme.fitted(g, SkyBlock.place(), x + 8, statusY + 18, textW, Theme.muted());
		this.button(g, x + w - BUTTON_W - 8, statusY + 8, BUTTON_W, 16, mouseX, mouseY);
	}

	private void total(GuiGraphicsExtractor g, String label, double amount, int x, int y, int w) {
		String value = this.rolling(label, amount);
		int valueW = Math.min(Theme.width(value), w / 2);
		Theme.fitted(g, label, x + 8, y, w - valueW - 20, Theme.muted());
		Theme.fitted(g, value, x + w - 8 - valueW, y, valueW, Theme.text());
	}

	private void tile(GuiGraphicsExtractor g, String label, String value, int x, int y, int w, int mouseX, int mouseY, boolean picked) {
		float hover = this.anim("over " + label).to(Theme.inside(mouseX, mouseY, x, y, w, TILE_H), 16);
		float on = this.anim("on " + label).to(picked, 16);
		Theme.box(g, x, y, w, TILE_H, 3, Theme.mix(Theme.card(), Theme.cardHover(), hover));
		if (on > 0) g.fill(x + w / 2 - Math.round((w / 2f - 8) * on), y + TILE_H - 2, x + w / 2 + Math.round((w / 2f - 8) * on), y + TILE_H - 1, Theme.accent());
		Theme.fitted(g, label, x + 8, y + 7, w - 16, Theme.muted());
		g.pose().pushMatrix();
		g.pose().translate(x + 8, y + 20);
		g.pose().scale(2);
		Theme.fitted(g, value, 0, 0, (w - 14) / 2, picked ? Theme.accent() : Theme.text());
		g.pose().popMatrix();
	}

	private void graph(GuiGraphicsExtractor g, Session session, int x, int y, int w, int h) {
		Theme.box(g, x, y, w, h, 3, Theme.card());
		int count = (w - 16) / BAR;
		double[] rates = session.graph(graphXp, count);
		double most = 0;
		for (double rate : rates) most = Math.max(most, rate);
		String title = (graphXp ? "XP/h" : "Coins/h") + ", last " + count * Session.BAR_MILLIS / 60_000 + " minutes";
		String top = most == 0 ? "" : "Best " + number(most);
		int topW = Math.min(Theme.width(top), w / 3);
		Theme.fitted(g, title, x + 8, y + 8, w - topW - 24, Theme.muted());
		Theme.fitted(g, top, x + w - 8 - topW, y + 8, topW, Theme.muted());
		int ground = y + h - 8;
		g.fill(x + 8, ground, x + 8 + count * BAR, ground + 1, Theme.track());

		if (most == 0) {
			Theme.centered(g, graphXp ? "Gain some skill XP to fill this" : "Earn some coins to fill this", x + w / 2, y + h / 2, w - 24, Theme.muted());
			Buddy.draw(g, x + 8, ground - Buddy.HEIGHT, 1, false);
			return;
		}

		int room = ground - y - 20 - Buddy.HEIGHT;
		int height = 0;

		for (int i = 0; i < rates.length; i++) {
			height = (int) Math.round(rates[i] / most * room);
			// The newest bar is the brightest.
			int color = i == rates.length - 1 ? Theme.accentLight() : Theme.mix(Theme.track(), Theme.accent(), 0.45f + 0.55f * i / rates.length);
			g.fill(x + 8 + i * BAR, ground - height, x + 8 + (i + 1) * BAR - 1, ground, color);
		}

		// A buddy stands on the newest bar, and glides along as it grows.
		int left = x + 8 + Math.round(this.anim("buddy x").to((rates.length - 1) * BAR, 8)) + (BAR - Buddy.WIDTH) / 2;
		int feet = Math.round(this.anim("buddy y").to(height, 8));
		Buddy.draw(g, Math.clamp(left, x + 4, x + w - Buddy.WIDTH - 4), ground - feet - Buddy.HEIGHT, 1, true);
	}

	private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int mouseX, int mouseY) {
		float hover = this.anim("reset").to(Theme.inside(mouseX, mouseY, x, y, w, h), 16);
		Theme.box(g, x, y, w, h, 2, Theme.mix(Theme.cardHover(), Theme.track(), hover));
		Theme.centered(g, "Reset", x + w / 2, y + (h - 8) / 2, w - 8, Theme.text());
	}

	void click(double mx, double my, int x, int y, int w, int h) {
		int tile = (w - GAP * 2) / 3;

		if (Theme.inside(mx, my, x, y, tile * 2 + GAP, TILE_H)) {
			graphXp = mx >= x + tile + GAP / 2;
			Theme.clickSound();
		} else if (Theme.inside(mx, my, x + w - BUTTON_W - 8, y + h - STATUS_H + 8, BUTTON_W, 16)) {
			SkyBlock.reset();
			Theme.clickSound();
		}
	}

	void drawSmall(GuiGraphicsExtractor g, int x, int y, int w, int mouseX, int mouseY) {
		Session session = SkyBlock.session();
		String[][] lines = {
				{"Coins/h", this.rolling("Coins/h", session.coinsPerHour())},
				{"XP/h", this.rolling("XP/h", session.xpPerHour())},
				{"Purse", this.rolling("Purse", SkyBlock.purse())},
				{"Session", SkyBlock.time(session.active())}};
		int lineY = y + 5;

		for (String[] line : lines) {
			int valueW = Math.min(Theme.width(line[1]), w / 2);
			Theme.fitted(g, line[0], x + 9, lineY, w - valueW - 24, Theme.muted());
			Theme.fitted(g, line[1], x + w - 9 - valueW, lineY, valueW, Theme.text());
			lineY += LINE;
		}

		this.button(g, x + 3, lineY - 1, w - 6, 14, mouseX, mouseY);
	}

	void clickSmall(double mx, double my, int x, int y, int w) {
		if (!Theme.inside(mx, my, x + 3, y + 4 + LINE * 4, w - 6, 14)) return;
		SkyBlock.reset();
		Theme.clickSound();
	}
}

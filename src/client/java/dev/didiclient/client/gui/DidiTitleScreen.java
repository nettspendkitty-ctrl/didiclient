package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** The themed main menu. It is still a TitleScreen, so code that looks for one keeps working. */
public class DidiTitleScreen extends TitleScreen {
	private static final int BUTTON_W = 160;
	private static final int BUTTON_H = 20;

	/** GUI units per layout unit. Everything here, buttons included, is placed in layout units. */
	private float scale = 1;
	private long opened;
	private long hopped;

	private static final int NEEDED_W = 300;
	private static final int NEEDED_H = 214;

	static float scale() {
		return Scale.fit(NEEDED_W, NEEDED_H, Modules.MAIN_SIZE.get());
	}

	public static int sizeLimit() {
		return Scale.limit(NEEDED_W, NEEDED_H);
	}

	private int layoutWidth() {
		return (int) (this.width / this.scale);
	}

	private int layoutHeight() {
		return (int) (this.height / this.scale);
	}

	private int buddyX() {
		return (this.layoutWidth() - Buddy.WIDTH * 4) / 2;
	}

	private int buddyY() {
		return Math.max(10, this.layoutHeight() / 2 - 98);
	}

	@Override
	protected void init() {
		this.scale = scale();
		int x = (this.layoutWidth() - BUTTON_W) / 2;
		int y = this.buddyY() + 78;
		int half = (BUTTON_W - 4) / 2;
		int step = BUTTON_H + 4;

		this.addRenderableWidget(new FlatButton(x, y, BUTTON_W, BUTTON_H, Component.translatable("menu.singleplayer"), true,
				_ -> this.minecraft.gui.setScreen(new SelectWorldScreen(this))));
		// Same rules as vanilla: warn about online play once, and stay off for accounts that may not use it.
		this.addRenderableWidget(new FlatButton(x, y + step, BUTTON_W, BUTTON_H, Component.translatable("menu.multiplayer"), false,
				_ -> this.minecraft.gui.setScreen(this.minecraft.options.skipMultiplayerWarning
						? new JoinMultiplayerScreen(this) : new SafetyScreen(this)))).active = this.minecraft.allowsMultiplayer();
		this.addRenderableWidget(new FlatButton(x, y + step * 2, BUTTON_W, BUTTON_H, Component.literal("Didi Client"), false,
				_ -> this.minecraft.gui.setScreen(MenuScreen.open(this))));
		this.addRenderableWidget(new FlatButton(x, y + step * 3, half, BUTTON_H, Component.translatable("menu.options"), false,
				_ -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options))));
		this.addRenderableWidget(new FlatButton(x + half + 4, y + step * 3, half, BUTTON_H, Component.translatable("menu.quit"), false,
				_ -> this.minecraft.stop()));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		TitleBackdrop.draw(g, this.width, this.height);
	}

	@Override
	public void removed() {
		super.removed();
		this.opened = 0;
	}

	/** The entrance starts once the loading screen is out of the way. */
	private long opened() {
		if (this.opened == 0 || this.minecraft.gui.overlay() != null) this.opened = Util.getMillis();
		return this.opened;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		if (this.scale != scale()) this.rebuildWidgets();
		g.pose().pushMatrix();
		g.pose().scale(this.scale);
		this.extractLayout(g, (int) (mouseX / this.scale), (int) (mouseY / this.scale), delta);
		g.pose().popMatrix();
	}

	private void extractLayout(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		long opened = this.opened();
		int index = 0;

		// Not calling super: TitleScreen would draw the vanilla logo and splash.
		for (var child : this.children()) {
			if (!(child instanceof FlatButton button)) continue;
			float slide = 1 - Anim.overshoot(Anim.progress(opened, 350 + index * 70, 450));
			g.pose().pushMatrix();
			g.pose().translate((index % 2 == 0 ? -1 : 1) * slide * this.layoutWidth(), 0);
			button.extractRenderState(g, mouseX, mouseY, delta);
			g.pose().popMatrix();
			index++;
		}

		int buddyX = this.buddyX();
		int buddyY = this.buddyY();
		float drop = (1 - Anim.bounce(Anim.progress(opened, 0, 800))) * -(buddyY + 60);
		float hop = Anim.progress(this.hopped, 0, 450);
		float lift = -4 * hop * (1 - hop) * 22;
		Buddy.drawWatching(g, buddyX, buddyY + Math.round(drop + lift), 4, mouseX, mouseY);
		this.title(g, opened);

		String copyright = "Copyright Mojang AB";
		int half = this.layoutWidth() / 2 - 8;
		int copyrightW = Math.min(Theme.width(copyright), half);
		Theme.fitted(g, "Minecraft " + SharedConstants.getCurrentVersion().name(), 4, this.layoutHeight() - 11, half, Theme.pick(Theme.CREAM, Theme.INK));
		Theme.fitted(g, copyright, this.layoutWidth() - copyrightW - 4, this.layoutHeight() - 11, copyrightW, Theme.pick(Theme.CREAM, Theme.INK));
	}

	/** Each letter pops in on its own, then rides a slow wave. */
	private void title(GuiGraphicsExtractor g, long opened) {
		String title = "Didi Client";
		int plainWidth = title.chars().map(letter -> Theme.width(Character.toString(letter))).sum();
		// Twice the normal size, or less for a font too wide for the window.
		float full = Math.min(2, (this.layoutWidth() - 20f) / Math.max(1, plainWidth));
		float x = (this.layoutWidth() - plainWidth * full) / 2;

		for (int i = 0; i < title.length(); i++) {
			String letter = title.substring(i, i + 1);
			float size = full * Anim.overshoot(Anim.progress(opened, 250 + i * 35, 350));
			double wave = Modules.ANIMATIONS.enabled() ? Math.sin(Util.getMillis() / 350.0 + i * 0.6) * 1.5 : 0;
			int letterWidth = Theme.width(letter);

			if (size > 0.01f) {
				g.pose().pushMatrix();
				g.pose().translate(x + letterWidth * full / 2, this.buddyY() + 57 + (float) wave);
				g.pose().scale(size);
				g.pose().translate(-letterWidth / 2f, -4);
				Theme.text(g, letter, 1, 1, 0x50000000);
				Theme.text(g, letter, 0, 0, i < 4 ? Theme.accent() : Theme.text());
				g.pose().popMatrix();
			}

			x += letterWidth * full;
		}
	}

	/** Poke the buddy and it hops. */
	@Override
	public boolean mouseClicked(MouseButtonEvent screenEvent, boolean doubleClick) {
		MouseButtonEvent event = new MouseButtonEvent(screenEvent.x() / this.scale, screenEvent.y() / this.scale, screenEvent.buttonInfo());

		if (Theme.inside(event.x(), event.y(), this.buddyX(), this.buddyY(), Buddy.WIDTH * 4, Buddy.HEIGHT * 4)) {
			this.hopped = Util.getMillis();
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}
}

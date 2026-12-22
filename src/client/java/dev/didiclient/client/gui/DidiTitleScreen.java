package dev.didiclient.client.gui;

import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/** The themed main menu. It is still a TitleScreen, so code that looks for one keeps working. */
public class DidiTitleScreen extends TitleScreen {
	private static final int BUTTON_W = 160;
	private static final int BUTTON_H = 20;

	private int buddyY() {
		return Math.max(12, this.height / 2 - 98);
	}

	@Override
	protected void init() {
		int x = (this.width - BUTTON_W) / 2;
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
				_ -> this.minecraft.gui.setScreen(new MenuScreen(this))));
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
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		// Not calling super: TitleScreen would draw the vanilla logo and splash.
		for (var child : this.children()) {
			if (child instanceof FlatButton button) button.extractRenderState(g, mouseX, mouseY, delta);
		}

		Buddy.draw(g, (this.width - Buddy.WIDTH * 4) / 2, this.buddyY(), 4, false);

		g.pose().pushMatrix();
		g.pose().translate(this.width / 2f, this.buddyY() + 50);
		g.pose().scale(2);
		Theme.centered(g, "Didi Client", 0, 0, Theme.text());
		g.pose().popMatrix();

		String copyright = "Copyright Mojang AB";
		Theme.text(g, "Minecraft " + SharedConstants.getCurrentVersion().name(), 4, this.height - 11, Theme.CREAM);
		Theme.text(g, copyright, this.width - Theme.width(copyright) - 4, this.height - 11, Theme.CREAM);
	}
}

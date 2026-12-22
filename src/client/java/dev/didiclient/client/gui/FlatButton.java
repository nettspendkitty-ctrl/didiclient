package dev.didiclient.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A normal Minecraft button (keyboard and narrator support included) painted in the theme. */
public class FlatButton extends Button {
	private final boolean primary;

	public FlatButton(int x, int y, int width, int height, Component message, boolean primary, OnPress onPress) {
		super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
		this.primary = primary;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		boolean lit = this.active && this.isHoveredOrFocused();
		int fill = this.primary ? (lit ? Theme.ACCENT_DARK : Theme.ACCENT) : (lit ? Theme.cardHover() : Theme.card());
		if (this.isFocused()) Theme.box(g, this.getX() - 1, this.getY() - 1, this.width + 2, this.height + 2, Theme.text());
		Theme.box(g, this.getX(), this.getY(), this.width, this.height, fill);
		Theme.centered(g, this.getMessage().getString(), this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2,
				!this.active ? Theme.muted() : this.primary ? Theme.INK : Theme.text());
	}
}

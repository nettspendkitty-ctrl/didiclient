package dev.didiclient.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A normal Minecraft button (keyboard and narrator support included) painted in the theme. */
public class FlatButton extends Button {
	private final boolean primary;
	private final Anim hover = new Anim(0);

	public FlatButton(int x, int y, int width, int height, Component message, boolean primary, OnPress onPress) {
		super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
		this.primary = primary;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		float lit = this.hover.to(this.active && this.isHoveredOrFocused(), 16);
		int grow = Math.round(lit * 3);
		int x = this.getX() - grow;
		int y = this.getY();
		int w = this.width + grow * 2;
		int fill = this.primary ? Theme.mix(Theme.accent(), Theme.accentLight(), lit) : Theme.mix(Theme.card(), Theme.cardHover(), lit);

		Theme.box(g, x, y + 2, w, this.height, 3, 0x40000000);
		if (this.isFocused()) Theme.box(g, x - 1, y - 1, w + 2, this.height + 2, 3, Theme.text());
		Theme.box(g, x, y, w, this.height, 3, fill);

		if (!this.primary && lit > 0) {
			// An accent underline grows out from the middle.
			int half = Math.round(lit * (w / 2f - 8));
			g.fill(x + w / 2 - half, y + this.height - 2, x + w / 2 + half, y + this.height - 1, Theme.accent());
		}

		Theme.centered(g, this.getMessage().getString(), x + w / 2, y + (this.height - 8) / 2, this.width - 8,
				!this.active ? Theme.muted() : this.primary ? Theme.INK : Theme.text());
	}
}

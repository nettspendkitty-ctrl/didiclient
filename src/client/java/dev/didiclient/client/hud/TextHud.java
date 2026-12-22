package dev.didiclient.client.hud;

import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.module.Setting;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A one-line readout with an accent stripe. */
public class TextHud extends HudModule {
	private final Function<Minecraft, String> value;

	public TextHud(String id, String name, String description, boolean enabled, double fx, double fy,
			Function<Minecraft, String> value, Setting... settings) {
		super(id, name, description, enabled, fx, fy, settings);
		this.value = value;
	}

	private String value() {
		return this.value.apply(Minecraft.getInstance());
	}

	@Override
	public int width() {
		return Theme.width(this.value()) + 13;
	}

	@Override
	public int height() {
		return 14;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, int x, int y) {
		panel(g, x, y, this.width(), this.height(), Theme.background());
		g.fill(x + 3, y + 3, x + 5, y + 11, Theme.ACCENT);
		// Without a panel the text sits on the world, so it needs a light colour and a shadow.
		boolean panels = Modules.HUD_PANELS.enabled();
		g.text(Minecraft.getInstance().font, this.value(), x + 8, y + 3, panels ? Theme.text() : Theme.CREAM, !panels);
	}
}

package dev.didiclient.client.hud;

import com.google.gson.JsonObject;
import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.module.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A module drawn on the HUD. Its position is a 0-1 fraction of the free space, so it survives resizing. */
public abstract class HudModule extends Module {
	private static final int MARGIN = 4;
	private double fx;
	private double fy;

	protected HudModule(String id, String name, String description, boolean enabled, double fx, double fy, Setting... settings) {
		super(id, name, description, Category.HUD, enabled, settings);
		this.fx = fx;
		this.fy = fy;
	}

	public abstract int width();

	public abstract int height();

	protected abstract void render(GuiGraphicsExtractor g, int x, int y);

	public int x(int screenWidth) {
		return MARGIN + (int) Math.round(this.fx * Math.max(0, screenWidth - this.width() - MARGIN * 2));
	}

	public int y(int screenHeight) {
		return MARGIN + (int) Math.round(this.fy * Math.max(0, screenHeight - this.height() - MARGIN * 2));
	}

	public void moveTo(double x, double y, int screenWidth, int screenHeight) {
		this.fx = Math.clamp((x - MARGIN) / Math.max(1, screenWidth - this.width() - MARGIN * 2), 0.0, 1.0);
		this.fy = Math.clamp((y - MARGIN) / Math.max(1, screenHeight - this.height() - MARGIN * 2), 0.0, 1.0);
	}

	public void renderAt(GuiGraphicsExtractor g) {
		this.render(g, this.x(g.guiWidth()), this.y(g.guiHeight()));
	}

	/** A HUD panel in the theme's colours, or nothing when panels are switched off. */
	protected static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (Modules.HUD_PANELS.enabled()) {
			Theme.box(g, x, y, w, h, 2, Theme.withAlpha(color, Modules.PANEL_OPACITY.get() / 100f));
		}
	}

	@Override
	public void write(JsonObject json) {
		super.write(json);
		json.addProperty("x", this.fx);
		json.addProperty("y", this.fy);
	}

	@Override
	public void read(JsonObject json) {
		super.read(json);
		if (json.has("x")) this.fx = Math.clamp(json.get("x").getAsDouble(), 0.0, 1.0);
		if (json.has("y")) this.fy = Math.clamp(json.get("y").getAsDouble(), 0.0, 1.0);
	}
}

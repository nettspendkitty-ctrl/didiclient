package dev.didiclient.client.hud;

import com.google.gson.JsonObject;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.module.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A module drawn on the HUD. Its position is a 0-1 fraction of the free space, so it survives resizing. */
public abstract class HudModule extends Module {
	private static final int MARGIN = 4;
	private static final int GAP = 5;
	/** Until it is dragged somewhere, a stacked one finds its place under the others at the top left. */
	private final boolean stacked;
	private boolean placed;
	private double fx;
	private double fy;

	protected HudModule(String id, String name, String description, Category category, boolean enabled, boolean stacked, double fx, double fy, Setting... settings) {
		super(id, name, description, category, enabled, settings);
		this.stacked = stacked;
		this.fx = fx;
		this.fy = fy;
	}

	/** Whether there is something to see right now. */
	public boolean visible() {
		return true;
	}

	private boolean inStack() {
		return this.stacked && !this.placed;
	}

	public abstract int width();

	public abstract int height();

	protected abstract void render(GuiGraphicsExtractor g, int x, int y);

	public int x(int screenWidth) {
		return MARGIN + (int) Math.round(this.fx * Math.max(0, screenWidth - this.width() - MARGIN * 2));
	}

	public int y(int screenHeight) {
		if (this.inStack()) {
			int y = MARGIN;

			for (Module module : Modules.ALL) {
				if (module == this) return y;
				if (module instanceof HudModule other && other.inStack() && other.enabled() && other.visible()) y += other.height() + GAP;
			}
		}

		return MARGIN + (int) Math.round(this.fy * Math.max(0, screenHeight - this.height() - MARGIN * 2));
	}

	public void moveTo(double x, double y, int screenWidth, int screenHeight) {
		this.placed = true;
		this.fx = Math.clamp((x - MARGIN) / Math.max(1, screenWidth - this.width() - MARGIN * 2), 0.0, 1.0);
		this.fy = Math.clamp((y - MARGIN) / Math.max(1, screenHeight - this.height() - MARGIN * 2), 0.0, 1.0);
	}

	public void renderAt(GuiGraphicsExtractor g) {
		this.render(g, this.x(g.guiWidth()), this.y(g.guiHeight()));
	}

	@Override
	public void write(JsonObject json) {
		super.write(json);
		if (this.stacked && !this.placed) return;
		json.addProperty("x", this.fx);
		json.addProperty("y", this.fy);
	}

	@Override
	public void read(JsonObject json) {
		super.read(json);
		this.placed = json.has("x") && json.has("y");
		if (json.has("x")) this.fx = Math.clamp(json.get("x").getAsDouble(), 0.0, 1.0);
		if (json.has("y")) this.fy = Math.clamp(json.get("y").getAsDouble(), 0.0, 1.0);
	}
}

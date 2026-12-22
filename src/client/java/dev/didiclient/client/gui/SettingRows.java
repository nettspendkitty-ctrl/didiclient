package dev.didiclient.client.gui;

import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Setting;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The settings of a module, for both menus. Stacked rows have their control under the name, to fit a narrow panel. */
final class SettingRows {
	private static final int ROW = 18;
	private static final int STACKED_ROW = 16;
	private static final int SWATCH = 11;

	private final boolean stacked;
	private final int inset;
	/** Room around the rows. Under a card the header already leaves some at the top. */
	private final int top;
	private final int padding;
	/** Keyed by identity, so each control owns its animation. */
	private final Map<Object, Anim> anims = new IdentityHashMap<>();
	private Setting.Slider dragging;
	private int trackX;
	private int trackW;

	SettingRows(boolean stacked) {
		this.stacked = stacked;
		this.inset = stacked ? 7 : 9;
		// The next module starts one further down, so this puts a switch right in the middle.
		this.top = stacked ? 3 : 0;
		this.padding = stacked ? 5 : 6;
	}

	private static List<Setting> visible(Module module) {
		return module.settings.stream().filter(Setting::visible).toList();
	}

	private int height(Setting setting) {
		if (!this.stacked) return ROW;
		return switch (setting) {
			case Setting.Toggle _ -> STACKED_ROW;
			case Setting.Slider _ -> 22;
			case Setting.Swatches _ -> 28;
		};
	}

	int height(Module module) {
		return visible(module).stream().mapToInt(this::height).sum() + this.padding;
	}

	private int controlW(Setting setting, int w) {
		if (setting instanceof Setting.Swatches swatches) return swatches.options.size() * SWATCH;
		return this.stacked ? w - this.inset * 2 : Math.min(80, w / 3);
	}

	private int controlX(Setting setting, int x, int w) {
		return this.stacked ? x + this.inset : x + w - this.inset - this.controlW(setting, w);
	}

	void draw(GuiGraphicsExtractor g, Module module, int x, int y, int w) {
		y += this.top;

		for (Setting setting : visible(module)) {
			int controlX = this.controlX(setting, x, w);
			int controlW = this.controlW(setting, w);
			int controlY = this.stacked ? y + 10 : y;

			switch (setting) {
				case Setting.Toggle toggle -> {
					Theme.fitted(g, setting.name(), x + this.inset, y + 4, w - 34 - this.inset, Theme.text());
					Theme.toggle(g, x + w - (this.stacked ? 22 + this.inset : 28), y + 2, this.anim(toggle).to(toggle.value, 16));
				}
				case Setting.Slider slider -> {
					int filled = Math.round(this.anim(slider).to(slider.fraction(), 24) * controlW);
					int grow = slider == this.dragging ? 1 : 0;
					this.names(g, setting.name(), slider.shown(), x, y, w, controlX);
					g.fill(controlX, controlY + 7, controlX + controlW, controlY + 9, Theme.track());
					g.fill(controlX, controlY + 7, controlX + filled, controlY + 9, Theme.accent());
					Theme.box(g, controlX + filled - 4 - grow, controlY + 4 - grow, 8 + grow * 2, 8 + grow * 2, 2, Theme.accent());
				}
				case Setting.Swatches swatches -> {
					this.names(g, setting.name(), swatches.get().name(), x, y, w, controlX);

					for (int i = 0; i < swatches.options.size(); i++) {
						var option = swatches.options.get(i);
						int left = controlX + i * SWATCH;
						int top = controlY + (this.stacked ? 5 : 2);
						if (option == swatches.get()) Theme.box(g, left, top, 11, 11, 2, Theme.text());
						Theme.box(g, left + 1, top + 1, 9, 9, 1, option.color().getAsInt());
					}
				}
			}

			y += this.height(setting);
		}
	}

	/** The name on the left, and the value before the control or at the end of the line. */
	private void names(GuiGraphicsExtractor g, String name, String value, int x, int y, int w, int controlX) {
		int end = this.stacked ? x + w - this.inset : controlX - 8;
		int valueW = Math.min(Theme.width(value), 44);
		Theme.fitted(g, value, end - valueW, y + 4, valueW, Theme.muted());
		Theme.fitted(g, name, x + this.inset, y + 4, end - valueW - 6 - x - this.inset, Theme.text());
	}

	private Anim anim(Object key) {
		return this.anims.computeIfAbsent(key, _ -> new Anim(0));
	}

	/** A click this far below the start of the settings. */
	void click(Module module, double mx, double below, int x, int w) {
		below -= this.top;

		for (Setting setting : visible(module)) {
			int height = this.height(setting);

			if (below < height) {
				int controlX = this.controlX(setting, x, w);
				int controlW = this.controlW(setting, w);

				switch (setting) {
					case Setting.Toggle toggle -> toggle.value = !toggle.value;
					case Setting.Slider slider -> {
						if (mx < controlX - 4) return;
						this.dragging = slider;
						this.trackX = controlX;
						this.trackW = controlW;
						this.drag(mx);
					}
					case Setting.Swatches swatches -> {
						if (mx >= controlX && mx < controlX + controlW) swatches.set(swatches.options.get((int) (mx - controlX) / SWATCH));
					}
				}

				return;
			}

			below -= height;
		}
	}

	Setting.Slider dragging() {
		return this.dragging;
	}

	void drag(double mx) {
		this.dragging.setFraction((mx - this.trackX) / this.trackW);
	}

	void release() {
		this.dragging = null;
	}
}

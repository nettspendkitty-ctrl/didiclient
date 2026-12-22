package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.Config;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.module.Setting;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The mod menu: categories on the left, module cards on the right. */
public class MenuScreen extends Screen {
	private static final int SIDEBAR = 92;
	private static final int CARD = 28;
	private static final int ROW = 16;
	private static final int GAP = 4;
	private static final int PAD = 8;
	private static final int HEADER = 24;

	/** Remembered while the game runs, so the menu reopens where it was left. */
	private static Category category = Category.HUD;

	private final Screen parent;
	private Module expanded;
	private Setting.Slider dragging;
	private double scroll;

	public MenuScreen(Screen parent) {
		super(Component.literal("Didi Client"));
		this.parent = parent;
	}

	private int w() {
		return Math.min(360, this.width - 16);
	}

	private int h() {
		return Math.min(220, this.height - 16);
	}

	private int left() {
		return (this.width - this.w()) / 2;
	}

	private int top() {
		return (this.height - this.h()) / 2;
	}

	private int listX() {
		return this.left() + SIDEBAR + PAD;
	}

	private int listY() {
		return this.top() + HEADER;
	}

	private int listW() {
		return this.w() - SIDEBAR - PAD * 2;
	}

	private int listH() {
		return this.h() - HEADER - PAD;
	}

	private static List<Module> modules() {
		return Modules.ALL.stream().filter(module -> module.category == category).toList();
	}

	private int cardHeight(Module module) {
		return module == this.expanded ? CARD + module.settings.size() * ROW + 4 : CARD;
	}

	private void clampScroll() {
		int content = modules().stream().mapToInt(module -> this.cardHeight(module) + GAP).sum() - GAP;
		this.scroll = Math.clamp(this.scroll, 0.0, Math.max(0, content - this.listH()));
	}

	private int categoryY(int index) {
		return this.top() + 58 + index * 18;
	}

	private int editY() {
		return this.top() + this.h() - PAD - 16;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		if (this.minecraft.level == null) {
			TitleBackdrop.draw(g, this.width, this.height);
		}

		g.fill(0, 0, this.width, this.height, 0x80141413);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		this.clampScroll();
		int left = this.left();
		int top = this.top();

		Theme.box(g, left - 1, top - 1, this.w() + 2, this.h() + 2, Theme.ACCENT);
		Theme.box(g, left, top, this.w(), this.h(), Theme.background());
		Theme.box(g, left, top, SIDEBAR, this.h(), Theme.sidebar());

		if (Modules.LOOK.enabled()) {
			Buddy.draw(g, left + (SIDEBAR - Buddy.WIDTH * 2) / 2, top + 10, 2, false);
		}

		Theme.centered(g, "Didi Client", left + SIDEBAR / 2, top + 38, Theme.text());

		for (Category entry : Category.values()) {
			int y = this.categoryY(entry.ordinal());
			boolean selected = entry == category;
			boolean hover = Theme.inside(mouseX, mouseY, left + 6, y, SIDEBAR - 12, 16);
			if (selected || hover) Theme.box(g, left + 6, y, SIDEBAR - 12, 16, selected ? Theme.ACCENT : Theme.cardHover());
			Theme.text(g, entry.title, left + 13, y + 4, selected ? Theme.INK : Theme.text());
		}

		if (this.minecraft.level != null) {
			boolean hover = Theme.inside(mouseX, mouseY, left + 6, this.editY(), SIDEBAR - 12, 16);
			Theme.box(g, left + 6, this.editY(), SIDEBAR - 12, 16, hover ? Theme.track() : Theme.cardHover());
			Theme.centered(g, "Move HUD", left + SIDEBAR / 2, this.editY() + 4, Theme.text());
		}

		Theme.text(g, category.title, this.listX(), top + 9, Theme.text());

		g.enableScissor(this.listX(), this.listY(), this.listX() + this.listW(), this.listY() + this.listH());
		int y = this.listY() - (int) this.scroll;

		for (Module module : modules()) {
			this.card(g, module, this.listX(), y, mouseX, mouseY);
			y += this.cardHeight(module) + GAP;
		}

		g.disableScissor();
	}

	private void card(GuiGraphicsExtractor g, Module module, int x, int y, int mouseX, int mouseY) {
		int w = this.listW();
		boolean hover = this.inList(mouseX, mouseY) && Theme.inside(mouseX, mouseY, x, y, w, CARD);
		Theme.box(g, x, y, w, this.cardHeight(module), hover ? Theme.cardHover() : Theme.card());
		g.fill(x, y + 4, x + 2, y + CARD - 4, module.enabled() ? Theme.ACCENT : Theme.track());
		Theme.text(g, module.name, x + 8, y + 5, Theme.text());
		Theme.text(g, module.description, x + 8, y + 16, Theme.muted());
		Theme.toggle(g, x + w - 26, y + 9, module.enabled());

		if (!module.settings.isEmpty()) {
			Theme.text(g, module == this.expanded ? "-" : "+", x + w - 38, y + 10, Theme.muted());
		}

		if (module != this.expanded) return;

		int rowY = y + CARD;

		for (Setting setting : module.settings) {
			Theme.text(g, setting.name(), x + 8, rowY + 4, Theme.text());

			switch (setting) {
				case Setting.Toggle toggle -> Theme.toggle(g, x + w - 26, rowY + 3, toggle.value);
				case Setting.Slider slider -> {
					int trackX = this.trackX();
					int trackW = this.trackW();
					int filled = Math.round(slider.fraction() * trackW);
					String value = String.valueOf(slider.get());
					Theme.text(g, value, trackX - 6 - Theme.width(value), rowY + 4, Theme.muted());
					g.fill(trackX, rowY + 7, trackX + trackW, rowY + 9, Theme.track());
					g.fill(trackX, rowY + 7, trackX + filled, rowY + 9, Theme.ACCENT);
					Theme.box(g, trackX + filled - 3, rowY + 4, 6, 8, Theme.ACCENT);
				}
			}

			rowY += ROW;
		}
	}

	private int trackW() {
		return Math.min(80, this.listW() / 3);
	}

	private int trackX() {
		return this.listX() + this.listW() - 9 - this.trackW();
	}

	private boolean inList(double mx, double my) {
		return Theme.inside(mx, my, this.listX(), this.listY(), this.listW(), this.listH());
	}

	private void drag(double mx) {
		this.dragging.setFraction((mx - this.trackX()) / this.trackW());
	}

	/** Left click switches a module; clicking the "+" or right clicking opens its settings. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		for (Category entry : Category.values()) {
			if (Theme.inside(mx, my, this.left() + 6, this.categoryY(entry.ordinal()), SIDEBAR - 12, 16)) {
				category = entry;
				this.expanded = null;
				this.scroll = 0;
				return true;
			}
		}

		if (this.minecraft.level != null && Theme.inside(mx, my, this.left() + 6, this.editY(), SIDEBAR - 12, 16)) {
			this.minecraft.gui.setScreen(new HudEditScreen(this));
			return true;
		}

		if (!this.inList(mx, my)) return super.mouseClicked(event, doubleClick);

		int y = this.listY() - (int) this.scroll;

		for (Module module : modules()) {
			int height = this.cardHeight(module);

			if (my >= y && my < y + height) {
				if (my < y + CARD) {
					boolean settingsButton = Theme.inside(mx, my, this.listX() + this.listW() - 44, y, 16, CARD);

					if (!module.settings.isEmpty() && (settingsButton || event.button() == InputConstants.MOUSE_BUTTON_RIGHT)) {
						this.expanded = module == this.expanded ? null : module;
					} else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
						module.toggle();
					}
				} else {
					this.clickSetting(module, (int) (my - y - CARD) / ROW, mx);
				}

				return true;
			}

			y += height + GAP;
		}

		return true;
	}

	private void clickSetting(Module module, int index, double mx) {
		if (index >= module.settings.size()) return;

		switch (module.settings.get(index)) {
			case Setting.Toggle toggle -> toggle.value = !toggle.value;
			case Setting.Slider slider -> {
				if (mx < this.trackX() - 4) return;
				this.dragging = slider;
				this.drag(mx);
			}
		}
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.dragging == null) return super.mouseDragged(event, dx, dy);
		this.drag(event.x());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		this.scroll -= scrollY * 16;
		this.clampScroll();
		return true;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}

	@Override
	public void removed() {
		Config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}

package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.Config;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.module.Setting;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** The mod menu: categories on the left, module cards on the right. */
public class MenuScreen extends Screen {
	static final int WIDTH = 380;
	static final int HEIGHT = 226;
	private static final int SIDEBAR = 92;
	private static final int CARD = 28;
	private static final int ROW = 16;
	private static final int GAP = 4;
	private static final int PAD = 8;
	private static final int HEADER = 24;

	/** Remembered while the game runs, so the menu reopens where it was left. */
	private static Category category = Category.BUDDY;

	private final Screen parent;
	private Module expanded;
	private Setting.Slider dragging;
	private double scroll;
	private int size;
	private long opened;
	private long listed;
	private long hopped;
	private final Anim shownScroll = new Anim(0);
	private final Anim selected = new Anim(category.ordinal());
	/** Keyed by identity, so each control owns its animation. */
	private final Map<Object, Anim> anims = new IdentityHashMap<>();

	public MenuScreen(Screen parent) {
		super(Component.literal("Didi Client"));
		this.parent = parent;
	}

	/** GUI units per layout unit. The menu is laid out at a fixed size and scaled to suit the window. */
	private float scale() {
		// Wait for the size slider to be let go, or the menu would resize under the mouse.
		if (this.dragging != Modules.MENU_SIZE) this.size = Modules.MENU_SIZE.get();
		return Scale.fit(WIDTH + 10, HEIGHT + 10, this.size);
	}

	/** Where the layout starts, on a whole pixel so the edges stay sharp. */
	private float originX() {
		return this.origin(this.width, WIDTH);
	}

	private float originY() {
		return this.origin(this.height, HEIGHT);
	}

	private float origin(int available, int needed) {
		int guiScale = this.minecraft.getWindow().getGuiScale();
		return Math.round((available - needed * this.scale()) / 2 * guiScale) / (float) guiScale;
	}

	private double layoutX(double screenX) {
		return (screenX - this.originX()) / this.scale();
	}

	private double layoutY(double screenY) {
		return (screenY - this.originY()) / this.scale();
	}

	private int listX() {
		return SIDEBAR + PAD;
	}

	private int listY() {
		return HEADER;
	}

	private int listW() {
		return WIDTH - SIDEBAR - PAD * 2;
	}

	private int listH() {
		return HEIGHT - HEADER - PAD;
	}

	private static List<Module> modules() {
		return Modules.ALL.stream().filter(module -> module.category == category).toList();
	}

	private int cardHeight(Module module) {
		return CARD + Math.round(this.open(module).to(module == this.expanded, 16) * (module.settings.size() * ROW + 4));
	}

	private Anim anim(Object key) {
		return this.anims.computeIfAbsent(key, _ -> new Anim(0));
	}

	private Anim open(Module module) {
		return this.anim(module.settings);
	}

	private int contentHeight() {
		return modules().stream().mapToInt(module -> this.cardHeight(module) + GAP).sum() - GAP;
	}

	private int firstCardY() {
		return this.listY() - Math.round(this.shownScroll.get());
	}

	private int buddyX() {
		return (SIDEBAR - Buddy.WIDTH * 2) / 2;
	}

	private void clampScroll() {
		this.scroll = Math.clamp(this.scroll, 0.0, Math.max(0, this.contentHeight() - this.listH()));
	}

	/** Scrolls along while a card opens, so its settings do not end up below the edge. */
	private void revealExpanded() {
		if (this.expanded == null || this.open(this.expanded).get() == 1) return;
		int bottom = 0;

		for (Module module : modules()) {
			bottom += this.cardHeight(module);
			if (module == this.expanded) break;
			bottom += GAP;
		}

		this.scroll = Math.max(this.scroll, bottom - this.listH());
	}

	private int categoryY(int index) {
		return 60 + index * 18;
	}

	private int editY() {
		return HEIGHT - PAD - 16;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		if (this.minecraft.level == null) {
			TitleBackdrop.draw(g, this.width, this.height);
		}

		float shown = this.opened == 0 ? 0 : Anim.progress(this.opened, 0, 250);
		g.fill(0, 0, this.width, this.height, Theme.withAlpha(0x141413, shown * 0.55f));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		if (this.opened == 0) this.opened = this.listed = Util.getMillis();
		this.revealExpanded();
		this.clampScroll();
		this.shownScroll.to((float) this.scroll, 18);

		// The whole menu pops open from its centre.
		float pop = 0.7f + 0.3f * Anim.overshoot(Anim.progress(this.opened, 0, 280));
		float scale = this.scale();
		g.pose().pushMatrix();
		g.pose().translate(this.originX(), this.originY());
		g.pose().scale(scale);
		g.pose().translate(WIDTH / 2f, HEIGHT / 2f);
		g.pose().scale(pop);
		g.pose().translate(-WIDTH / 2f, -HEIGHT / 2f);
		this.extractLayout(g, (int) Math.floor(this.layoutX(mouseX)), (int) Math.floor(this.layoutY(mouseY)));
		g.pose().popMatrix();
	}

	private void extractLayout(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		Theme.shadow(g, 0, 0, WIDTH, HEIGHT);
		Theme.box(g, -1, -1, WIDTH + 2, HEIGHT + 2, 4, Theme.ACCENT);
		Theme.box(g, 0, 0, WIDTH, HEIGHT, 4, Theme.background());
		Theme.box(g, 0, 0, SIDEBAR, HEIGHT, 4, Theme.sidebar());
		this.sidebar(g, mouseX, mouseY);

		Theme.text(g, category.title, this.listX(), 9, Theme.text());
		String count = modules().stream().filter(Module::enabled).count() + " of " + modules().size() + " on";
		Theme.text(g, count, this.listX() + this.listW() - Theme.width(count), 9, Theme.muted());

		g.enableScissor(this.listX(), this.listY(), this.listX() + this.listW(), this.listY() + this.listH());
		int y = this.firstCardY();
		int index = 0;

		for (Module module : modules()) {
			// Cards glide in from the right, one after another.
			float slide = 1 - Anim.easeOut(Anim.progress(this.listed, 60 + index++ * 45, 320));
			g.pose().pushMatrix();
			g.pose().translate(slide * this.listW(), 0);
			this.card(g, module, this.listX(), y, mouseX, mouseY);
			g.pose().popMatrix();
			y += this.cardHeight(module) + GAP;
		}

		g.disableScissor();
		this.scrollbar(g);
	}

	private void sidebar(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		float hop = Anim.progress(this.hopped, 0, 400);
		Buddy.drawWatching(g, this.buddyX(), 12 - Math.round(4 * hop * (1 - hop) * 10), 2, mouseX, mouseY);
		Theme.centered(g, "Didi Client", SIDEBAR / 2, 40, Theme.text());

		// One highlight slides between the categories.
		int highlight = Math.round(this.selected.to(category.ordinal(), 16) * 18);
		Theme.box(g, 6, this.categoryY(0) + highlight, SIDEBAR - 12, 16, 3, Theme.ACCENT);

		for (Category entry : Category.values()) {
			int y = this.categoryY(entry.ordinal());
			float near = 1 - Math.min(1, Math.abs(this.selected.get() - entry.ordinal()));
			float hover = this.anim(entry).to(Theme.inside(mouseX, mouseY, 6, y, SIDEBAR - 12, 16), 16);
			Theme.text(g, entry.title, 13 + Math.round(hover * 3), y + 4, Theme.mix(Theme.text(), Theme.INK, near));
		}

		if (this.minecraft.level != null) {
			float hover = this.anim("edit").to(Theme.inside(mouseX, mouseY, 6, this.editY(), SIDEBAR - 12, 16), 16);
			Theme.box(g, 6, this.editY(), SIDEBAR - 12, 16, 3, Theme.mix(Theme.cardHover(), Theme.track(), hover));
			Theme.centered(g, "Move buddy", SIDEBAR / 2, this.editY() + 4, Theme.text());
		}
	}

	private void scrollbar(GuiGraphicsExtractor g) {
		int content = this.contentHeight();
		if (content <= this.listH()) return;
		int height = Math.max(12, this.listH() * this.listH() / content);
		int y = this.listY() + Math.round(this.shownScroll.get() / (content - this.listH()) * (this.listH() - height));
		Theme.box(g, this.listX() + this.listW() + 3, y, 3, height, 1, Theme.track());
	}

	private void card(GuiGraphicsExtractor g, Module module, int x, int y, int mouseX, int mouseY) {
		int w = this.listW();
		int height = this.cardHeight(module);
		float hover = this.anim(module).to(this.inList(mouseX, mouseY) && Theme.inside(mouseX, mouseY, x, y, w, CARD), 16);
		float on = this.anim(module.id).to(module.enabled(), 16);
		int text = x + 9 + Math.round(hover * 2);
		Theme.box(g, x, y, w, height, 3, Theme.mix(Theme.card(), Theme.cardHover(), hover));
		// The stripe grows to full height as the module switches on.
		int stripe = Math.round(3 + on * 7);
		g.fill(x + 2, y + CARD / 2 - stripe, x + 4, y + CARD / 2 + stripe, Theme.mix(Theme.track(), Theme.ACCENT, on));
		Theme.text(g, module.name, text, y + 5, Theme.text());
		Theme.text(g, module.description, text, y + 16, Theme.muted());
		Theme.toggle(g, x + w - 28, y + 8, on);

		if (module.settings.isEmpty()) return;

		// The plus loses its upright bar as the card opens, leaving a minus.
		int plusX = x + w - 39;
		int upright = Math.round(3 * (1 - this.open(module).get()));
		g.fill(plusX - 3, y + 13, plusX + 4, y + 14, Theme.muted());
		g.fill(plusX, y + 13 - upright, plusX + 1, y + 13, Theme.muted());
		g.fill(plusX, y + 14, plusX + 1, y + 14 + upright, Theme.muted());

		if (height <= CARD) return;
		g.enableScissor(x, y, x + w, y + height);
		int rowY = y + CARD;

		for (Setting setting : module.settings) {
			Theme.text(g, setting.name(), x + 9, rowY + 4, Theme.text());

			switch (setting) {
				case Setting.Toggle toggle -> Theme.toggle(g, x + w - 28, rowY + 1, this.anim(toggle).to(toggle.value, 16));
				case Setting.Choice choice -> {
					int left = this.choiceX();
					int right = x + w - 9;
					boolean over = mouseY >= rowY && mouseY < rowY + ROW && mouseX >= left && mouseX < right && this.inList(mouseX, mouseY);
					boolean back = mouseX < (left + right) / 2;
					Theme.box(g, left, rowY + 1, right - left, 13, 3, Theme.track());
					arrow(g, left + 5, rowY + 7, 1, over && back ? Theme.ACCENT : Theme.text());
					arrow(g, right - 6, rowY + 7, -1, over && !back ? Theme.ACCENT : Theme.text());
					Theme.centered(g, choice.get(), (left + right) / 2, rowY + 4, Theme.text());
				}
				case Setting.Slider slider -> {
					int trackX = this.trackX();
					int trackW = this.trackW();
					int filled = Math.round(this.anim(slider).to(slider.fraction(), 24) * trackW);
					int grow = slider == this.dragging ? 1 : 0;
					String value = String.valueOf(slider.get());
					Theme.text(g, value, trackX - 8 - Theme.width(value), rowY + 4, Theme.muted());
					g.fill(trackX, rowY + 7, trackX + trackW, rowY + 9, Theme.track());
					g.fill(trackX, rowY + 7, trackX + filled, rowY + 9, Theme.ACCENT);
					Theme.box(g, trackX + filled - 4 - grow, rowY + 4 - grow, 8 + grow * 2, 8 + grow * 2, 2, Theme.ACCENT);
				}
			}

			rowY += ROW;
		}

		g.disableScissor();
	}

	/** A small triangle with its tip at x, opening towards {@code direction}. */
	private static void arrow(GuiGraphicsExtractor g, int x, int y, int direction, int color) {
		for (int i = 0; i < 3; i++) {
			g.fill(x + i * direction, y - i, x + i * direction + 1, y + i + 1, color);
		}
	}

	private int choiceX() {
		return this.listX() + this.listW() - 9 - 100;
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
		double mx = this.layoutX(event.x());
		double my = this.layoutY(event.y());

		if (Theme.inside(mx, my, this.buddyX(), 12, Buddy.WIDTH * 2, Buddy.HEIGHT * 2)) {
			this.hopped = Util.getMillis();
			return true;
		}

		for (Category entry : Category.values()) {
			if (Theme.inside(mx, my, 6, this.categoryY(entry.ordinal()), SIDEBAR - 12, 16)) {
				if (entry != category) this.listed = Util.getMillis();
				Theme.clickSound();
				category = entry;
				this.expanded = null;
				this.scroll = 0;
				return true;
			}
		}

		if (this.minecraft.level != null && Theme.inside(mx, my, 6, this.editY(), SIDEBAR - 12, 16)) {
			this.minecraft.gui.setScreen(new HudEditScreen(this));
			return true;
		}

		if (!this.inList(mx, my)) return super.mouseClicked(event, doubleClick);

		int y = this.firstCardY();

		for (Module module : modules()) {
			int height = this.cardHeight(module);

			if (my >= y && my < y + height) {
				Theme.clickSound();

				if (my < y + CARD) {
					boolean settingsButton = Theme.inside(mx, my, this.listX() + this.listW() - 48, y, 18, CARD);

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
			case Setting.Choice choice -> {
				if (mx >= this.choiceX()) choice.step(mx < this.choiceX() + 50 ? -1 : 1);
			}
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
		this.drag(this.layoutX(event.x()));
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

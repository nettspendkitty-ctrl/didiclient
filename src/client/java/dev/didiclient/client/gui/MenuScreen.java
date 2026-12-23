package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.Config;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.skyblock.SkyBlock;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** The mod menu: categories on the left, the dashboard or module cards on the right. */
public class MenuScreen extends Screen {
	/** What it needs at least. In a window with more room it grows, up to the biggest size. */
	static final int MIN_WIDTH = 380;
	static final int MIN_HEIGHT = 226;
	private static final int MAX_WIDTH = 460;
	private static final int MAX_HEIGHT = 290;
	private static final int MARGIN = 10;
	private static final int SIDEBAR = 100;
	private static final int CARD = 34;
	private static final int GAP = 8;
	private static final int PAD = 16;
	private static final int BOTTOM = 14;
	private static final int HEADER = 32;
	private static final int CATEGORY = 22;
	/** The two buttons at the bottom of the sidebar. */
	private static final int BUTTON_W = 41;
	private static final int SWITCH_X = 6;
	private static final int MOVE_X = SIDEBAR - 6 - BUTTON_W;
	private static final int BUDDY_X = 12;
	private static final int BUDDY_Y = 14;

	/** Remembered while the game runs, so the menu reopens where it was left. */
	private static Category category = Category.DASHBOARD;

	private final Screen parent;
	private Module expanded;
	private final Dashboard dashboard = new Dashboard();
	private final SettingRows rows = new SettingRows(false);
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

	/** The mod menu in the style that was picked. */
	public static Screen open(Screen parent) {
		return Modules.DROPDOWN.enabled() ? new DropdownScreen(parent) : new MenuScreen(parent);
	}

	/** Both styles are made for the same space. */
	static float fit(int size) {
		return Scale.fit(MIN_WIDTH + MARGIN, MIN_HEIGHT + MARGIN, size);
	}

	public static int sizeLimit() {
		return Scale.limit(MIN_WIDTH + MARGIN, MIN_HEIGHT + MARGIN);
	}

	@Override
	public void tick() {
		if (Modules.DROPDOWN.enabled()) this.minecraft.gui.setScreen(new DropdownScreen(this.parent));
	}

	/** GUI units per layout unit. The menu is laid out at a fixed size and scaled to suit the window. */
	private float scale() {
		// Wait for the size slider to be let go, or the menu would resize under the mouse.
		if (this.rows.dragging() != Modules.MENU_SIZE) this.size = Modules.MENU_SIZE.get();
		return fit(this.size);
	}

	/** The size of the menu in layout units, in a window of this many units. */
	public static int widthIn(float available) {
		return Math.clamp((int) available - MARGIN, MIN_WIDTH, MAX_WIDTH);
	}

	public static int heightIn(float available) {
		return Math.clamp((int) available - MARGIN, MIN_HEIGHT, MAX_HEIGHT);
	}

	private int panelW() {
		return widthIn(this.width / this.scale());
	}

	private int panelH() {
		return heightIn(this.height / this.scale());
	}

	/** Where the layout starts, on a whole pixel so the edges stay sharp. */
	private float originX() {
		return this.origin(this.width, this.panelW());
	}

	private float originY() {
		return this.origin(this.height, this.panelH());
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
		return this.panelW() - SIDEBAR - PAD * 2;
	}

	private int listH() {
		return this.panelH() - HEADER - BOTTOM;
	}

	private static List<Module> modules() {
		return Modules.ALL.stream().filter(module -> module.category == category).toList();
	}

	private int cardHeight(Module module) {
		return CARD + Math.round(this.open(module).to(module == this.expanded ? this.rows.height(module) : 0, 16));
	}

	private Anim anim(Object key) {
		return this.anims.computeIfAbsent(key, _ -> new Anim(0));
	}

	/** How many units of its settings can be seen. */
	private Anim open(Module module) {
		return this.anim(module.settings);
	}

	private int contentHeight() {
		return modules().stream().mapToInt(module -> this.cardHeight(module) + GAP).sum() - GAP;
	}

	private int firstCardY() {
		return this.listY() - Math.round(this.shownScroll.get());
	}

	private void clampScroll() {
		this.scroll = Math.clamp(this.scroll, 0.0, Math.max(0, this.contentHeight() - this.listH()));
	}

	/** Scrolls along while a card opens, so its settings do not end up below the edge. */
	private void revealExpanded() {
		if (this.expanded == null || this.open(this.expanded).get() == this.rows.height(this.expanded)) return;
		int bottom = 0;

		for (Module module : modules()) {
			bottom += this.cardHeight(module);
			if (module == this.expanded) break;
			bottom += GAP;
		}

		this.scroll = Math.max(this.scroll, bottom - this.listH());
	}

	private int categoryY(int index) {
		return 40 + index * CATEGORY;
	}

	private int buttonY() {
		return this.panelH() - BOTTOM - 16;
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
		g.pose().translate(this.panelW() / 2f, this.panelH() / 2f);
		g.pose().scale(pop);
		g.pose().translate(-this.panelW() / 2f, -this.panelH() / 2f);
		this.extractLayout(g, (int) Math.floor(this.layoutX(mouseX)), (int) Math.floor(this.layoutY(mouseY)));
		g.pose().popMatrix();
	}

	private void extractLayout(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		Theme.shadow(g, 0, 0, this.panelW(), this.panelH());
		Theme.box(g, -1, -1, this.panelW() + 2, this.panelH() + 2, 4, Theme.accent());
		Theme.box(g, 0, 0, this.panelW(), this.panelH(), 4, Theme.background());
		Theme.box(g, 0, 0, SIDEBAR, this.panelH(), 4, Theme.sidebar());
		this.sidebar(g, mouseX, mouseY);

		Theme.fitted(g, category.title, this.listX(), 14, this.listW() / 2 - 4, Theme.text());
		String count = category == Category.DASHBOARD ? SkyBlock.state() : modules().stream().filter(module -> module.toggles && module.enabled()).count()
				+ " of " + modules().stream().filter(module -> module.toggles).count() + " on";
		int countW = Math.min(Theme.width(count), this.listW() / 2);
		Theme.fitted(g, count, this.listX() + this.listW() - countW, 14, countW, Theme.muted());

		g.enableScissor(this.listX(), this.listY(), this.listX() + this.listW(), this.listY() + this.listH());

		if (category == Category.DASHBOARD) {
			float slide = 1 - Anim.easeOut(Anim.progress(this.listed, 60, 320));
			g.pose().pushMatrix();
			g.pose().translate(slide * this.listW(), 0);
			this.dashboard.draw(g, this.listX(), this.listY(), this.listW(), this.listH(), mouseX, mouseY);
			g.pose().popMatrix();
			g.disableScissor();
			return;
		}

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
		Buddy.drawWatching(g, BUDDY_X, BUDDY_Y - Math.round(4 * hop * (1 - hop) * 6), 1, mouseX, mouseY);
		Theme.fitted(g, "Didi Client", BUDDY_X + Buddy.WIDTH + 5, 15, SIDEBAR - BUDDY_X - Buddy.WIDTH - 9, Theme.text());

		// One highlight slides between the categories.
		int highlight = Math.round(this.selected.to(category.ordinal(), 16) * CATEGORY);
		Theme.box(g, 6, this.categoryY(0) + highlight, SIDEBAR - 12, 16, 3, Theme.accent());

		for (Category entry : Category.values()) {
			int y = this.categoryY(entry.ordinal());
			float near = 1 - Math.min(1, Math.abs(this.selected.get() - entry.ordinal()));
			float hover = this.anim(entry).to(Theme.inside(mouseX, mouseY, 6, y, SIDEBAR - 12, 16), 16);
			Theme.fitted(g, entry.title, 13 + Math.round(hover * 3), y + 4, SIDEBAR - 28, Theme.mix(Theme.text(), Theme.INK, near));
		}

		// Three panels hanging down.
		int middle = SWITCH_X + BUTTON_W / 2;
		int top = this.buttonY() + 4;
		int icon = this.sideButton(g, "Dropdown menu", SWITCH_X, mouseX, mouseY);
		g.fill(middle - 6, top, middle - 2, top + 8, icon);
		g.fill(middle - 1, top, middle + 3, top + 5, icon);
		g.fill(middle + 4, top, middle + 8, top + 7, icon);
		if (this.minecraft.level == null) return;

		// Arrows in all four directions.
		icon = this.sideButton(g, "Move buddy", MOVE_X, mouseX, mouseY);
		middle = MOVE_X + BUTTON_W / 2;
		top = this.buttonY() + 8;
		g.fill(middle - 4, top, middle + 5, top + 1, icon);
		g.fill(middle, top - 4, middle + 1, top + 5, icon);

		for (int side : new int[] {-3, 3}) {
			g.fill(middle + side, top - 1, middle + side + 1, top + 2, icon);
			g.fill(middle - 1, top + side, middle + 2, top + side + 1, icon);
		}
	}

	/** Shows its name while the mouse is on it. Returns the colour for its icon. */
	private int sideButton(GuiGraphicsExtractor g, String name, int x, int mouseX, int mouseY) {
		int y = this.buttonY();
		boolean over = Theme.inside(mouseX, mouseY, x, y, BUTTON_W, 16);
		float hover = this.anim(name).to(over, 16);
		Theme.box(g, x, y, BUTTON_W, 16, 3, Theme.mix(Theme.cardHover(), Theme.track(), hover));
		if (over) Theme.centered(g, name, SIDEBAR / 2, y - 13, SIDEBAR - 12, Theme.muted());
		return Theme.mix(Theme.muted(), Theme.text(), hover);
	}

	private void scrollbar(GuiGraphicsExtractor g) {
		int content = this.contentHeight();
		if (content <= this.listH()) return;
		int height = Math.max(12, this.listH() * this.listH() / content);
		int y = this.listY() + Math.round(this.shownScroll.get() / (content - this.listH()) * (this.listH() - height));
		Theme.box(g, this.listX() + this.listW() + 6, y, 3, height, 1, Theme.track());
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
		g.fill(x + 2, y + CARD / 2 - stripe, x + 4, y + CARD / 2 + stripe, Theme.mix(Theme.track(), Theme.accent(), on));
		int textW = w - (module.settings.isEmpty() ? 34 : 48) - 11;
		Theme.fitted(g, module.name, text, y + 8, textW, Theme.text());
		Theme.fitted(g, module.description, text, y + 20, textW, Theme.muted());
		if (module.toggles) Theme.toggle(g, x + w - 28, y + (CARD - 12) / 2, on);

		if (module.settings.isEmpty()) return;

		// The plus loses its upright bar as the card opens, leaving a minus.
		int plusX = x + w - (module.toggles ? 39 : 17);
		int middle = y + CARD / 2 - 1;
		int upright = Math.round(3 * (1 - Math.min(1, this.open(module).get() / this.rows.height(module))));
		g.fill(plusX - 3, middle, plusX + 4, middle + 1, Theme.muted());
		g.fill(plusX, middle - upright, plusX + 1, middle, Theme.muted());
		g.fill(plusX, middle + 1, plusX + 1, middle + 1 + upright, Theme.muted());

		if (height <= CARD) return;
		g.enableScissor(x, y, x + w, y + height);
		this.rows.draw(g, module, x, y + CARD, w);
		g.disableScissor();
	}

	private boolean inList(double mx, double my) {
		return Theme.inside(mx, my, this.listX(), this.listY(), this.listW(), this.listH());
	}

	/** Left click switches a module; clicking the "+" or right clicking opens its settings. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = this.layoutX(event.x());
		double my = this.layoutY(event.y());

		if (Theme.inside(mx, my, BUDDY_X, BUDDY_Y, Buddy.WIDTH, Buddy.HEIGHT)) {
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

		if (Theme.inside(mx, my, SWITCH_X, this.buttonY(), BUTTON_W, 16)) {
			Theme.clickSound();
			Modules.DROPDOWN.toggle();
			return true;
		}

		if (this.minecraft.level != null && Theme.inside(mx, my, MOVE_X, this.buttonY(), BUTTON_W, 16)) {
			this.minecraft.gui.setScreen(new HudEditScreen(this));
			return true;
		}

		if (!this.inList(mx, my)) return super.mouseClicked(event, doubleClick);

		if (category == Category.DASHBOARD) {
			this.dashboard.click(mx, my, this.listX(), this.listY(), this.listW(), this.listH());
			return true;
		}

		int y = this.firstCardY();

		for (Module module : modules()) {
			int height = this.cardHeight(module);

			if (my >= y && my < y + height) {
				Theme.clickSound();

				if (my < y + CARD) {
					boolean settingsButton = Theme.inside(mx, my, this.listX() + this.listW() - 48, y, 18, CARD);

					if (!module.settings.isEmpty() && (settingsButton || !module.toggles || event.button() == InputConstants.MOUSE_BUTTON_RIGHT)) {
						this.expanded = module == this.expanded ? null : module;
					} else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
						module.toggle();
					}
				} else {
					this.rows.click(module, mx, my - y - CARD, this.listX(), this.listW());
				}

				return true;
			}

			y += height + GAP;
		}

		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.rows.dragging() == null) return super.mouseDragged(event, dx, dy);
		this.rows.drag(this.layoutX(event.x()));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.rows.release();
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

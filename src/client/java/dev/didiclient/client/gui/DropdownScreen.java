package dev.didiclient.client.gui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.Config;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.skyblock.SkyBlock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** The mod menu as one drop-down panel per category, which can be dragged around. */
public class DropdownScreen extends Screen {
	private static final int WIDTH = 120;
	private static final int HEADER = 18;
	private static final int BOX = 16;
	private static final int ROW = BOX + 4;
	private static final int MAX_GAP = 24;
	private static final int TOP = 16;
	private static final int BAR_W = 376;
	private static final int BAR_H = 20;
	private static final int BUTTON = 76;

	/** Where a panel was dragged to, measured from the middle of the window across. Until then it finds its own place. */
	private static final class Panel {
		final Category category;
		boolean placed;
		int x;
		int y;
		boolean open;
		double scroll;

		Panel(Category category) {
			this.category = category;
			// Six open panels do not fit in a small window.
			this.open = category != Category.SKYBLOCK && category != Category.LOOKS;
		}

		List<Module> modules() {
			return Modules.ALL.stream().filter(module -> module.category == this.category).toList();
		}
	}

	/** The last one is in front. */
	private static final List<Panel> PANELS = new ArrayList<>(Arrays.stream(Category.values()).map(Panel::new).toList());

	private final Screen parent;
	private final Dashboard dashboard = new Dashboard();
	private final SettingRows rows = new SettingRows(true);
	private final Map<Object, Anim> anims = new IdentityHashMap<>();
	private Module expanded;
	private Panel held;
	private boolean moved;
	private double grabX;
	private double grabY;
	private int size;
	private long opened;

	public DropdownScreen(Screen parent) {
		super(Component.literal("Didi Client"));
		this.parent = parent;
	}

	public static void write(JsonObject json) {
		for (Panel panel : PANELS) {
			JsonObject saved = new JsonObject();
			if (panel.placed) {
				saved.addProperty("left", panel.x);
				saved.addProperty("top", panel.y);
			}

			saved.addProperty("open", panel.open);
			json.add(panel.category.name(), saved);
		}
	}

	public static void read(JsonObject json) {
		for (Panel panel : PANELS) {
			if (!(json.get(panel.category.name()) instanceof JsonObject saved)) continue;
			panel.placed = saved.has("left") && saved.has("top");

			if (panel.placed) {
				panel.x = saved.get("left").getAsInt();
				panel.y = saved.get("top").getAsInt();
			}

			panel.open = saved.get("open").getAsBoolean();
		}
	}

	private static int column(Category category) {
		return switch (category) {
			case DASHBOARD, BUDDY -> 0;
			case GAME, SKYBLOCK, LOOKS -> 1;
			case THEME -> 2;
		};
	}

	/** Under the others in its column, however tall those are right now. */
	private int startY(Category category) {
		int y = TOP;

		for (Category other : new Category[] {Category.DASHBOARD, Category.GAME, Category.SKYBLOCK, Category.BUDDY, Category.LOOKS}) {
			if (other == category) break;
			if (column(other) != column(category)) continue;
			Panel above = PANELS.stream().filter(panel -> panel.category == other).findFirst().orElseThrow();
			if (!above.placed) y += HEADER + Math.round(this.contentHeight(above) * this.anim(above).to(above.open, 16)) + 12;
		}

		return y;
	}

	private float scale() {
		// Wait for the size slider to be let go, or the menu would resize under the mouse.
		if (this.rows.dragging() != Modules.MENU_SIZE) this.size = Modules.MENU_SIZE.get();
		return MenuScreen.fit(this.size);
	}

	private int layoutW() {
		return (int) (this.width / this.scale());
	}

	private int layoutH() {
		return (int) (this.height / this.scale());
	}

	private Anim anim(Object key) {
		return this.anims.computeIfAbsent(key, _ -> new Anim(0));
	}

	/** Three columns next to each other, with as much air in between as there is room for. */
	private int offset(Panel panel) {
		if (panel.placed) return panel.x;
		int gap = Math.clamp((this.layoutW() - WIDTH * 3 - 16) / 2, 4, MAX_GAP);
		return (column(panel.category) - 1) * (WIDTH + gap) - WIDTH / 2;
	}

	private int left(Panel panel) {
		return Math.clamp(this.layoutW() / 2 + this.offset(panel), 2, Math.max(2, this.layoutW() - WIDTH - 2));
	}

	private int top(Panel panel) {
		return Math.clamp(panel.placed ? panel.y : this.startY(panel.category), 12, Math.max(12, this.barY() - HEADER - (panel.open ? ROW * 2 : 4)));
	}

	private int barX() {
		return (this.layoutW() - BAR_W) / 2;
	}

	private int barY() {
		return this.layoutH() - BAR_H - 4;
	}

	private int settingsHeight(Module module) {
		return Math.round(this.anim(module.settings).to(module == this.expanded ? this.rows.height(module) : 0, 18));
	}

	private int contentHeight(Panel panel) {
		if (panel.category == Category.DASHBOARD) return Dashboard.SMALL_HEIGHT + 3;
		return panel.modules().stream().mapToInt(module -> ROW + this.settingsHeight(module)).sum() + 3;
	}

	/** How much of the content can be seen, with the panel still opening or closing. */
	private int bodyHeight(Panel panel) {
		int room = this.barY() - 4 - this.top(panel) - HEADER;
		float open = this.anim(panel).to(panel.open, 16);
		return Math.round(Math.min(room, this.contentHeight(panel)) * open);
	}

	private void clampScroll(Panel panel) {
		int room = this.barY() - 4 - this.top(panel) - HEADER;
		panel.scroll = Math.clamp(panel.scroll, 0.0, Math.max(0, this.contentHeight(panel) - room));
	}

	private Panel panelAt(double mx, double my) {
		for (Panel panel : PANELS.reversed()) {
			if (Theme.inside(mx, my, this.left(panel), this.top(panel), WIDTH, HEADER + this.bodyHeight(panel))) return panel;
		}

		return null;
	}

	@Override
	public void tick() {
		if (!Modules.DROPDOWN.enabled()) this.minecraft.gui.setScreen(new MenuScreen(this.parent));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		if (this.minecraft.level == null) TitleBackdrop.draw(g, this.width, this.height);
		float shown = this.opened == 0 ? 0 : Anim.progress(this.opened, 0, 250);
		g.fill(0, 0, this.width, this.height, Theme.withAlpha(0x141413, shown * 0.45f));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int screenX, int screenY, float delta) {
		super.extractRenderState(g, screenX, screenY, delta);

		if (this.opened == 0) {
			this.opened = Util.getMillis();
			// Start as they were left, instead of folding out again.
			for (Panel panel : PANELS) this.anims.put(panel, new Anim(panel.open ? 1 : 0));
		}

		float scale = this.scale();
		int mouseX = (int) Math.floor(screenX / scale);
		int mouseY = (int) Math.floor(screenY / scale);
		Panel hovered = this.held != null ? this.held : this.panelAt(mouseX, mouseY);
		g.pose().pushMatrix();
		g.pose().scale(scale);

		for (Panel panel : PANELS) {
			// They drop in from above, one after another.
			float drop = 1 - Anim.overshoot(Anim.progress(this.opened, panel.category.ordinal() * 60, 320));
			g.pose().pushMatrix();
			g.pose().translate(0, -drop * this.layoutH());
			this.panel(g, panel, panel == hovered, mouseX, mouseY);
			g.pose().popMatrix();
		}

		this.bar(g, hovered, mouseX, mouseY);
		g.pose().popMatrix();
	}

	private void panel(GuiGraphicsExtractor g, Panel panel, boolean hovered, int mouseX, int mouseY) {
		this.clampScroll(panel);
		int x = this.left(panel);
		int y = this.top(panel);
		int body = this.bodyHeight(panel);
		int height = HEADER + body;

		// A buddy peeks over the panel you are pointing at.
		int peek = Math.round(this.anim(panel.category).to(hovered, 14) * Buddy.HEIGHT);

		if (peek > 0) {
			g.enableScissor(x, y - Buddy.HEIGHT - 1, x + WIDTH, y);
			Buddy.draw(g, x + WIDTH - Buddy.WIDTH - 8, y - peek, 1, false);
			g.disableScissor();
		}

		Theme.shadow(g, x, y, WIDTH, height);
		Theme.box(g, x - 1, y - 1, WIDTH + 2, height + 2, 3, Theme.accent());
		if (body > 0) Theme.box(g, x, y + HEADER - 3, WIDTH, body + 3, 3, Theme.background());
		g.fill(x, y + 3, x + WIDTH, y + HEADER, Theme.accent());
		Theme.fitted(g, panel.category.title, x + 8, y + 5, WIDTH - 30, Theme.INK);
		arrow(g, x + WIDTH - 12, y + 9, this.anim(panel).get(), Theme.INK);
		if (body == 0) return;

		g.enableScissor(x, y + HEADER, x + WIDTH, y + height - 1);
		int rowY = y + HEADER + 2 - (int) Math.round(panel.scroll);
		boolean inside = hovered && this.held == null && mouseY >= y + HEADER && mouseY < y + height;

		if (panel.category == Category.DASHBOARD) {
			this.dashboard.drawSmall(g, x, rowY, WIDTH, inside ? mouseX : -1, mouseY);
		}

		for (Module module : panel.modules()) {
			this.row(g, module, x, rowY, inside && Theme.inside(mouseX, mouseY, x, rowY, WIDTH, BOX));
			rowY += ROW + this.settingsHeight(module);
		}

		g.disableScissor();
		int content = this.contentHeight(panel);
		int room = body - 4;
		if (content <= body || this.anim(panel).get() < 1) return;
		int thumb = Math.max(10, room * body / content);
		int thumbY = y + HEADER + 2 + (int) Math.round(panel.scroll / (content - body) * (room - thumb));
		g.fill(x + WIDTH - 2, thumbY, x + WIDTH - 1, thumbY + thumb, Theme.muted());
	}

	private void row(GuiGraphicsExtractor g, Module module, int x, int y, boolean hovered) {
		float on = this.anim(module.id).to(module.toggles && module.enabled(), 16);
		float hover = this.anim(module).to(hovered, 16);
		int off = Theme.mix(Theme.card(), Theme.cardHover(), hover);
		int lit = Theme.mix(Theme.accent(), Theme.accentLight(), hover);
		int settings = this.settingsHeight(module);
		if (settings > 0) Theme.box(g, x + 3, y, WIDTH - 6, BOX + settings, 2, Theme.sidebar());
		Theme.box(g, x + 3, y, WIDTH - 6, BOX, 2, Theme.mix(off, lit, on));
		int text = Theme.mix(Theme.text(), Theme.INK, on);
		Theme.fitted(g, module.name, x + 9 + Math.round(hover * 2), y + 4, WIDTH - 34, text);
		if (module.settings.isEmpty()) return;
		arrow(g, x + WIDTH - 12, y + 8, Math.clamp(settings / (float) this.rows.height(module), 0f, 1f), text);
		if (settings == 0) return;
		g.enableScissor(x, y + BOX, x + WIDTH, y + BOX + settings);
		this.rows.draw(g, module, x + 3, y + BOX, WIDTH - 6);
		g.disableScissor();
	}

	/** Points right, and turns down as its list opens. */
	private static void arrow(GuiGraphicsExtractor g, int centerX, int centerY, float open, int color) {
		g.pose().pushMatrix();
		g.pose().translate(centerX + 0.5f, centerY);
		g.pose().rotate(open * (float) (Math.PI / 2));
		for (int i = 0; i < 3; i++) g.fill(i - 1, i - 3, i, 3 - i, color);
		g.pose().popMatrix();
	}

	private void bar(GuiGraphicsExtractor g, Panel hovered, int mouseX, int mouseY) {
		int x = this.barX();
		int y = this.barY();
		Theme.shadow(g, x, y, BAR_W, BAR_H);
		Theme.box(g, x - 1, y - 1, BAR_W + 2, BAR_H + 2, 3, Theme.accent());
		Theme.box(g, x, y, BAR_W, BAR_H, 3, Theme.background());
		this.barButton(g, "Normal menu", x + 2, y + 2, mouseX, mouseY);
		if (this.minecraft.level != null) this.barButton(g, "Move HUD", x + BAR_W - BUTTON - 2, y + 2, mouseX, mouseY);

		Module module = hovered == null || this.held != null ? null : this.moduleAt(hovered, mouseY);
		String text = hovered != null && this.held == null && hovered.category == Category.DASHBOARD ? SkyBlock.place()
				: module == null ? "Right click for settings, drag to move" : module.description;
		Theme.centered(g, text, x + BAR_W / 2, y + 6, BAR_W - BUTTON * 2 - 16, module == null ? Theme.muted() : Theme.text());
	}

	private void barButton(GuiGraphicsExtractor g, String text, int x, int y, int mouseX, int mouseY) {
		float hover = this.anim(text).to(Theme.inside(mouseX, mouseY, x, y, BUTTON, BAR_H - 4), 16);
		Theme.box(g, x, y, BUTTON, BAR_H - 4, 2, Theme.mix(Theme.cardHover(), Theme.track(), hover));
		Theme.centered(g, text, x + BUTTON / 2, y + 4, BUTTON - 8, Theme.text());
	}

	/** The module at this height, counting its settings. */
	private Module moduleAt(Panel panel, double my) {
		double y = this.top(panel) + HEADER;
		if (my < y) return null;
		y += 2 - Math.round(panel.scroll);

		for (Module module : panel.modules()) {
			double end = y + ROW + this.settingsHeight(module);
			if (my >= y && my < end) return module;
			y = end;
		}

		return null;
	}

	private double rowY(Panel panel, Module wanted) {
		double y = this.top(panel) + HEADER + 2 - Math.round(panel.scroll);

		for (Module module : panel.modules()) {
			if (module == wanted) return y;
			y += ROW + this.settingsHeight(module);
		}

		return y;
	}

	/** Left click switches a module; clicking its arrow or right clicking opens its settings. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x() / this.scale();
		double my = event.y() / this.scale();

		if (Theme.inside(mx, my, this.barX() + 2, this.barY() + 2, BUTTON, BAR_H - 4)) {
			Theme.clickSound();
			Modules.DROPDOWN.toggle();
			return true;
		}

		if (this.minecraft.level != null && Theme.inside(mx, my, this.barX() + BAR_W - BUTTON - 2, this.barY() + 2, BUTTON, BAR_H - 4)) {
			this.minecraft.gui.setScreen(new HudEditScreen(this));
			return true;
		}

		Panel panel = this.panelAt(mx, my);
		if (panel == null) return super.mouseClicked(event, doubleClick);
		PANELS.remove(panel);
		PANELS.add(panel);

		if (my < this.top(panel) + HEADER) {
			this.held = panel;
			this.moved = false;
			this.grabX = mx - this.left(panel);
			this.grabY = my - this.top(panel);
			return true;
		}

		if (panel.category == Category.DASHBOARD) {
			this.dashboard.clickSmall(mx, my, this.left(panel), this.top(panel) + HEADER + 2 - (int) Math.round(panel.scroll), WIDTH);
			return true;
		}

		Module module = this.moduleAt(panel, my);
		if (module == null) return true;
		Theme.clickSound();
		double below = my - this.rowY(panel, module);

		if (below >= BOX) {
			this.rows.click(module, mx, below - BOX, this.left(panel) + 3, WIDTH - 6);
			return true;
		}

		boolean right = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
		boolean arrow = mx >= this.left(panel) + WIDTH - 22;

		if (!module.settings.isEmpty() && (right || arrow || !module.toggles)) {
			this.expanded = module == this.expanded ? null : module;
		} else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			module.toggle();
		}

		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		double mx = event.x() / this.scale();
		double my = event.y() / this.scale();

		if (this.rows.dragging() != null) {
			this.rows.drag(mx);
			return true;
		}

		if (this.held == null) return super.mouseDragged(event, dx, dy);
		int x = (int) Math.round(mx - this.grabX);
		int y = (int) Math.round(my - this.grabY);
		// A shaky click should still fold the panel.
		if (!this.moved && Math.abs(x - this.left(this.held)) + Math.abs(y - this.top(this.held)) < 3) return true;
		this.moved = true;
		this.held.placed = true;
		this.held.x = x - this.layoutW() / 2;
		this.held.y = y;
		// Not further than it is drawn, or it would stick to the edge on the way back.
		this.held.x = this.left(this.held) - this.layoutW() / 2;
		this.held.y = this.top(this.held);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.held != null && !this.moved) {
			Theme.clickSound();
			this.held.open = !this.held.open;
		}

		this.held = null;
		this.rows.release();
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double screenX, double screenY, double scrollX, double scrollY) {
		Panel panel = this.panelAt(screenX / this.scale(), screenY / this.scale());
		if (panel == null) return false;
		panel.scroll -= scrollY * 14;
		this.clampScroll(panel);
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

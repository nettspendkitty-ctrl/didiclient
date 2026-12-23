package dev.didiclient.client.gui;

import dev.didiclient.client.Config;
import dev.didiclient.client.hud.HudModule;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the buddy and the panels around the screen. */
public class HudEditScreen extends Screen {
	private final Screen parent;
	private HudModule dragging;
	private double grabX;
	private double grabY;

	public HudEditScreen(Screen parent) {
		super(Component.literal("Move HUD"));
		this.parent = parent;
	}

	private static List<HudModule> modules() {
		return Modules.ALL.stream().filter(Module::enabled)
				.filter(HudModule.class::isInstance).map(HudModule.class::cast).filter(HudModule::visible).toList();
	}

	private boolean over(HudModule module, double mx, double my) {
		return Theme.inside(mx, my, module.x(this.width), module.y(this.height), module.width(), module.height());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x60141413);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		for (HudModule module : modules()) {
			boolean active = module == this.dragging || this.dragging == null && this.over(module, mouseX, mouseY);
			g.outline(module.x(this.width) - 1, module.y(this.height) - 1, module.width() + 2, module.height() + 2,
					active ? Theme.accent() : 0x80FAF9F5);
			module.renderAt(g);
		}

		String hint = "Drag things around. Esc to go back.";
		int w = Math.min(Theme.width(hint) + 16, this.width - 8);
		Theme.box(g, (this.width - w) / 2, this.height - 74, w, 16, 2, Theme.background());
		Theme.centered(g, hint, this.width / 2, this.height - 70, w - 12, Theme.text());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		// Last drawn is on top, so it is picked first.
		for (HudModule module : modules().reversed()) {
			if (this.over(module, event.x(), event.y())) {
				this.dragging = module;
				this.grabX = event.x() - module.x(this.width);
				this.grabY = event.y() - module.y(this.height);
				return true;
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.dragging == null) return super.mouseDragged(event, dx, dy);
		this.dragging.moveTo(event.x() - this.grabX, event.y() - this.grabY, this.width, this.height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.dragging = null;
		return super.mouseReleased(event);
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

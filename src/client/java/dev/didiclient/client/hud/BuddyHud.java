package dev.didiclient.client.hud;

import dev.didiclient.client.gui.Buddy;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The buddy keeps you company, and walks when you walk. */
public class BuddyHud extends HudModule {
	private final Setting.Slider size;

	public BuddyHud() {
		this(new Setting.Slider("Size", 2, 1, 5, 1));
	}

	private BuddyHud(Setting.Slider size) {
		super("buddy", "HUD buddy", "A friend who walks when you do", Category.BUDDY, true, false, 1, 1, size);
		this.size = size;
	}

	@Override
	public int width() {
		return Buddy.WIDTH * this.size.get();
	}

	@Override
	public int height() {
		return Buddy.HEIGHT * this.size.get();
	}

	@Override
	protected void render(GuiGraphicsExtractor g, int x, int y) {
		var player = Minecraft.getInstance().player;
		boolean walking = player != null && player.getDeltaMovement().horizontalDistanceSqr() > 0.001;
		Buddy.draw(g, x, y, this.size.get(), walking);
	}
}

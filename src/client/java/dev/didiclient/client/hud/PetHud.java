package dev.didiclient.client.hud;

import dev.didiclient.client.gui.HudEditScreen;
import dev.didiclient.client.gui.Sunset;
import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Category;
import dev.didiclient.client.module.Setting;
import dev.didiclient.client.skyblock.Pet;
import dev.didiclient.client.skyblock.SkyBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The pet that is out, with its picture. */
public class PetHud extends HudModule {
	private final Setting.Toggle pictureOnly;
	private final Setting.Slider size;

	public PetHud() {
		this(new Setting.Toggle("Only the picture", false), new Setting.Slider("Picture size", 1, 1, 4, 1));
	}

	private PetHud(Setting.Toggle pictureOnly, Setting.Slider size) {
		super("pet_hud", "Pet", "Which pet you have out", Category.SKYBLOCK, true, true, 0, 0, pictureOnly, size);
		this.pictureOnly = pictureOnly;
		this.size = size;
	}

	private static boolean example() {
		return Minecraft.getInstance().gui.screen() instanceof HudEditScreen && !known();
	}

	private static boolean known() {
		return SkyBlock.present() && !Pet.name().isEmpty();
	}

	private static String name() {
		return known() ? Pet.name() : "Your pet";
	}

	private static String level() {
		return known() ? Pet.level() == 0 ? "" : "Level " + Pet.level() : "Level 100";
	}

	@Override
	public boolean visible() {
		return known() || example();
	}

	private int picture() {
		return 16 * this.size.get();
	}

	private boolean hasPicture() {
		return example() || !Pet.picture().isEmpty();
	}

	@Override
	public int width() {
		int text = Math.max(Theme.width(name()), Theme.width(level()));
		int wide = this.hasPicture() ? this.picture() + 10 + (this.pictureOnly.value ? 0 : text + 10) : text + 16;
		return this.hasPicture() && this.pictureOnly.value ? wide : (wide + 15) / 16 * 16;
	}

	@Override
	public int height() {
		return this.hasPicture() ? Math.max(this.picture() + 10, this.pictureOnly.value ? 0 : 30) : 30;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, int x, int y) {
		if (!this.visible()) return;
		int h = this.height();
		boolean picture = this.hasPicture();
		Sunset.framed(g, x, y, this.width(), h);
		if (picture) Sunset.tile(g, x + 3, y + 3, this.picture() + 4, h - 6);

		if (picture) {
			ItemStack item = example() ? new ItemStack(Items.BONE) : Pet.picture();
			g.pose().pushMatrix();
			g.pose().translate(x + 5, y + (h - this.picture()) / 2f);
			g.pose().scale(this.size.get());
			g.item(item, 0, 0);
			g.pose().popMatrix();
			if (this.pictureOnly.value) return;
		}

		int left = picture ? this.picture() + 9 : 3;
		Sunset.tile(g, x + left, y + 3, this.width() - left - 3, h - 6);
		int textX = x + left + 5;
		boolean level = !level().isEmpty();
		Theme.text(g, name(), textX, y + h / 2 - (level ? 9 : 4), Theme.text());
		if (level) Theme.text(g, level(), textX, y + h / 2 + 2, Theme.muted());
	}
}

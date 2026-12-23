package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import dev.didiclient.client.skyblock.Pet;
import dev.didiclient.client.skyblock.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * SkyBlock's pets and loadouts as cards instead of a chest. It is the same menu underneath: a click on a card is
 * one click on its slot. Without anything it knows in there, the normal menu stays.
 */
public final class CardMenu {
	public static final List<String> LAYOUTS = List.of("Grid", "Wheel", "Line");
	private static final int GAP = 8;
	private static final int BUTTON = 22;
	private static final int COLUMNS = 9;
	/** Room for the title, and for the buddy who walks around the panel. */
	private static final int TITLE = 24;
	private static final int ABOVE = 12;
	private static final int PAD = 10;
	private static final String NORMAL = "Normal view";

	/** A slot with its text, and for a loadout the armour above it. */
	private record Card(Slot slot, String title, String subtitle, List<ItemStack> armor, boolean picked, int x, int y) {
	}

	/** The panel it all stands on is at {@code left}, {@code top}, and {@code middle} is the middle of the cards. */
	private record Layout(List<Card> cards, List<Slot> buttons, float scale, int w, int h, String title,
			int left, int top, int panelW, int panelH, int middle) {
	}

	/** Screens where you asked for the normal menu. */
	private static final Map<Screen, Boolean> NORMAL_VIEW = new WeakHashMap<>();
	private static Screen screen;
	private static Layout layout;
	private static int read;

	private CardMenu() {
	}

	/** Whether this screen is drawn as cards. */
	public static boolean active(Screen current) {
		return current != null && current == screen && layout != null;
	}

	private static Layout layout(AbstractContainerScreen<?> current, int width, int height) {
		if (NORMAL_VIEW.containsKey(current) || !SkyBlock.present()) return null;
		String title = SkyBlock.plain(current.getTitle().getString()).strip();
		String kind = title.replaceFirst("^\\(\\d+/\\d+\\) ", "");
		boolean pets = kind.startsWith("Pets") && Modules.PET_MENU.enabled();
		boolean loadouts = kind.startsWith("Loadouts") && Modules.LOADOUT_MENU.enabled();
		if (!pets && !loadouts) return null;

		List<Slot> slots = current.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory)).toList();
		List<Card> cards = new ArrayList<>();
		List<Slot> buttons = new ArrayList<>();
		List<ItemStack> used = new ArrayList<>();

		for (Slot slot : slots) {
			ItemStack item = slot.getItem();
			String name = SkyBlock.plain(item.getHoverName().getString()).strip();
			if (item.isEmpty() || name.isEmpty()) continue;
			String lore = lore(item);

			if (pets && Pet.isPet(name)) {
				int end = name.indexOf(']');
				int start = name.lastIndexOf('[', end);
				cards.add(new Card(slot, name.substring(end + 1).strip(), "Level " + name.substring(start + 5, end), List.of(),
						lore.contains("Click to despawn"), 0, 0));
			} else if (loadouts && lore.toLowerCase().contains("click to equip")) {
				// The armour stands in the same column, above the button that puts it on.
				List<ItemStack> armor = new ArrayList<>();

				for (int above = slot.getContainerSlot() - COLUMNS; above >= 0; above -= COLUMNS) {
					ItemStack piece = above < slots.size() ? slots.get(above).getItem() : ItemStack.EMPTY;
					if (piece.isEmpty() || SkyBlock.plain(piece.getHoverName().getString()).isBlank()) continue;
					armor.addFirst(piece);
					used.add(piece);
				}

				cards.add(new Card(slot, name, armor.isEmpty() ? "" : armor.size() + (armor.size() == 1 ? " piece" : " pieces"), armor, false, 0, 0));
			} else {
				buttons.add(slot);
			}
		}

		if (cards.isEmpty()) return null;
		buttons.removeIf(slot -> used.contains(slot.getItem()));
		return place(cards, buttons, title, pets, width, height);
	}

	private static String lore(ItemStack item) {
		var lore = item.get(DataComponents.LORE);
		if (lore == null) return "";
		StringBuilder text = new StringBuilder();
		lore.lines().forEach(line -> text.append(SkyBlock.plain(line.getString())).append('\n'));
		return text.toString();
	}

	/** Finds the biggest size at which every card fits, up to the one that was picked. */
	private static Layout place(List<Card> cards, List<Slot> buttons, String title, boolean pets, int width, int height) {
		int w = pets ? 84 : 76;
		int h = pets ? 46 : 74;
		int count = cards.size();
		String kind = LAYOUTS.get(pets ? Modules.PET_LAYOUT.get() : 0);
		float wanted = pets ? Modules.PET_CARD_SIZE.get() / 100f : 1;
		float roomW = width - 8 - PAD * 2;
		float roomH = height - ABOVE - 4 - TITLE - under(buttons);

		if (kind.equals("Wheel") && count > 2 && count <= 12) {
			float radius = 1;
			List<Card> placed = wheel(cards, w, h, radius);

			// Bigger until no card touches another one.
			while (touching(placed, w, h)) {
				radius += 0.05f;
				placed = wheel(cards, w, h, radius);
			}

			float scale = Math.min(wanted, Math.min(roomW / (w * (radius * 2 + 1)), roomH / (h * (radius * 2 + 1))));
			return panel(placed, buttons, scale, w, h, title, width, height);
		}

		int best = count;
		float scale = 0;

		for (int columns = 1; columns <= count; columns++) {
			// One line, as long as it can still be read.
			if (kind.equals("Line") && count <= 9 && columns != count) continue;
			int rows = (count + columns - 1) / columns;
			float fits = Math.min(wanted, Math.min(roomW / (columns * (w + GAP) - GAP), roomH / (rows * (h + GAP) - GAP)));

			if (fits >= scale) {
				scale = fits;
				best = columns;
			}
		}

		int rows = (count + best - 1) / best;
		List<Card> placed = new ArrayList<>();

		for (int i = 0; i < count; i++) {
			int inRow = i / best == rows - 1 ? count - best * (rows - 1) : best;
			placed.add(at(cards.get(i), (i % best) * (w + GAP) - (inRow * (w + GAP) - GAP) / 2, i / best * (h + GAP) - (rows * (h + GAP) - GAP) / 2));
		}

		return panel(placed, buttons, scale, w, h, title, width, height);
	}

	private static List<Card> wheel(List<Card> cards, int w, int h, float radius) {
		List<Card> placed = new ArrayList<>();

		for (int i = 0; i < cards.size(); i++) {
			double angle = i * Math.PI * 2 / cards.size() - Math.PI / 2;
			placed.add(at(cards.get(i), (int) Math.round((radius * Math.cos(angle) - 0.5) * w), (int) Math.round((radius * Math.sin(angle) - 0.5) * h)));
		}

		return placed;
	}

	private static boolean touching(List<Card> cards, int w, int h) {
		for (Card a : cards) {
			for (Card b : cards) {
				if (a != b && Math.abs(a.x - b.x) < w + GAP / 2 && Math.abs(a.y - b.y) < h + GAP / 2) return true;
			}
		}

		return false;
	}

	private static Card at(Card card, int x, int y) {
		return new Card(card.slot, card.title, card.subtitle, card.armor, card.picked, x, y);
	}

	/** The room that the buttons take under the cards. */
	private static int under(List<Slot> buttons) {
		return buttons.isEmpty() ? PAD : PAD * 2 + BUTTON;
	}

	/** Fits the panel around the cards. */
	private static Layout panel(List<Card> cards, List<Slot> buttons, float scale, int w, int h, String title, int width, int height) {
		int side = 0;
		int up = 0;
		int down = 0;

		for (Card card : cards) {
			side = Math.max(side, Math.max(-card.x, card.x + w));
			up = Math.max(up, -card.y);
			down = Math.max(down, card.y + h);
		}

		int inside = Math.max(Math.round(side * 2 * scale), Math.max(buttons.size() * (BUTTON + 4), Theme.width(title) + normalW() + 12));
		// In steps, because the view behind it is painted for each size.
		int panelW = Math.min(width - 8, (inside + PAD * 2 + 15) / 16 * 16);
		int panelH = TITLE + Math.round((up + down) * scale) + under(buttons);
		int top = Math.max(ABOVE, (height - panelH) / 2);
		return new Layout(cards, buttons, scale, w, h, title, (width - panelW) / 2, top, panelW, panelH, top + TITLE + Math.round(up * scale));
	}

	private static int buttonX(int i, int width) {
		return width / 2 - layout.buttons.size() * (BUTTON + 4) / 2 + i * (BUTTON + 4) + 2;
	}

	private static int buttonY() {
		return layout.top + layout.panelH - BUTTON - PAD;
	}

	private static int normalX() {
		return layout.left + layout.panelW - normalW() - 5;
	}

	private static int normalW() {
		return Theme.width(NORMAL) + 14;
	}

	/** Reads the menu again now and then, because the server fills it bit by bit. */
	public static boolean update(AbstractContainerScreen<?> current) {
		if (current != screen || read++ % 4 == 0) {
			if (current != screen) read = 1;
			screen = current;
			layout = layout(current, current.width, current.height);
		}

		return layout != null;
	}

	/** The slot under the mouse, or null. */
	public static Slot slotAt(double mx, double my, int width, int height) {
		if (layout == null) return null;
		double x = (mx - width / 2.0) / layout.scale;
		double y = (my - layout.middle) / layout.scale;

		for (Card card : layout.cards) {
			if (Theme.inside(x, y, card.x, card.y, layout.w, layout.h)) return card.slot;
		}

		for (int i = 0; i < layout.buttons.size(); i++) {
			if (Theme.inside(mx, my, buttonX(i, width), buttonY(), BUTTON, BUTTON)) return layout.buttons.get(i);
		}

		return null;
	}

	/** The slot of the card with this number, or null. */
	public static Slot numbered(int number) {
		return layout != null && Modules.CARD_KEYS.value && number >= 1 && number <= layout.cards.size() ? layout.cards.get(number - 1).slot : null;
	}

	/** The middle of that button. */
	public static int[] normalButton() {
		return new int[] {normalX() + normalW() / 2, layout.top + 13};
	}

	/** Whether the click was on the button that brings the chest back. */
	public static boolean toNormal(double mx, double my, int width) {
		if (!Theme.inside(mx, my, normalX(), layout.top + 5, normalW(), 16)) return false;
		NORMAL_VIEW.put(screen, true);
		layout = null;
		Theme.clickSound();
		return true;
	}

	public static void draw(GuiGraphicsExtractor g, int width, int height, int mouseX, int mouseY) {
		Slot hovered = slotAt(mouseX, mouseY, width, height);
		Sunset.framed(g, layout.left, layout.top, layout.panelW, layout.panelH);
		InventorySkin.buddy(g, screen, layout.left, layout.top, layout.panelW, layout.panelH);
		Theme.fitted(g, layout.title, layout.left + PAD, layout.top + 9, layout.panelW - normalW() - PAD * 2 - 4, Theme.text());
		boolean onNormal = Theme.inside(mouseX, mouseY, normalX(), layout.top + 5, normalW(), 16);
		if (onNormal) Theme.box(g, normalX() - 1, layout.top + 4, normalW() + 2, 18, 3, Theme.accent());
		Sunset.tile(g, normalX(), layout.top + 5, normalW(), 16);
		Theme.centered(g, NORMAL, normalX() + normalW() / 2, layout.top + 9, normalW() - 8, Theme.text());

		g.pose().pushMatrix();
		g.pose().translate(width / 2f, layout.middle);
		g.pose().scale(layout.scale);
		for (int i = 0; i < layout.cards.size(); i++) card(g, layout.cards.get(i), i + 1, layout.cards.get(i).slot == hovered);
		g.pose().popMatrix();

		for (int i = 0; i < layout.buttons.size(); i++) {
			Slot slot = layout.buttons.get(i);
			int x = buttonX(i, width);
			if (slot == hovered) Theme.box(g, x - 1, buttonY() - 1, BUTTON + 2, BUTTON + 2, 3, Theme.accent());
			Sunset.tile(g, x, buttonY(), BUTTON, BUTTON);
			g.item(slot.getItem(), x + 3, buttonY() + 3);
		}
	}

	private static void card(GuiGraphicsExtractor g, Card card, int number, boolean hovered) {
		int w = layout.w;
		int h = layout.h;
		if (card.picked || hovered) Theme.box(g, card.x - 1, card.y - 1, w + 2, h + 2, 3, hovered ? Theme.accentLight() : Theme.accent());
		Sunset.tile(g, card.x, card.y, w, h);
		int middle = card.x + w / 2;

		if (card.armor.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(middle - 11, card.y + 2);
			g.pose().scale(1.375f);
			g.item(card.slot.getItem(), 0, 0);
			g.pose().popMatrix();
		} else {
			// Two by two, like helmet and chestplate over leggings and boots.
			for (int i = 0; i < Math.min(4, card.armor.size()); i++) {
				g.item(card.armor.get(i), middle - 18 + i % 2 * 20, card.y + 7 + i / 2 * 19);
			}
		}

		// The pet that is out has company.
		if (card.picked) Buddy.draw(g, card.x + w - Buddy.WIDTH - 5, card.y + 7, 1, Modules.ANIMATIONS.enabled());
		Theme.centered(g, card.title, middle, card.y + h - 21, w - 10, Theme.text());
		Theme.centered(g, card.picked ? "Out now" : card.subtitle, middle, card.y + h - 11, w - 10, card.picked ? Theme.accent() : Theme.muted());
		if (Modules.CARD_KEYS.value && number <= 9) Theme.text(g, String.valueOf(number), card.x + 5, card.y + 5, Theme.muted());
	}
}

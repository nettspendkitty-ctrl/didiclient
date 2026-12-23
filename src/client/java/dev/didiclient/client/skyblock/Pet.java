package dev.didiclient.client.skyblock;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

/** The pet that is out right now. Its picture is remembered from the last time you opened the pets menu. */
public final class Pet {
	private static final Pattern NAME = Pattern.compile("\\[Lvl (\\d+)] (.+?)(?: *\\* *)?$");
	private static final Pattern AUTOPET = Pattern.compile("^Autopet equipped your \\[Lvl (\\d+)] (.+?)! VIEW RULE");
	private static final Pattern SUMMONED = Pattern.compile("^You summoned your (.+?)!");
	private static final Map<String, ItemStack> PICTURES = new HashMap<>();
	private static final Map<String, Integer> LEVELS = new HashMap<>();
	private static String name = "";
	private static int level;

	private Pet() {
	}

	/** Whether this is the name of a pet, as in the pets menu. */
	public static boolean isPet(String text) {
		return NAME.matcher(text).find();
	}

	private static void set(String pet, int petLevel) {
		name = pet.strip();
		level = petLevel;
	}

	static void tab(String line) {
		Matcher matcher = NAME.matcher(line);
		if (matcher.find()) set(matcher.group(2), Integer.parseInt(matcher.group(1)));
	}

	static void chat(String message) {
		Matcher autopet = AUTOPET.matcher(message);
		Matcher summoned = SUMMONED.matcher(message);
		if (autopet.find()) set(autopet.group(2), Integer.parseInt(autopet.group(1)));
		else if (summoned.find()) set(summoned.group(1), LEVELS.getOrDefault(summoned.group(1), 0));
		else if (message.startsWith("You despawned your ")) set("", 0);
	}

	static void readMenu(AbstractContainerScreen<?> screen) {
		if (!SkyBlock.plain(screen.getTitle().getString()).matches("^(?:\\(\\d+/\\d+\\) )?Pets.*")) return;

		for (var slot : screen.getMenu().slots) {
			Matcher matcher = NAME.matcher(SkyBlock.plain(slot.getItem().getHoverName().getString()));
			if (!matcher.find()) continue;
			PICTURES.put(matcher.group(2), slot.getItem().copyWithCount(1));
			LEVELS.put(matcher.group(2), Integer.parseInt(matcher.group(1)));
		}
	}

	public static String name() {
		return name;
	}

	public static int level() {
		return level;
	}

	public static ItemStack picture() {
		return PICTURES.getOrDefault(name, ItemStack.EMPTY);
	}
}

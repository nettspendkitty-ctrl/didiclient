package dev.didiclient.client.skyblock;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Adds up the powder from chests, which the chat lists line by line. */
public final class Powder {
	/** Only indented, so a player who types this is not counted. */
	private static final Pattern LINE = Pattern.compile("^ {4,}(Mithril|Gemstone) Powder(?: x([\\d,]+))? *$");
	public static final Rate MITHRIL = new Rate();
	public static final Rate GEMSTONE = new Rate();
	private static long doubleUntil;
	private static int chests;

	private Powder() {
	}

	static void chat(String message) {
		for (String line : message.split("\n")) {
			Matcher matcher = LINE.matcher(line);

			if (matcher.find()) {
				double amount = matcher.group(2) == null ? 1 : SkyBlock.number(matcher.group(2));
				(matcher.group(1).equals("Mithril") ? MITHRIL : GEMSTONE).add(amount);
			} else if (line.contains("2X POWDER STARTED!")) {
				doubleUntil = SkyBlock.now() + 900_000;
			} else if (line.contains("2X POWDER ENDED!")) {
				doubleUntil = 0;
			} else if (line.contains("CHEST LOCKPICKED")) {
				chests++;
			}
		}
	}

	static void reset() {
		MITHRIL.reset();
		GEMSTONE.reset();
		chests = 0;
	}

	public static int chests() {
		return chests;
	}

	public static boolean any() {
		return MITHRIL.total() + GEMSTONE.total() > 0 || doubled() > 0;
	}

	/** How long powder still counts double. */
	public static long doubled() {
		return Math.max(0, doubleUntil - SkyBlock.now());
	}
}

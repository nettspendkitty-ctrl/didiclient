package dev.didiclient.client.skyblock;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Your pickaxe ability, from the player list and the chat. */
public final class Pickaxe {
	/** How many seconds each one lasts at first. */
	private static final Map<String, Integer> LASTS = Map.of("Mining Speed Boost", 20, "Maniac Miner", 35, "Tunnel Vision", 30,
			"Gemstone Infusion", 30, "Gemstone Fusion", 30, "Sheer Force", 30, "Anomalous Desire", 30, "Pickobulus", 0, "Hazardous Miner", 0, "Vein Seeker", 12);
	private static final Pattern LINE = Pattern.compile("(" + String.join("|", LASTS.keySet())
			+ "): (?:(Available|Ready)|(?:(\\d+)m ?)?(?:(\\d+)s)?)$");
	private static final Pattern USED = Pattern.compile("^You used your (.+?) Pickaxe Ability!");
	private static final Pattern AVAILABLE = Pattern.compile("^(.+?) is now available!$");

	private static String ability = "";
	private static long activeUntil;
	private static long readyAt;

	private Pickaxe() {
	}

	static void tab(String line) {
		Matcher matcher = LINE.matcher(line);
		if (!matcher.find()) return;
		boolean ready = matcher.group(2) != null;
		if (!ready && matcher.group(3) == null && matcher.group(4) == null) return;
		ability = matcher.group(1);
		long now = SkyBlock.now();

		if (ready) {
			// The list is a little behind right after using it.
			if (now > activeUntil) readyAt = 0;
			return;
		}

		int seconds = (matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3)) * 60)
				+ (matcher.group(4) == null ? 0 : Integer.parseInt(matcher.group(4)));
		long wanted = now + seconds * 1000L;
		// Only corrected when it is really off, so the seconds count down evenly.
		if (Math.abs(wanted - readyAt) > 1500) readyAt = wanted;
	}

	static void chat(String message) {
		Matcher used = USED.matcher(message);

		if (used.find()) {
			ability = used.group(1);
			activeUntil = SkyBlock.now() + LASTS.getOrDefault(ability, 0) * 1000L;
			readyAt = Math.max(readyAt, activeUntil);
			return;
		}

		Matcher available = AVAILABLE.matcher(message);

		if (available.find() && LASTS.containsKey(available.group(1))) {
			ability = available.group(1);
			activeUntil = 0;
			readyAt = 0;
		}
	}

	static void clear() {
		ability = "";
		activeUntil = 0;
		readyAt = 0;
	}

	public static String ability() {
		return ability;
	}

	public static boolean active() {
		return SkyBlock.now() < activeUntil;
	}

	public static boolean ready() {
		return SkyBlock.now() >= readyAt;
	}

	public static String state() {
		long now = SkyBlock.now();
		if (now < activeUntil) return "Active " + SkyBlock.time(activeUntil - now + 999);
		return now < readyAt ? SkyBlock.time(readyAt - now + 999) : "Ready";
	}
}

package dev.didiclient.client.skyblock;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;

/** Reads what Hypixel SkyBlock shows on screen: the sidebar for coins and the action bar for skill experience. */
public final class SkyBlock {
	private static final Pattern PURSE = Pattern.compile("(?:Purse|Piggy): ?([\\d,]+(?:\\.\\d+)?)");
	private static final Pattern SKILL = Pattern.compile("\\+([\\d,]+(?:\\.\\d+)?) "
			+ "(Farming|Mining|Combat|Foraging|Fishing|Enchanting|Alchemy|Carpentry|Taming|Runecrafting|Social|Hunting) "
			+ "\\(([\\d,.]+)([kKMB]?)(?:%|/([\\d,.]+)([kKMB]?))\\)");
	/** Coins from the bank are not income. The message and the sidebar can arrive in either order. */
	private static final int BANK_BEFORE = 2_000;
	private static final int BANK_AFTER = 4_000;

	private static Session session = new Session();
	private static int ticks;
	private static long skipped;
	private static boolean present;
	private static double purse = Double.NaN;
	private static String location = "";
	private static double lastGain;
	private static long lastGainAt = Long.MIN_VALUE / 2;
	private static long bankUntil;
	private static String skill = "";
	private static String lastMessage = "";
	private static double progress;
	/** Experience for the next level, or 0 if that is not known. */
	private static double needed;

	private SkyBlock() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (ticks++ % 10 == 0) update(client);
			if (!present) return;
			Mining.tick(client);
			Chests.tick(client);
			if (ticks % 5 == 0 && client.gui.screen() instanceof AbstractContainerScreen<?> screen) Pet.readMenu(screen);
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay || !present) return;
			// Line breaks separate the rewards of a chest.
			String text = message.getString().lines().map(SkyBlock::plain).collect(Collectors.joining("\n"));
			chat(text);
			Pickaxe.chat(text);
			Powder.chat(text);
			Chests.chat(text);
			Pet.chat(text);
		});
	}

	static long now() {
		return Util.getMillis() + skipped;
	}

	/** Lets a test pretend that time has passed. */
	public static void skip(long millis) {
		skipped += millis;
	}

	/** Without colour codes, and without the invisible symbols Hypixel hides in the sidebar. */
	public static String plain(String text) {
		return text.replaceAll("§.", "").replaceAll("[^\\x20-\\x7E]", "");
	}

	static double number(String digits) {
		return Double.parseDouble(digits.replace(",", ""));
	}

	private static void update(Minecraft client) {
		double coins = Double.NaN;
		present = false;

		if (client.level != null) {
			var scoreboard = client.level.getScoreboard();
			var sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);

			if (sidebar != null && plain(sidebar.getDisplayName().getString()).toUpperCase().contains("SKYBLOCK")) {
				present = true;

				for (var entry : scoreboard.listPlayerScores(sidebar)) {
					String line = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName()).getString();
					Matcher matcher = PURSE.matcher(plain(line));
					if (matcher.find()) coins = number(matcher.group(1));
					else if (line.contains("⏣")) location = plain(line).strip();
				}
			}
		}

		if (present && client.getConnection() != null) {
			for (var player : client.getConnection().getListedOnlinePlayers()) {
				if (player.getTabListDisplayName() == null) continue;
				String line = plain(player.getTabListDisplayName().getString()).stripTrailing();
				Pickaxe.tab(line);
				Pet.tab(line);
			}
		} else if (!present) {
			Chests.clear();
			Pickaxe.clear();
		}

		long now = now();
		session.tick(now, present);
		// After a trip through a lobby the first amount is only where we start from.
		if (coins > purse && now > bankUntil) {
			lastGain = coins - purse;
			lastGainAt = now;
			session.addCoins(lastGain, now);
		}

		purse = coins;
	}

	private static void chat(String message) {
		if (!message.startsWith("You have withdrawn ") || !message.contains(" coins")) return;
		long now = now();
		bankUntil = now + BANK_AFTER;
		if (now - lastGainAt < BANK_BEFORE) session.removeCoins(lastGain);
		lastGainAt = Long.MIN_VALUE / 2;
	}

	/** Called for every new text above the hotbar. */
	public static void actionBar(Component message) {
		if (!present) return;
		Matcher matcher = SKILL.matcher(plain(message.getString()));
		// The same text is sent again and again while it is visible.
		if (!matcher.find() || matcher.group().equals(lastMessage)) return;
		lastMessage = matcher.group();

		double amount = number(matcher.group(1));
		String name = matcher.group(2);
		double now = number(matcher.group(3)) * unit(matcher.group(4));
		double next = matcher.group(5) == null ? 0 : number(matcher.group(5)) * unit(matcher.group(6));
		boolean exact = matcher.group(5) != null && matcher.group(4).isEmpty();
		// The total also counts gains whose own message was never shown.
		if (exact && name.equals(skill) && next == needed && now > progress) amount = now - progress;

		skill = name;
		// A percentage is stored as it is, with nothing known to be needed.
		progress = now;
		needed = next;
		session.addXp(name, amount, now());
	}

	private static double unit(String letter) {
		return switch (letter) {
			case "k", "K" -> 1e3;
			case "M" -> 1e6;
			case "B" -> 1e9;
			default -> 1;
		};
	}

	public static Session session() {
		return session;
	}

	public static void reset() {
		session = new Session();
		Powder.reset();
		Mining.reset();
		lastGainAt = Long.MIN_VALUE / 2;
	}

	/** Coins in your purse, or NaN when there is no purse to see. */
	public static double purse() {
		return purse;
	}

	/** Whether you are on SkyBlock right now. */
	public static boolean present() {
		return present;
	}

	public static String state() {
		return !present ? "Not on SkyBlock" : session.idle(now()) ? "Paused" : session.active() == 0 ? "Ready" : "Tracking";
	}

	/** Where you are, or what to do. */
	public static String place() {
		if (!present) return "Join Hypixel SkyBlock to track";
		if (session.idle(now())) return "Paused until you earn something";
		return location.isEmpty() ? "On SkyBlock" : location;
	}

	/** The skill you last got experience in. */
	public static String skillLine() {
		if (skill.isEmpty()) return "No skill XP yet";
		if (needed == 0) return skill;
		double rate = session.xpPerHour(skill);
		String level = skill + " " + (int) (progress / needed * 100) + "%";
		if (!(rate > 0) || progress >= needed) return level;
		return level + ", level up in " + time((long) ((needed - progress) / rate * 3_600_000));
	}

	public static String time(long millis) {
		long seconds = millis / 1000;
		if (seconds < 60) return seconds + "s";
		if (seconds < 3600) return seconds / 60 + "m " + seconds % 60 + "s";
		if (seconds < 360_000) return seconds / 3600 + "h " + seconds / 60 % 60 + "m";
		return seconds / 3600 + "h";
	}
}

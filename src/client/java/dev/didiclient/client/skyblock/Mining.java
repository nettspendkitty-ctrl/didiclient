package dev.didiclient.client.skyblock;

import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Modules;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Counts the blocks you mine of one material, and shows which blocks of the same kind are next to the one you look at. */
public final class Mining {
	private static final Pattern TITLE = Pattern.compile("^(.+?) Collection$");
	private static final Pattern TOTAL = Pattern.compile("^Total Collected: ([\\d,]+)$");
	/** Which material a block is, by its name without "deepslate_" and "_ore". Glass goes by its colour. */
	private static final Map<String, String> MATERIALS = Map.ofEntries(
			Map.entry("prismarine", "Mithril"), Map.entry("dark_prismarine", "Mithril"), Map.entry("prismarine_bricks", "Mithril"),
			Map.entry("light_blue_wool", "Mithril"), Map.entry("gray_wool", "Mithril"), Map.entry("cyan_terracotta", "Mithril"),
			Map.entry("polished_diorite", "Titanium"), Map.entry("stone", "Cobblestone"), Map.entry("cobblestone", "Cobblestone"),
			Map.entry("gold", "Gold"), Map.entry("gold_block", "Gold"), Map.entry("iron", "Iron"), Map.entry("iron_block", "Iron"),
			Map.entry("coal", "Coal"), Map.entry("coal_block", "Coal"), Map.entry("diamond", "Diamond"), Map.entry("diamond_block", "Diamond"),
			Map.entry("emerald", "Emerald"), Map.entry("emerald_block", "Emerald"), Map.entry("lapis", "Lapis"), Map.entry("lapis_block", "Lapis"),
			Map.entry("redstone", "Redstone"), Map.entry("redstone_block", "Redstone"), Map.entry("nether_quartz", "Quartz"),
			Map.entry("quartz_block", "Quartz"), Map.entry("netherrack", "Netherrack"), Map.entry("end_stone", "End Stone"),
			Map.entry("obsidian", "Obsidian"), Map.entry("packed_ice", "Glacite"),
			Map.entry("red_stained_glass", "Gemstone Ruby"), Map.entry("orange_stained_glass", "Gemstone Amber"),
			Map.entry("light_blue_stained_glass", "Gemstone Sapphire"), Map.entry("lime_stained_glass", "Gemstone Jade"),
			Map.entry("purple_stained_glass", "Gemstone Amethyst"), Map.entry("yellow_stained_glass", "Gemstone Topaz"),
			Map.entry("magenta_stained_glass", "Gemstone Jasper"), Map.entry("white_stained_glass", "Gemstone Opal"),
			Map.entry("blue_stained_glass", "Gemstone Aquamarine"), Map.entry("brown_stained_glass", "Gemstone Citrine"),
			Map.entry("black_stained_glass", "Gemstone Onyx"), Map.entry("green_stained_glass", "Gemstone Peridot"));

	private static final Rate BLOCKS = new Rate();
	private static String material = "";
	/** What the collection menu said last, or -1. */
	private static double collected = -1;
	private static double collectedAtStart = -1;
	private static double blocksAtMenu;
	/** Per block, measured between two visits to the collection menu, or 0. */
	private static double yield;
	private static BlockPos aim;
	private static String aimed = "";
	private static long aimedAt;
	private static long attackedAt;

	private Mining() {
	}

	/** The material of a block, or an empty text if nobody mines it. */
	private static String material(BlockState state) {
		String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		if (name.startsWith("deepslate_")) name = name.substring(10);
		if (name.endsWith("_ore")) name = name.substring(0, name.length() - 4);
		if (name.endsWith("_pane")) name = name.substring(0, name.length() - 5);
		return MATERIALS.getOrDefault(name, "");
	}

	private static String shown(String material) {
		return material.startsWith("Gemstone ") ? material.substring(9) : material;
	}

	static void tick(Minecraft client) {
		if (client.level == null || client.player == null) return;
		long now = SkyBlock.now();

		if (client.options.keyAttack.isDown() && client.gui.screen() == null) attackedAt = now;

		// The block you were looking at has become something else while you were mining. It may have taken no time at all.
		if (aim != null && now - aimedAt < 1000 && now - attackedAt < 500 && !material(client.level.getBlockState(aim)).equals(aimed)) {
			broke(aimed);
			aim = null;
		}

		if (client.gui.screen() instanceof AbstractContainerScreen<?> screen) readMenu(screen);
		HitResult hit = client.hitResult;
		if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) return;
		BlockPos pos = block.getBlockPos();
		String found = material(client.level.getBlockState(pos));
		if (found.isEmpty()) return;

		aim = pos.immutable();
		aimed = found;
		aimedAt = now;

		if (Modules.MINING_SPREAD.enabled()) outline(client, pos, found);
	}

	/** Only blocks you can see: they need an open side, and what is in front of them hides them. */
	private static void outline(Minecraft client, BlockPos center, String wanted) {
		GizmoStyle style = GizmoStyle.strokeAndFill(Theme.accent(), Modules.LINE_WIDTH.get(), Theme.withAlpha(Theme.accent(), 0.15f));

		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
			if (pos.equals(center) || !material(client.level.getBlockState(pos)).equals(wanted)) continue;

			for (Direction side : Direction.values()) {
				if (client.level.getBlockState(pos.relative(side)).canOcclude()) continue;
				Gizmos.cuboid(new AABB(pos).inflate(0.004), style);
				break;
			}
		}
	}

	private static void broke(String what) {
		if (!what.equals(material)) {
			reset();
			material = what;
			collected = -1;
			collectedAtStart = -1;
			yield = 0;
		}

		BLOCKS.add(1);
	}

	private static void readMenu(AbstractContainerScreen<?> screen) {
		Matcher title = TITLE.matcher(SkyBlock.plain(screen.getTitle().getString()));
		if (!title.find()) return;
		String name = title.group(1).replace(" Ingot", "").replace(" Lazuli", "");
		boolean same = name.equals(material) || name.equals("Gemstone") && material.startsWith("Gemstone ");
		if (!same && BLOCKS.total() > 0) return;

		for (var slot : screen.getMenu().slots) {
			var lore = slot.getItem().get(DataComponents.LORE);
			if (lore == null) continue;

			for (var line : lore.lines()) {
				Matcher matcher = TOTAL.matcher(SkyBlock.plain(line.getString()).strip());
				if (!matcher.find()) continue;
				double total = SkyBlock.number(matcher.group(1));
				if (!same) material = name;
				double blocks = BLOCKS.total() - blocksAtMenu;
				if (collected >= 0 && total > collected && blocks > 0) yield = (total - collected) / blocks;
				if (collectedAtStart < 0) collectedAtStart = total;
				collected = total;
				blocksAtMenu = BLOCKS.total();
				return;
			}
		}
	}

	static void reset() {
		BLOCKS.reset();
		blocksAtMenu = 0;
		collectedAtStart = collected;
	}

	public static boolean any() {
		return BLOCKS.total() > 0;
	}

	public static String material() {
		return shown(material);
	}

	public static double blocks() {
		return BLOCKS.total();
	}

	public static double blocksPerHour() {
		return BLOCKS.perHour();
	}

	public static double yield() {
		return yield;
	}

	/** The collection right now: the last known total and an estimate of what came after. */
	public static double collected() {
		return collected < 0 ? Double.NaN : collected + (BLOCKS.total() - blocksAtMenu) * yield;
	}

	public static double itemsPerHour() {
		return yield == 0 ? Double.NaN : BLOCKS.perHour(collected() - collectedAtStart);
	}
}

package dev.didiclient.client.looks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.didiclient.client.module.Modules;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

/** How your own hand looks in first person. Only drawing: what the server gets to know stays the same. */
public final class Hand {
	public static final List<String> SWINGS = List.of("Normal", "Inspect", "Jab", "Uppercut", "Backhand", "Wrist spin",
			"Forward flip", "Corkscrew", "Spiral in", "Spiral out");
	private static final long TICK = 50;
	private static final int NORMAL_TICKS = 6;

	private static float lastSwing;
	private static long swingStarted;
	private static LivingEntity.SwingDescription last;

	private Hand() {
	}

	/** How far the swing is, from 0 to 1, on a clock of our own if its length was changed. */
	public static float swing(float vanilla, InteractionHand hand, ItemStack item) {
		if (!Modules.HAND.enabled() || hand != InteractionHand.MAIN_HAND) return vanilla;
		if (Modules.NO_BOW_SWING.value && item.getItem() instanceof BowItem) return 0;
		int ticks = Modules.SWING_LENGTH.get();
		boolean finish = Modules.FINISH_SWING.value;
		boolean started = vanilla > 0 && (lastSwing == 0 || vanilla < lastSwing);
		lastSwing = vanilla;
		if (ticks == 0 && !finish) return vanilla;

		long now = Util.getMillis();
		long length = length();
		if (started && (!finish || now - swingStarted >= length)) swingStarted = now;
		float swing = (now - swingStarted) / (float) length;
		return swing < 1 ? swing : 0;
	}

	/** The swing to draw, which is the last one again while ours is still going. */
	public static LivingEntity.SwingDescription current(LivingEntity.SwingDescription swing) {
		if (swing != null) return last = swing;
		boolean own = Modules.HAND.enabled() && (Modules.SWING_LENGTH.get() > 0 || Modules.FINISH_SWING.value);
		return own && last != null && last.hand() == InteractionHand.MAIN_HAND && Util.getMillis() - swingStarted < length() ? last : null;
	}

	private static long length() {
		int ticks = Modules.SWING_LENGTH.get();
		return (ticks == 0 ? NORMAL_TICKS : ticks) * TICK;
	}

	/** How far the item is lowered while you switch. */
	public static float lowered(float vanilla) {
		return Modules.HAND.enabled() && Modules.NO_EQUIP.value ? 0 : vanilla;
	}

	private static boolean applies(ItemStack item) {
		return Modules.HAND.enabled() && (!item.isEmpty() || Modules.EMPTY_HAND.value);
	}

	/** Before the arm is put in place. */
	public static void move(PoseStack pose, boolean right, ItemStack item) {
		if (!applies(item)) return;
		float side = right ? 1 : -1;
		pose.translate(side * Modules.HAND_X.get() / 100f, Modules.HAND_Y.get() / 100f, Modules.HAND_Z.get() / 100f);
	}

	/** Right before the item is drawn. */
	public static void turn(PoseStack pose, InteractionHand hand, boolean right, ItemStack item) {
		if (!applies(item)) return;
		float side = right ? 1 : -1;
		var client = Minecraft.getInstance();

		if (Modules.SWORD_BLOCK.value && hand == InteractionHand.MAIN_HAND && item.is(ItemTags.SWORDS) && client.player != null
				&& !client.player.isUsingItem() && client.options.keyUse.isDown() && client.gui.screen() == null) {
			// The pose the game has for blocking with something that is not a shield.
			pose.translate(side * -0.1414f, 0.08f, 0.1414f);
			pose.rotateDegrees(Axis.XP, -102.25f);
			pose.rotateDegrees(Axis.YP, side * 13.365f);
			pose.rotateDegrees(Axis.ZP, side * 78.05f);
		}

		pose.rotateDegrees(Axis.XP, Modules.HAND_PITCH.get());
		pose.rotateDegrees(Axis.YP, side * Modules.HAND_YAW.get());
		pose.rotateDegrees(Axis.ZP, side * Modules.HAND_ROLL.get());
		float size = Modules.HAND_SIZE.get() / 100f;
		pose.scale(size, size, size);
	}

	/** Moves the item for one of our own swings. False for the normal one. */
	public static boolean swingItem(PoseStack pose, float swing, int side) {
		if (!Modules.HAND.enabled() || Modules.SWING.get() == 0) return false;
		float out = (float) Math.sin(swing * Math.PI);
		// Once around, slow at both ends.
		float around = (1 - (float) Math.cos(swing * Math.PI)) / 2 * 360;

		switch (SWINGS.get(Modules.SWING.get())) {
			case "Inspect" -> {
				pose.translate(side * -0.25f * out, 0.15f * out, 0);
				pose.rotateDegrees(Axis.YP, side * 110 * out);
				pose.rotateDegrees(Axis.XP, 20 * out);
			}
			case "Jab" -> pose.translate(side * -0.15f * out, 0.05f * out, -0.6f * out);
			case "Uppercut" -> {
				pose.translate(side * -0.1f * out, 0.4f * out, -0.2f * out);
				pose.rotateDegrees(Axis.XP, 55 * out);
			}
			case "Backhand" -> {
				pose.translate(side * -0.45f * out, 0.05f * out, -0.2f * out);
				pose.rotateDegrees(Axis.YP, side * 75 * out);
				pose.rotateDegrees(Axis.ZP, side * 35 * out);
			}
			case "Wrist spin" -> pose.rotateDegrees(Axis.ZP, side * around);
			case "Forward flip" -> pose.rotateDegrees(Axis.XP, -around);
			case "Corkscrew" -> {
				pose.translate(side * -0.1f * out, 0, -0.5f * out);
				pose.rotateDegrees(Axis.ZP, side * around);
			}
			case "Spiral in" -> spiral(pose, side, 1 - swing, out);
			case "Spiral out" -> spiral(pose, side, swing, out);
			default -> { }
		}

		return true;
	}

	private static void spiral(PoseStack pose, int side, float at, float out) {
		double angle = at * Math.PI * 4;
		float radius = 0.28f * at * Math.min(1, out * 2);
		pose.translate(side * radius * (float) Math.cos(angle), radius * (float) Math.sin(angle), -0.25f * out);
	}
}

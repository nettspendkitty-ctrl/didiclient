package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** Little buddies that shoot out of every click, on every screen. */
public final class BuddyBurst {
	private static final int MAX = 200;
	private static final float GRAVITY = 420;
	private static final int[] COLORS = {Theme.ACCENT, Theme.ACCENT, Theme.ACCENT_LIGHT, 0xFFC4623F, 0xFFF2D5C4};
	private static final List<Flying> FLYING = new ArrayList<>();

	private BuddyBurst() {
	}

	/** Everything about a flight is fixed at launch, so its position only depends on its age. */
	private record Flying(float x, float y, float vx, float vy, float spin, float size, float unit, int color, long born, float life) {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((_, screen, _, _) -> {
			ScreenMouseEvents.beforeMouseClick(screen).register((_, event) -> {
				if (Modules.CLICK_BUDDIES.enabled()) spawn(event.x(), event.y(), Modules.CLICK_AMOUNT.get());
			});
			ScreenEvents.afterExtract(screen).register((_, graphics, _, _, _) -> {
				draw(graphics);
				BuddyCursor.update();
			});
		});
	}

	public static void spawn(double x, double y, int count) {
		ThreadLocalRandom random = ThreadLocalRandom.current();

		for (int i = 0; i < count && FLYING.size() < MAX; i++) {
			// Spread evenly around the circle with some wobble, thrown slightly upwards.
			double angle = (i + random.nextDouble(0.8)) / count * Math.PI * 2;
			double speed = random.nextDouble(70, 170);
			float unit = Scale.unit();
			FLYING.add(new Flying((float) x, (float) y,
					(float) (Math.cos(angle) * speed), (float) (Math.sin(angle) * speed) - 90,
					(float) random.nextDouble(-7, 7), (float) random.nextDouble(0.5, 1.1) * Modules.CLICK_SIZE.get() / 2, unit,
					Theme.tone(COLORS[random.nextInt(COLORS.length)]), Util.getMillis(), (float) random.nextDouble(0.7, 1.2)));
		}
	}

	public static int count() {
		return FLYING.size();
	}

	private static void draw(GuiGraphicsExtractor g) {
		long now = Util.getMillis();
		FLYING.removeIf(buddy -> (now - buddy.born) / 1000f >= buddy.life);
		if (FLYING.isEmpty()) return;
		g.nextStratum();

		for (Flying buddy : FLYING) {
			float age = (now - buddy.born) / 1000f;
			// Pops in fast, then shrinks away at the end.
			float size = buddy.size * Math.min(1, age * 14) * Math.min(1, (buddy.life - age) * 4);
			g.pose().pushMatrix();
			g.pose().translate(buddy.x + buddy.vx * age * buddy.unit,
					buddy.y + (buddy.vy * age + GRAVITY * age * age / 2) * buddy.unit);
			g.pose().rotate(buddy.spin * age);
			g.pose().scale(size * buddy.unit);
			Buddy.drawCentered(g, buddy.color);
			g.pose().popMatrix();
		}
	}
}

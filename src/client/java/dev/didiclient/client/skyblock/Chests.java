package dev.didiclient.client.skyblock;

import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Modules;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The treasure chests you uncover in the Crystal Hollows: where they are, how long they stay, and where to look to open them. */
public final class Chests {
	private static final int STAYS = 60_000;
	private static final int REACH = 10;
	/** The message and the chest can arrive in either order. */
	private static final int TOGETHER = 2_000;
	private static final Map<BlockPos, Long> FOUND = new HashMap<>();
	private static final Map<BlockPos, Long> APPEARED = new HashMap<>();
	private static long uncovered = Long.MIN_VALUE / 2;
	private static Vec3 lock;
	private static long lockAt;

	private Chests() {
	}

	/** Called before a block changes. */
	public static void block(BlockPos pos, BlockState state) {
		var client = Minecraft.getInstance();
		if (!SkyBlock.present() || client.player == null || client.level == null || !state.is(Blocks.CHEST) || client.level.getBlockState(pos).is(Blocks.CHEST)) return;
		if (pos.distToCenterSqr(client.player.position()) > REACH * REACH) return;
		APPEARED.put(pos.immutable(), SkyBlock.now());
	}

	public static void particle(ClientboundLevelParticlesPacket packet) {
		if (FOUND.isEmpty() || packet.particle().getType() != ParticleTypes.CRIT) return;
		Vec3 at = new Vec3(packet.x(), packet.y(), packet.z());

		for (BlockPos chest : FOUND.keySet()) {
			// On one of its sides. Sparks from your pickaxe are elsewhere.
			if (new AABB(chest).inflate(0.3).contains(at)) {
				lock = at;
				lockAt = SkyBlock.now();
				return;
			}
		}
	}

	static void chat(String message) {
		if (message.contains("You uncovered a treasure chest!")) {
			uncovered = SkyBlock.now();
		} else if (message.contains("CHEST LOCKPICKED") || message.contains("successfully picked the lock on this chest")) {
			var player = Minecraft.getInstance().player;
			lock = null;
			if (player == null) return;
			FOUND.keySet().stream().min((a, b) -> Double.compare(a.distToCenterSqr(player.position()), b.distToCenterSqr(player.position())))
					.ifPresent(FOUND::remove);
		}
	}

	static void tick(Minecraft client) {
		long now = SkyBlock.now();

		APPEARED.entrySet().removeIf(entry -> {
			if (Math.abs(entry.getValue() - uncovered) > TOGETHER) return now - entry.getValue() > TOGETHER;
			FOUND.put(entry.getKey(), entry.getValue());
			return true;
		});

		if (client.level == null) return;
		FOUND.keySet().removeIf(pos -> !client.level.getBlockState(pos).is(Blocks.CHEST));
		if (!Modules.CHESTS.enabled()) return;
		GizmoStyle style = GizmoStyle.strokeAndFill(Theme.accent(), Modules.CHEST_WIDTH.get(), Theme.withAlpha(Theme.accent(), 0.2f));

		FOUND.forEach((pos, since) -> {
			Gizmos.cuboid(new AABB(pos).deflate(0.06, 0, 0.06).setMaxY(pos.getY() + 0.88), style);
			long left = STAYS - (now - since);
			if (left > 0) Gizmos.billboardTextOverBlock(SkyBlock.time(left), pos, 0, left < 15_000 ? 0xFFFF6B5E : Theme.CREAM, 0.6f);
		});

		if (lock != null && now - lockAt < 1500 && !FOUND.isEmpty()) {
			Gizmos.cuboid(AABB.ofSize(lock, 0.16, 0.16, 0.16), GizmoStyle.fill(0xE6FAF9F5));
		}
	}

	static void clear() {
		FOUND.clear();
		APPEARED.clear();
		lock = null;
	}

	public static int count() {
		return FOUND.size();
	}

	public static boolean lockSeen() {
		return lock != null;
	}
}

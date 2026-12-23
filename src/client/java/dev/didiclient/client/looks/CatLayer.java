package dev.didiclient.client.looks;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.didiclient.client.DidiClient;
import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Modules;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;

/** Ears, whiskers and a tail on your own player. Nobody else can see them. */
public class CatLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final List<String> EARS = List.of("None", "Cat", "Floppy", "Huge floppy", "Bunny");
	public static final List<String> TAILS = List.of("None", "Cat", "Huge", "Bunny");
	private static final Identifier TEXTURE = DidiClient.id("textures/entity/cat.png");
	private static final int TAIL_PARTS = 5;

	private static ModelPart root;
	private static long lastMoved;
	private static double lastPosition;

	public CatLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	private static ModelPart root() {
		if (root != null) return root;
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition all = mesh.getRoot();

		// Outer and inner side apart, because they have their own colours. All with their base at 0.
		all.addOrReplaceChild("cat", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1, -0.5f, 3, 1, 1)
				.addBox(-1, -2, -0.5f, 2, 1, 1).addBox(-0.5f, -3, -0.5f, 1, 1, 1), PartPose.ZERO);
		all.addOrReplaceChild("cat_inner", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -2, -0.6f, 1, 2, 0.2f), PartPose.ZERO);
		all.addOrReplaceChild("floppy", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, 0, -0.5f, 3, 4, 1)
				.addBox(-1, 4, -0.5f, 2, 1, 1), PartPose.ZERO);
		all.addOrReplaceChild("floppy_inner", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, 1, -0.6f, 1, 3, 0.2f), PartPose.ZERO);
		all.addOrReplaceChild("bunny", CubeListBuilder.create().texOffs(0, 0).addBox(-1, -6, -0.5f, 2, 6, 1)
				.addBox(-0.5f, -7, -0.5f, 1, 1, 1), PartPose.ZERO);
		all.addOrReplaceChild("bunny_inner", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -6, -0.6f, 1, 5, 0.2f), PartPose.ZERO);
		all.addOrReplaceChild("whisker", CubeListBuilder.create().texOffs(0, 0).addBox(0, -0.1f, 0, 3.5f, 0.2f, 0.1f), PartPose.ZERO);
		all.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 0).addBox(-0.75f, 0, -0.75f, 1.5f, 2.6f, 1.5f), PartPose.ZERO);
		all.addOrReplaceChild("puff", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0, 3, 3, 2)
				.addBox(-1, -1, 2, 2, 2, 0.6f), PartPose.ZERO);
		root = LayerDefinition.create(mesh, 64, 32).bakeRoot();
		return root;
	}

	private static boolean own(AvatarRenderState state) {
		var player = Minecraft.getInstance().player;
		return player != null && state.id == player.getId();
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
		if (!Modules.CAT.enabled() || !own(state) || state.isInvisible) return;
		int fur = Theme.accent();
		int inner = Theme.accentLight();
		double time = Util.getMillis() / 1000.0;

		pose.pushPose();
		this.getParentModel().head.translateAndRotate(pose);
		// Now and then an ear twitches.
		float twitch = Modules.ANIMATIONS.enabled() && time % 5 < 0.25 ? (float) Math.sin(time % 5 / 0.25 * Math.PI * 2) * 0.2f : 0;

		for (int side = -1; side <= 1; side += 2) {
			float wiggle = side > 0 ? twitch : 0;

			switch (EARS.get(Modules.EARS.get())) {
				case "Cat" -> {
					this.part("cat", pose, collector, light, fur, side * 2.6f, -8, 0, 0, side * 0.12f + wiggle, 1);
					this.part("cat_inner", pose, collector, light, inner, side * 2.6f, -8, 0, 0, side * 0.12f + wiggle, 1);
				}
				case "Floppy" -> {
					this.part("floppy", pose, collector, light, fur, side * 3.6f, -8.4f, 0, 0, side * -0.75f + wiggle, 1);
					this.part("floppy_inner", pose, collector, light, inner, side * 3.6f, -8.4f, 0, 0, side * -0.75f + wiggle, 1);
				}
				case "Huge floppy" -> {
					this.part("floppy", pose, collector, light, fur, side * 3.6f, -8.6f, 0, 0, side * -0.6f + wiggle, 1.9f);
					this.part("floppy_inner", pose, collector, light, inner, side * 3.6f, -8.6f, 0, 0, side * -0.6f + wiggle, 1.9f);
				}
				case "Bunny" -> {
					this.part("bunny", pose, collector, light, fur, side * 1.9f, -8, 0, -0.1f, side * 0.1f + wiggle, 1);
					this.part("bunny_inner", pose, collector, light, inner, side * 1.9f, -8, 0, -0.1f, side * 0.1f + wiggle, 1);
				}
				default -> { }
			}

			if (Modules.WHISKERS.value) {
				for (int i = -1; i <= 1; i++) {
					// Turned around for the other side.
					float angle = side > 0 ? i * 0.16f : (float) Math.PI - i * 0.16f;
					this.part("whisker", pose, collector, light, Theme.CREAM, side * 1.6f, -1.8f + i * 0.5f, -4.15f, 0, angle, 1);
				}
			}
		}

		pose.popPose();
		String tail = TAILS.get(Modules.TAIL.get());
		if (tail.equals("None")) return;
		pose.pushPose();
		this.getParentModel().body.translateAndRotate(pose);

		if (tail.equals("Bunny")) {
			this.part("puff", pose, collector, light, Theme.CREAM, 0, 10.5f, 2, 0, 0, 1);
		} else {
			float size = tail.equals("Huge") ? 2 : 1;
			float speed = Modules.ANIMATIONS.enabled() ? 1.6f : 0;
			pose.translate(0, 10 / 16f, 2 / 16f);
			pose.scale(size, size, size);
			pose.mulPose(new Matrix4f().rotateX(0.95f + Math.min(1, state.walkAnimationSpeed) * 0.35f));

			for (int i = 0; i < TAIL_PARTS; i++) {
				// Every piece hangs on the one before it, so a small bend becomes a wave that curls up at the end.
				float sway = (float) Math.sin(time * speed - i * 0.7) * 0.16f;
				pose.mulPose(new Matrix4f().rotateZ(sway).rotateX(i == 0 ? 0 : 0.28f));
				this.part("tail", pose, collector, light, i == TAIL_PARTS - 1 ? inner : fur, 0, 0, 0, 0, 0, 1);
				pose.translate(0, 2.3f / 16, 0);
			}
		}

		pose.popPose();
	}

	/** Places a part in pixels and draws it. */
	private void part(String name, PoseStack pose, SubmitNodeCollector collector, int light, int color,
			float x, float y, float z, float xRot, float zRot, float size) {
		pose.pushPose();
		pose.translate(x / 16, y / 16, z / 16);
		pose.mulPose(new Matrix4f().rotateZ(zRot).rotateX(xRot));
		pose.scale(size, size, size);
		collector.submitModelPart(root().getChild(name), pose, RenderTypes.entityCutout(TEXTURE), light, OverlayTexture.NO_OVERLAY, null, color);
		pose.popPose();
	}

	public static void tick(Minecraft client) {
		if (client.player == null) return;
		var player = client.player;
		double position = player.getX() * 31 + player.getY() * 17 + player.getZ() * 7 + player.getYRot() + player.getXRot() * 3;

		if (position != lastPosition || player.isSwinging() || player.isUsingItem() || player.isPassenger()) {
			lastPosition = position;
			lastMoved = Util.getMillis();
		}
	}

	/** Sits down like a cat after standing still for a while. */
	public static void pose(PlayerModel model, AvatarRenderState state) {
		if (!Modules.CAT.enabled() || !Modules.AFK_POSE.value || !own(state) || state.isPassenger || state.isCrouching) return;
		long idle = Util.getMillis() - lastMoved - Modules.AFK_DELAY.get() * 1000L;
		if (idle <= 0) return;
		float down = Math.min(1, idle / 600f);
		down = down * down * (3 - 2 * down);

		// Bottom on the ground, knees up at the sides and both hands in front.
		for (ModelPart part : new ModelPart[] {model.head, model.body, model.rightArm, model.leftArm}) part.y += 9.5f * down;
		model.body.xRot += 0.32f * down;
		model.body.y -= down;
		model.body.z -= 3.2f * down;
		model.head.z -= 3.2f * down;
		model.head.y -= down;

		for (int side = -1; side <= 1; side += 2) {
			ModelPart leg = side < 0 ? model.rightLeg : model.leftLeg;
			leg.y += 9.8f * down;
			leg.x += side * 0.8f * down;
			leg.xRot += (-1.45f - leg.xRot) * down;
			leg.yRot += (side * -0.5f - leg.yRot) * down;
			ModelPart arm = side < 0 ? model.rightArm : model.leftArm;
			arm.z -= 3.4f * down;
			arm.x -= side * 1.6f * down;
			arm.xRot += (-0.42f - arm.xRot) * down;
			arm.zRot += (side * 0.12f - arm.zRot) * down;
		}
	}
}

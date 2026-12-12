package cn.salasasa.broadcast.client.render;

import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * 3D BlockEntityRenderer for:
 * - Security Camera (wall/corner/ceiling bracket + matte white/dark surveillance housing + lens + red REC LED)
 * - 2-meter Stand Camera (tripod legs + 1.85m telescoping column + broadcast cinema camera head that rotates live!)
 */
public class BroadcastCameraBlockEntityRenderer implements BlockEntityRenderer<BroadcastCameraBlockEntity> {
    private static final ResourceLocation WHITE_TEX = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    public BroadcastCameraBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(BroadcastCameraBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (BroadcastCameraManager.isActiveCameraBlock(be.getBlockPos())) return;
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(WHITE_TEX));
        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5);

        if (be.isStandCamera()) {
            renderStandCamera(vc, ps, be, packedLight);
        } else {
            renderSecurityCamera(vc, ps, be, packedLight);
        }
        ps.popPose();
    }

    private void renderStandCamera(VertexConsumer vc, PoseStack ps, BroadcastCameraBlockEntity be, int light) {
        Matrix4f mat = ps.last().pose();
        int tripodCol = 0xFF262A30;
        int metalCol = 0xFF3A404A;
        int accentCol = 0xFF545E6B;

        // Tripod feet & spread base (y = 0.0 -> 0.55)
        drawBox(vc, mat, -0.32f, 0.0f, -0.04f,  0.32f, 0.05f,  0.04f, tripodCol, tripodCol, light);
        drawBox(vc, mat, -0.04f, 0.0f, -0.32f,  0.04f, 0.05f,  0.32f, tripodCol, tripodCol, light);
        drawBox(vc, mat, -0.09f, 0.05f, -0.09f, 0.09f, 0.24f,  0.09f, metalCol, tripodCol, light);
        // Telescoping vertical column up to 1.82m (total camera height ~2.0m!)
        drawBox(vc, mat, -0.045f, 0.24f, -0.045f, 0.045f, 1.72f, 0.045f, metalCol, tripodCol, light);
        // Pan/tilt fluid head mount at y = 1.72..1.84
        drawBox(vc, mat, -0.08f, 1.72f, -0.08f, 0.08f, 1.82f, 0.08f, accentCol, metalCol, light);

        // Rotating broadcast camera head at y = 1.88
        ps.pushPose();
        ps.translate(0.0, 1.88, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-be.getCamYaw()));
        ps.mulPose(Axis.XP.rotationDegrees(be.getCamPitch()));
        Matrix4f hm = ps.last().pose();

        // Main broadcast camera chassis (+Z is forward look direction when yaw=0)
        drawBox(vc, hm, -0.11f, -0.09f, -0.22f, 0.11f, 0.11f, 0.18f, 0xFF22262C, 0xFF1A1D22, light);
        // Top carry handle & tally light bar
        drawBox(vc, hm, -0.03f, 0.11f, -0.14f, 0.03f, 0.16f, 0.12f, 0xFF343A42, 0xFF282D34, light);
        // Large telephoto lens barrel (+Z forward)
        drawBox(vc, hm, -0.07f, -0.06f, 0.18f, 0.07f, 0.07f, 0.30f, 0xFF1A1E24, 0xFF14171C, light);
        // Glass front lens element (deep blue-black glossy)
        drawBox(vc, hm, -0.055f, -0.045f, 0.295f, 0.055f, 0.055f, 0.31f, 0xFF102840, 0xFF102840, LightTexture.FULL_BRIGHT);
        // Glowing red LIVE tally LED on top front
        drawBox(vc, hm, -0.025f, 0.14f, 0.10f, 0.025f, 0.175f, 0.14f, 0xFFFF2A2A, 0xFFE52020, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    private void renderSecurityCamera(VertexConsumer vc, PoseStack ps, BroadcastCameraBlockEntity be, int light) {
        Matrix4f mat = ps.last().pose();
        Direction mount = be.getMountFace();
        int bracketCol = 0xFF3A4048;

        // Mounting plate flush against the wall/ceiling face
        float bx0 = -0.12f, by0 = 0.38f, bz0 = -0.12f, bx1 = 0.12f, by1 = 0.62f, bz1 = 0.12f;
        switch (mount) {
            case SOUTH -> drawBox(vc, mat, -0.10f, 0.40f, -0.50f, 0.10f, 0.60f, -0.42f, bracketCol, bracketCol, light);
            case NORTH -> drawBox(vc, mat, -0.10f, 0.40f,  0.42f, 0.10f, 0.60f,  0.50f, bracketCol, bracketCol, light);
            case EAST  -> drawBox(vc, mat, -0.50f, 0.40f, -0.10f, -0.42f, 0.60f, 0.10f, bracketCol, bracketCol, light);
            case WEST  -> drawBox(vc, mat,  0.42f, 0.40f, -0.10f,  0.50f, 0.60f, 0.10f, bracketCol, bracketCol, light);
            case DOWN  -> drawBox(vc, mat, -0.10f, 0.92f, -0.10f,  0.10f, 1.00f, 0.10f, bracketCol, bracketCol, light);
            default    -> drawBox(vc, mat, -0.10f, 0.00f, -0.10f,  0.10f, 0.08f, 0.10f, bracketCol, bracketCol, light);
        }
        // Short arm connecting mount to camera pivot at center (0, 0.5, 0)
        float armY = mount == Direction.DOWN ? 0.72f : 0.50f;
        drawBox(vc, mat, -0.04f, Math.min(armY, 0.50f), -0.04f, 0.04f, Math.max(armY, 0.50f) + 0.08f, 0.04f, bracketCol, bracketCol, light);

        // Angled bullet security camera body
        ps.pushPose();
        ps.translate(0.0, mount == Direction.DOWN ? 0.72 : 0.50, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-be.getCamYaw()));
        ps.mulPose(Axis.XP.rotationDegrees(be.getCamPitch()));
        Matrix4f hm = ps.last().pose();

        // Matte white weatherproof surveillance housing + black visor hood
        drawBox(vc, hm, -0.095f, -0.08f, -0.16f, 0.095f, 0.09f, 0.14f, 0xFFECEFF1, 0xFFD8DEE4, light);
        drawBox(vc, hm, -0.105f, 0.06f, -0.14f, 0.105f, 0.105f, 0.19f, 0xFF262B32, 0xFF1C2026, light);
        // Dark circular-style lens front
        drawBox(vc, hm, -0.065f, -0.055f, 0.135f, 0.065f, 0.055f, 0.165f, 0xFF101824, 0xFF0A1018, LightTexture.FULL_BRIGHT);
        // Glowing red REC indicator LED
        drawBox(vc, hm, 0.04f, 0.025f, 0.142f, 0.07f, 0.055f, 0.168f, 0xFFFF2222, 0xFFFF2222, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int topArgb, int sideArgb, int light) {
        int ta = (topArgb >>> 24) & 0xFF, tr = (topArgb >>> 16) & 0xFF, tg = (topArgb >>> 8) & 0xFF, tb = topArgb & 0xFF;
        int sa = (sideArgb >>> 24) & 0xFF, sr = (sideArgb >>> 16) & 0xFF, sg = (sideArgb >>> 8) & 0xFF, sb = sideArgb & 0xFF;
        // Top
        vc.addVertex(mat, x0, y1, z1).setColor(tr, tg, tb, ta).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(tr, tg, tb, ta).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        vc.addVertex(mat, x1, y1, z0).setColor(tr, tg, tb, ta).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        vc.addVertex(mat, x0, y1, z0).setColor(tr, tg, tb, ta).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        // Bottom
        vc.addVertex(mat, x0, y0, z0).setColor(sr, sg, sb, sa).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        vc.addVertex(mat, x1, y0, z0).setColor(sr, sg, sb, sa).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        vc.addVertex(mat, x1, y0, z1).setColor(sr, sg, sb, sa).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        vc.addVertex(mat, x0, y0, z1).setColor(sr, sg, sb, sa).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        // +Z
        vc.addVertex(mat, x0, y0, z1).setColor(sr, sg, sb, sa).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x1, y0, z1).setColor(sr, sg, sb, sa).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x1, y1, z1).setColor(sr, sg, sb, sa).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x0, y1, z1).setColor(sr, sg, sb, sa).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        // -Z
        vc.addVertex(mat, x1, y0, z0).setColor(sr, sg, sb, sa).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(mat, x0, y0, z0).setColor(sr, sg, sb, sa).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(mat, x0, y1, z0).setColor(sr, sg, sb, sa).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(mat, x1, y1, z0).setColor(sr, sg, sb, sa).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        // +X
        vc.addVertex(mat, x1, y0, z1).setColor(sr, sg, sb, sa).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
        vc.addVertex(mat, x1, y0, z0).setColor(sr, sg, sb, sa).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
        vc.addVertex(mat, x1, y1, z0).setColor(sr, sg, sb, sa).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(sr, sg, sb, sa).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
        // -X
        vc.addVertex(mat, x0, y0, z0).setColor(sr, sg, sb, sa).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
        vc.addVertex(mat, x0, y0, z1).setColor(sr, sg, sb, sa).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
        vc.addVertex(mat, x0, y1, z1).setColor(sr, sg, sb, sa).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
        vc.addVertex(mat, x0, y1, z0).setColor(sr, sg, sb, sa).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
    }

    @Override
    public boolean shouldRenderOffScreen(BroadcastCameraBlockEntity be) {
        return be.isStandCamera();
    }
}

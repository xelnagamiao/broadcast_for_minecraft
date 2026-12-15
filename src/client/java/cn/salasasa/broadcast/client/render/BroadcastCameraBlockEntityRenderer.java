package cn.salasasa.broadcast.client.render;

import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * 3D BlockEntityRenderer for:
 * - Security Camera (wall/corner/ceiling bracket + matte white/dark surveillance housing + lens + red REC LED)
 * - 2-meter Stand Camera (tripod legs + 1.85m telescoping column + broadcast cinema camera head that rotates live!)
 */
//? if >=1.21.9 {
/*public class BroadcastCameraBlockEntityRenderer implements BlockEntityRenderer<BroadcastCameraBlockEntity, BroadcastCameraBlockEntityRenderer.State> {
    public static class State extends BlockEntityRenderState {
        public BlockPos pos = BlockPos.ZERO;
        public boolean standCamera;
        public Direction mountFace = Direction.SOUTH;
        public float camYaw;
        public float camPitch;
    }
*///?} else {
public class BroadcastCameraBlockEntityRenderer implements BlockEntityRenderer<BroadcastCameraBlockEntity> {
//?}
    private static final ResourceLocation WHITE_TEX = cn.salasasa.broadcast.BroadcastMod.id("textures/misc/white.png");

    public BroadcastCameraBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {}

    //? if >=1.21.9 {
    /*@Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BroadcastCameraBlockEntity be, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumblingOverlay);
        state.pos = be.getBlockPos();
        state.standCamera = be.isStandCamera();
        state.mountFace = be.getMountFace();
        state.camYaw = be.getCamYaw();
        state.camPitch = be.getCamPitch();
    }

    @Override
    public void submit(State state, PoseStack ps, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (BroadcastCameraManager.isActiveCameraBlock(state.pos)) return;
        SubmitBufferSource sbs = new SubmitBufferSource();
        renderGeometry(sbs, ps, state.standCamera, state.mountFace, state.camYaw, state.camPitch, state.lightCoords);
        sbs.flush(collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
    *///?} else {
    @Override
    public void render(BroadcastCameraBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (BroadcastCameraManager.isActiveCameraBlock(be.getBlockPos())) return;
        renderGeometry(buffers::getBuffer, ps, be.isStandCamera(), be.getMountFace(), be.getCamYaw(), be.getCamPitch(), packedLight);
    }

    @Override
    public boolean shouldRenderOffScreen(BroadcastCameraBlockEntity be) {
        return be.isStandCamera();
    }
    //?}

    private void renderGeometry(RenderBuffers buffers, PoseStack ps, boolean standCamera, Direction mountFace,
                                float camYaw, float camPitch, int packedLight) {
        VertexConsumer vc = buffers.getBuffer(RenderCompat.entitySolid(WHITE_TEX));
        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5);

        if (standCamera) {
            renderStandCamera(vc, ps, camYaw, camPitch, packedLight);
        } else {
            renderSecurityCamera(vc, ps, mountFace, camYaw, camPitch, packedLight);
        }
        ps.popPose();
    }

    private void renderStandCamera(VertexConsumer vc, PoseStack ps, float camYaw, float camPitch, int light) {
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
        ps.mulPose(Axis.YP.rotationDegrees(-camYaw));
        ps.mulPose(Axis.XP.rotationDegrees(camPitch));
        Matrix4f hm = ps.last().pose();

        // Main broadcast camera chassis (+Z is forward look direction when yaw=0)
        drawBox(vc, hm, -0.11f, -0.09f, -0.22f, 0.11f, 0.11f, 0.18f, 0xFF22262C, 0xFF1A1D22, light);
        // Top carry handle & tally light bar
        drawBox(vc, hm, -0.03f, 0.11f, -0.14f, 0.03f, 0.16f, 0.12f, 0xFF343A42, 0xFF282D34, light);
        // Large telephoto lens barrel (+Z forward)
        drawBox(vc, hm, -0.07f, -0.06f, 0.18f, 0.07f, 0.07f, 0.30f, 0xFF1A1E24, 0xFF14171C, light);
        // Glass front lens element (deep blue-black glossy)
        drawBox(vc, hm, -0.055f, -0.045f, 0.295f, 0.055f, 0.055f, 0.31f, 0xFF102840, 0xFF102840, RenderCompat.FULL_BRIGHT);
        // Glowing red LIVE tally LED on top front
        drawBox(vc, hm, -0.025f, 0.14f, 0.10f, 0.025f, 0.175f, 0.14f, 0xFFFF2A2A, 0xFFE52020, RenderCompat.FULL_BRIGHT);
        ps.popPose();
    }

    private void renderSecurityCamera(VertexConsumer vc, PoseStack ps, Direction mount, float camYaw, float camPitch, int light) {
        Matrix4f mat = ps.last().pose();
        int bracketCol = 0xFF3A4048;

        // Mounting plate flush against the wall/ceiling face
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
        ps.mulPose(Axis.YP.rotationDegrees(-camYaw));
        ps.mulPose(Axis.XP.rotationDegrees(camPitch));
        Matrix4f hm = ps.last().pose();

        // Matte white weatherproof surveillance housing + black visor hood
        drawBox(vc, hm, -0.095f, -0.08f, -0.16f, 0.095f, 0.09f, 0.14f, 0xFFECEFF1, 0xFFD8DEE4, light);
        drawBox(vc, hm, -0.105f, 0.06f, -0.14f, 0.105f, 0.105f, 0.19f, 0xFF262B32, 0xFF1C2026, light);
        // Dark circular-style lens front
        drawBox(vc, hm, -0.065f, -0.055f, 0.135f, 0.065f, 0.055f, 0.165f, 0xFF101824, 0xFF0A1018, RenderCompat.FULL_BRIGHT);
        // Glowing red REC indicator LED
        drawBox(vc, hm, 0.04f, 0.025f, 0.142f, 0.07f, 0.055f, 0.168f, 0xFFFF2222, 0xFFFF2222, RenderCompat.FULL_BRIGHT);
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
}

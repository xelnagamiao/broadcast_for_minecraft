package cn.salasasa.broadcast.client.render;

import cn.salasasa.broadcast.block.BroadcastScreenBlock;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.client.BroadcastText;
import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Full-bright connected wall monitor renderer for BroadcastScreenBlockEntity.
 * Only the bottom-left master controller of a merged rectangle renders the seamless W x H display!
 */
//? if >=1.21.9 {
/*public class BroadcastScreenRenderer implements BlockEntityRenderer<BroadcastScreenBlockEntity, BroadcastScreenRenderer.State> {
    public static class State extends BlockEntityRenderState {
        public boolean shouldRender;
        public BlockPos pos = BlockPos.ZERO;
        public Direction facing = Direction.SOUTH;
        public int clusterW = 1;
        public int clusterH = 1;
        public boolean hasBinding;
        public boolean followBoardTurn;
        public int photoSeconds;
        public String snapshotJson = "";
        public JsonObject parsedSnapshot;
        public ResourceLocation liveTexId;
    }
*///?} else {
public class BroadcastScreenRenderer implements BlockEntityRenderer<BroadcastScreenBlockEntity> {
//?}
    private static final ResourceLocation WHITE_TEX = cn.salasasa.broadcast.BroadcastMod.id("textures/misc/white.png");
    private final Font font;
    private final java.util.WeakHashMap<BroadcastScreenBlockEntity, ScreenSnapshot> snapshots = new java.util.WeakHashMap<>();

    @FunctionalInterface
    private interface TextSink {
        void draw(PoseStack ps, String text, float x, float y, float z, float targetHeight, int color, boolean centered, int light);
    }

    private record ScreenSnapshot(String source, JsonObject value) {}

    private JsonObject snapshot(BroadcastScreenBlockEntity screen, String source) {
        var cached = snapshots.get(screen);
        if (cached == null || !cached.source().equals(source)) {
            JsonObject value;
            try {
                value = JsonParser.parseString(source).getAsJsonObject();
            } catch (RuntimeException invalid) {
                value = new JsonObject();
                value.addProperty("status", "invalid");
            }
            cached = new ScreenSnapshot(source, value);
            snapshots.put(screen, cached);
        }
        return cached.value();
    }

    public BroadcastScreenRenderer(BlockEntityRendererProvider.Context ctx) {
        //? if >=1.21.9 {
        /*this.font = ctx.font();
        *///?} else {
        this.font = ctx.getFont();
        //?}
    }

    //? if >=1.21.9 {
    /*@Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BroadcastScreenBlockEntity be, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumblingOverlay);
        state.shouldRender = false;
        if (BroadcastCameraManager.isRenderingCamera() || be.getLevel() == null) return;
        Direction facing = be.getBlockState().getValue(BroadcastScreenBlock.FACING);
        var info = BroadcastScreenBlockEntity.computeCluster(be.getLevel(), be.getBlockPos(), facing);
        if (!info.isMaster()) return;

        state.shouldRender = true;
        state.pos = be.getBlockPos();
        state.facing = facing;
        state.clusterW = info.width();
        state.clusterH = info.height();
        state.hasBinding = be.hasBinding();
        state.followBoardTurn = be.isFollowBoardTurn();
        state.photoSeconds = be.photoSeconds();
        state.snapshotJson = be.getSnapshotJson() == null ? "" : be.getSnapshotJson();
        state.parsedSnapshot = !state.snapshotJson.isEmpty() ? snapshot(be, state.snapshotJson) : null;
        BroadcastCameraManager.markScreenVisible(be, state.clusterW, state.clusterH);
        state.liveTexId = state.hasBinding ? BroadcastCameraManager.getLiveTextureId(be.getBlockPos()) : null;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!state.shouldRender || BroadcastCameraManager.isRenderingCamera()) return;
        SubmitBufferSource sbs = new SubmitBufferSource();
        TextSink textSink = (ps, text, x, y, z, targetHeight, color, centered, light) -> {
            ps.pushPose();
            ps.translate(x, y, z);
            float scale = targetHeight / 9.0f;
            ps.scale(scale, -scale, scale);
            float dx = centered ? -font.width(text) * 0.5f : 0f;
            collector.submitText(ps, dx, -4.5f, Component.literal(text).getVisualOrderText(),
                    false, Font.DisplayMode.NORMAL, light, color, 0, 0);
            ps.popPose();
        };

        renderCommon(poseStack, sbs, textSink, state.facing, state.clusterW, state.clusterH,
                state.hasBinding, state.followBoardTurn, state.photoSeconds, state.snapshotJson,
                state.parsedSnapshot, state.liveTexId, null);
        sbs.flush(collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
    *///?} else {
    @Override
    public void render(BroadcastScreenBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (BroadcastCameraManager.isRenderingCamera()) return;
        if (be.getLevel() == null) return;
        Direction facing = be.getBlockState().getValue(BroadcastScreenBlock.FACING);
        var info = BroadcastScreenBlockEntity.computeCluster(be.getLevel(), be.getBlockPos(), facing);
        if (!info.isMaster()) return;

        int cw = info.width();
        int ch = info.height();
        BroadcastCameraManager.markScreenVisible(be, cw, ch);

        String snap = be.getSnapshotJson() == null ? "" : be.getSnapshotJson();
        JsonObject parsed = !snap.isEmpty() ? snapshot(be, snap) : null;
        TextureTarget liveFbo = be.hasBinding() ? BroadcastCameraManager.getLiveTexture(be.getBlockPos()) : null;
        TextSink textSink = (ps, text, x, y, z, targetHeight, color, centered, light) -> {
            ps.pushPose();
            ps.translate(x, y, z);
            float scale = targetHeight / 9.0f;
            ps.scale(scale, -scale, scale);
            float dx = centered ? -font.width(text) * 0.5f : 0f;
            font.drawInBatch(text, dx, -4.5f, color, false, ps.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
            ps.popPose();
        };
        Runnable drawLive1211 = liveFbo == null ? null : () -> {
            if (buffers instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch();
            }
            drawLiveFboQuad(poseStack.last().pose(), 0.045f, 0.045f, cw - 0.045f, ch - 0.045f, 0.004f, liveFbo.getColorTextureId());
        };
        renderCommon(poseStack, buffers::getBuffer, textSink, facing, cw, ch,
                be.hasBinding(), be.isFollowBoardTurn(), be.photoSeconds(), snap, parsed, null, drawLive1211);
    }

    @Override
    public boolean shouldRenderOffScreen(BroadcastScreenBlockEntity be) {
        return true;
    }

    private static void drawLiveFboQuad(Matrix4f mat, float x0, float y0, float x1, float y1, float z, int glTexId) {
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, glTexId);
        //? if >=1.21 {
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(mat, x0, y0, z).setUv(0f, 0f).setColor(255, 255, 255, 255);
        bb.addVertex(mat, x1, y0, z).setUv(1f, 0f).setColor(255, 255, 255, 255);
        bb.addVertex(mat, x1, y1, z).setUv(1f, 1f).setColor(255, 255, 255, 255);
        bb.addVertex(mat, x0, y1, z).setUv(0f, 1f).setColor(255, 255, 255, 255);
        BufferUploader.drawWithShader(bb.buildOrThrow());
        //?} else {
        /*BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.vertex(mat, x0, y0, z).uv(0f, 0f).color(255, 255, 255, 255).endVertex();
        bb.vertex(mat, x1, y0, z).uv(1f, 0f).color(255, 255, 255, 255).endVertex();
        bb.vertex(mat, x1, y1, z).uv(1f, 1f).color(255, 255, 255, 255).endVertex();
        bb.vertex(mat, x0, y1, z).uv(0f, 1f).color(255, 255, 255, 255).endVertex();
        BufferUploader.drawWithShader(bb.end());
        *///?}
    }
    //?}

    private void renderCommon(PoseStack poseStack, RenderBuffers buffers, TextSink textSink,
                              Direction facing, int cw, int ch, boolean hasBinding, boolean followBoardTurn,
                              int photoSeconds, String snap, JsonObject parsed, ResourceLocation liveTexId,
                              Runnable legacyLiveDraw) {
        int light = RenderCompat.FULL_BRIGHT;

        poseStack.pushPose();
        switch (facing) {
            case SOUTH -> poseStack.translate(0.0, 0.0, 0.162);
            case NORTH -> {
                poseStack.translate(1.0, 0.0, 0.838);
                poseStack.mulPose(Axis.YP.rotationDegrees(180f));
            }
            case EAST -> {
                poseStack.translate(0.162, 0.0, 1.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(90f));
            }
            case WEST -> {
                poseStack.translate(0.838, 0.0, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(-90f));
            }
            default -> poseStack.translate(0.0, 0.0, 0.162);
        }

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderCompat.entitySolid(WHITE_TEX));

        float pad = 0.045f;
        drawRect(vc, mat, 0f, 0f, cw, ch, 0.000f, 0xFF12161E, light);

        boolean hasLive = (legacyLiveDraw != null) || (liveTexId != null);
        if (!hasBinding || snap.isEmpty()) {
            drawRect(vc, mat, pad, pad, cw - pad, ch - pad, 0.002f, 0xFF1A222E, light);
            renderStandby(poseStack, textSink, vc, mat, cw, ch, light);
        } else if (hasLive && parsed != null) {
            if (legacyLiveDraw != null) {
                legacyLiveDraw.run();
            } else {
                VertexConsumer feedVc = buffers.getBuffer(RenderCompat.entitySolid(liveTexId));
                drawLiveTexturedQuad(feedVc, mat, pad, pad, cw - pad, ch - pad, 0.004f, light);
            }
            renderLiveCaptionBar(poseStack, buffers, textSink, parsed, cw, ch, pad, light);
        } else {
            drawRect(vc, mat, pad, pad, cw - pad, ch - pad, 0.002f, 0xFF1A222E, light);
            try {
                JsonObject obj = parsed != null ? parsed : new JsonObject();
                String kind = obj.has("kind") ? obj.get("kind").getAsString() : "";
                if ("BOARD".equals(kind)) {
                    renderBoardBroadcast(poseStack, textSink, vc, mat, obj, cw, ch, light, followBoardTurn);
                } else if ("MAHJONG".equals(kind)) {
                    renderMahjongBroadcast(poseStack, textSink, vc, mat, obj, cw, ch, light);
                } else {
                    String status = BroadcastText.string(obj, "status");
                    String msg = status.isEmpty() ? BroadcastText.name(BroadcastText.string(obj, "title"), "waiting")
                            : BroadcastText.tr(status, BroadcastText.string(obj, "detail"));
                    textSink.draw(poseStack, "LIVE · " + msg, cw * 0.5f, ch * 0.5f, 0.008f,
                            Math.min(cw, ch) * 0.08f, 0xFFFFE082, true, light);
                }
            } catch (Exception e) {
                textSink.draw(poseStack, BroadcastText.tr("invalid"), cw * 0.5f, ch * 0.5f, 0.008f,
                        Math.min(cw, ch) * 0.08f, 0xFFFFAB91, true, light);
            }
        }

        if (photoSeconds > 0) {
            String countdown = Component.translatable("broadcast_for_minecraft.ui.photo_countdown", photoSeconds).getString();
            float size = Math.min(ch * 0.14f, cw * 7f / (font.width(countdown) + 20));
            float extent = size * (font.width(countdown) + 12) / 16f;
            var plate = buffers.getBuffer(RenderCompat.entitySolid(WHITE_TEX));
            drawRect(plate, mat, cw * 0.5f - extent, ch * 0.5f - size, cw * 0.5f + extent,
                    ch * 0.5f + size, 0.012f, 0xFF1A2028, light);
            textSink.draw(poseStack, countdown, cw * 0.5f, ch * 0.5f, 0.015f, size,
                    0xFFFFE082, true, light);
        }
        poseStack.popPose();
    }

    private static void drawLiveTexturedQuad(VertexConsumer vc, Matrix4f mat,
                                             float x0, float y0, float x1, float y1, float z, int light) {
        RenderCompat.v(vc, mat, x0, y0, z, 255, 255, 255, 255, 0f, 0f, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
        RenderCompat.v(vc, mat, x1, y0, z, 255, 255, 255, 255, 1f, 0f, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
        RenderCompat.v(vc, mat, x1, y1, z, 255, 255, 255, 255, 1f, 1f, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
        RenderCompat.v(vc, mat, x0, y1, z, 255, 255, 255, 255, 0f, 1f, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
    }

    private void renderLiveCaptionBar(PoseStack ps, RenderBuffers buffers, TextSink textSink, JsonObject snapshot,
                                      float cw, float ch, float pad, int light) {
        String kind = BroadcastText.string(snapshot, "kind");
        String caption = "● LIVE";
        if ("MAHJONG".equals(kind)) {
            JsonArray seats = snapshot.getAsJsonArray("seats");
            String player = seats != null && !seats.isEmpty() ? BroadcastText.string(seats.get(0).getAsJsonObject(), "name") : "";
            caption += "  " + mahjongHeader(snapshot, player);
        } else if ("CAMERA".equals(kind)) {
            boolean stand = snapshot.has("stand") && snapshot.get("stand").getAsBoolean();
            caption += "  " + BroadcastText.name(BroadcastText.string(snapshot, "title"), stand ? "filter.stand" : "filter.wall");
        } else if ("MAHJONG_IDLE".equals(kind)) {
            caption += "  " + BroadcastText.name(BroadcastText.string(snapshot, "title"), "mahjong_idle");
        } else if ("BOARD".equals(kind)) {
            int moves = snapshot.has("moves") ? snapshot.get("moves").getAsInt() : 0;
            String players = BroadcastText.players(BroadcastText.string(snapshot, "s0"), BroadcastText.string(snapshot, "s1"));
            caption += "  " + BroadcastText.game(BroadcastText.string(snapshot, "game"))
                    + (moves > 0 ? "  " + BroadcastText.tr("move", moves) : "")
                    + (players.isEmpty() ? "" : "  " + players);
        }

        float barH = Math.min(0.18f, ch * 0.10f);
        VertexConsumer barVc = buffers.getBuffer(RenderCompat.entityTranslucent(WHITE_TEX));
        drawRect(barVc, ps.last().pose(), pad, ch - pad - barH, cw - pad, ch - pad, 0.012f, 0x99080C12, light);
        textSink.draw(ps, caption, cw * 0.5f, ch - pad - barH * 0.5f, 0.016f,
                Math.min(barH * 0.54f, (cw - 2 * pad) * 8f / Math.max(1, font.width(caption))), 0xFFFFF8E1, true, light);
    }

    private void renderStandby(PoseStack ps, TextSink textSink, VertexConsumer vc, Matrix4f mat,
                               float cw, float ch, int light) {
        drawRect(vc, mat, 0.08f, ch - 0.16f, cw - 0.08f, ch - 0.14f, 0.004f, 0xFF29B6F6, light);
        String brand = BroadcastText.tr("brand");
        String standby = BroadcastText.tr("standby");
        float available = cw * 0.84f;
        float ts = Math.min(cw, ch) * 0.10f;
        textSink.draw(ps, brand, cw * 0.5f, ch * 0.58f, 0.008f, Math.min(ts, available * 9f / Math.max(1, font.width(brand))), 0xFF4FC3F7, true, light);
        textSink.draw(ps, standby, cw * 0.5f, ch * 0.42f, 0.008f, Math.min(ts * 0.58f, available * 9f / Math.max(1, font.width(standby))), 0xFFCFD8DC, true, light);
    }

    private void renderBoardBroadcast(PoseStack ps, TextSink textSink, VertexConsumer vc, Matrix4f mat,
                                      JsonObject obj, float cw, float ch, int light, boolean followTurn) {
        String game = obj.get("game").getAsString();
        int bw = obj.get("w").getAsInt();
        int bh = obj.get("h").getAsInt();
        int turn = obj.get("turn").getAsInt();
        int winner = obj.get("winner").getAsInt();
        int moves = obj.get("moves").getAsInt();
        int lx = obj.has("lx") ? obj.get("lx").getAsInt() : -1;
        int ly = obj.has("ly") ? obj.get("ly").getAsInt() : -1;
        String s0 = obj.has("s0") ? obj.get("s0").getAsString() : "";
        String s1 = obj.has("s1") ? obj.get("s1").getAsString() : "";
        String[] nums = obj.get("cells").getAsString().split(",");

        float headerH = Math.min(0.24f, ch * 0.14f);
        drawRect(vc, mat, 0.05f, ch - headerH - 0.04f, cw - 0.05f, ch - 0.04f, 0.003f, 0xFF0E141C, light);
        float availW = cw - 0.16f;
        float availH = ch - headerH - 0.14f;
        float boardS = Math.min(availW, availH);
        float bx0 = (cw - boardS) * 0.5f;
        float by0 = 0.07f + (availH - boardS) * 0.5f;

        boolean isGo = game.startsWith("go") || game.startsWith("gomoku");
        boolean isXq = game.equals("xiangqi");
        boolean isChess = game.equals("chess");
        boolean flipped = isChess && followTurn && turn == 1
                && obj.has("camKind") && "BOARD".equals(obj.get("camKind").getAsString());
        int woodCol = isChess ? 0xFF624128 : (isXq ? 0xFFD2A86E : (isGo ? 0xFFD9AE6A : 0xFFDCC08A));
        drawRect(vc, mat, bx0, by0, bx0 + boardS, by0 + boardS, 0.003f, woodCol, light);

        float margin = boardS * 0.07f;
        float span = boardS - margin * 2f;
        float lineT = Math.max(0.002f, boardS * 0.0035f);
        int lineCol = 0xFF2C1E14;

        if (isChess) {
            float step = span / 8;
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    float x0 = bx0 + margin + x * step;
                    float y0 = by0 + margin + (7 - y) * step;
                    drawRect(vc, mat, x0, y0, x0 + step, y0 + step, 0.004f,
                            (x + y) % 2 == 0 ? 0xFFE8C994 : 0xFF865B3D, light);
                }
            }
        } else {
            int cols = isGo || isXq ? bw : bw + 1;
            int rows = isGo || isXq ? bh : bh + 1;
            for (int c = 0; c < cols; c++) {
                float x = bx0 + margin + span * c / (cols - 1f);
                if (isXq && c > 0 && c < cols - 1) {
                    float rTop = by0 + margin + span * 4f / (rows - 1f);
                    float rBot = by0 + margin + span * 5f / (rows - 1f);
                    drawRect(vc, mat, x - lineT, by0 + margin, x + lineT, rTop, 0.004f, lineCol, light);
                    drawRect(vc, mat, x - lineT, rBot, x + lineT, by0 + margin + span, 0.004f, lineCol, light);
                } else {
                    drawRect(vc, mat, x - lineT, by0 + margin, x + lineT, by0 + margin + span, 0.004f, lineCol, light);
                }
            }
            for (int r = 0; r < rows; r++) {
                float y = by0 + margin + span * r / (rows - 1f);
                drawRect(vc, mat, bx0 + margin, y - lineT, bx0 + margin + span, y + lineT, 0.004f, lineCol, light);
            }
        }

        float stepX = span / (isGo || isXq ? (bw - 1f) : bw);
        float stepY = span / (isGo || isXq ? (bh - 1f) : bh);
        float pr = Math.min(stepX, stepY) * 0.42f;
        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                int idx = y * bw + x;
                if (idx >= nums.length) continue;
                int p = parseIntSafe(nums[idx]);
                if (p == 0) continue;
                int column = flipped ? bw - x - 1 : x, row = flipped ? bh - y - 1 : y;
                float cx = bx0 + margin + (isGo || isXq ? column * stepX : (column + 0.5f) * stepX);
                float cy = by0 + margin + span - (isGo || isXq ? row * stepY : (row + 0.5f) * stepY);
                int col;
                if (isGo) {
                    col = p > 0 ? 0xFF1C2026 : 0xFFF4F1E8;
                } else if (isXq) {
                    col = p > 0 ? 0xFFEAD4A8 : 0xFFDFC89C;
                } else {
                    col = p > 0 ? 0xFFF2DFB6 : 0xFFE5CE9E;
                }
                if (x == lx && y == ly) {
                    drawRect(vc, mat, cx - pr * 1.12f, cy - pr * 1.12f, cx + pr * 1.12f, cy + pr * 1.12f, 0.005f, 0xFFFFCA28, light);
                }
                if (!isChess) drawRect(vc, mat, cx - pr, cy - pr, cx + pr, cy + pr, 0.006f, col, light);
            }
        }

        String side0 = BroadcastText.tr(isChess ? "white" : isGo ? "black" : isXq ? "red" : "first");
        String side1 = BroadcastText.tr(isChess || isXq ? "black" : isGo ? "white" : "second");
        String players = BroadcastText.tr("players", s0.isEmpty() ? side0 : s0, s1.isEmpty() ? side1 : s1);
        String title = "LIVE · " + BroadcastText.game(game) + "  " + BroadcastText.tr("move", moves) + "  " + players
                + (winner >= 0 ? " · " + BroadcastText.tr("finished") : " · " + (turn == 0 ? side0 : side1));
        textSink.draw(ps, title, cw * 0.5f, ch - headerH * 0.5f - 0.03f, 0.008f, headerH * 0.42f, 0xFFE0F7FA, true, light);

        if (!isGo) {
            for (int y = 0; y < bh; y++) {
                for (int x = 0; x < bw; x++) {
                    int idx = y * bw + x;
                    if (idx >= nums.length) continue;
                    int p = parseIntSafe(nums[idx]);
                    if (p == 0) continue;
                    int column = flipped ? bw - x - 1 : x, row = flipped ? bh - y - 1 : y;
                    float cx = bx0 + margin + (isXq ? column * stepX : (column + 0.5f) * stepX);
                    float cy = by0 + margin + span - (isXq ? row * stepY : (row + 0.5f) * stepY);
                    String chStr = isChess ? chessChar(p) : isXq ? xiangqiChar(p) : shogiChar(p);
                    int tc = isChess ? (p > 0 ? 0xFFFFF0C9 : 0xFF281B14)
                            : isXq ? (p > 0 ? 0xFFB71C1C : 0xFF182228) : (p > 0 ? 0xFF1A1614 : 0xFF8E1B1B);
                    textSink.draw(ps, chStr, cx, cy, 0.009f, pr * 1.35f, tc, true, light);
                }
            }
        }
    }

    private void renderMahjongBroadcast(PoseStack ps, TextSink textSink, VertexConsumer vc, Matrix4f mat,
                                        JsonObject obj, float cw, float ch, int light) {
        int rem = obj.has("rem") ? obj.get("rem").getAsInt() : 0;
        JsonArray seats = obj.has("seats") ? obj.getAsJsonArray("seats") : new JsonArray();

        float headerH = Math.min(0.24f, ch * 0.14f);
        drawRect(vc, mat, 0.06f, 0.06f, cw - 0.06f, ch - headerH - 0.05f, 0.003f, 0xFF145238, light);
        float cx = cw * 0.5f;
        float cy = (ch - headerH) * 0.52f;
        float boxW = Math.min(cw * 0.30f, ch * 0.34f);
        float boxH = boxW * 0.72f;
        drawRect(vc, mat, cx - boxW * 0.5f, cy - boxH * 0.5f, cx + boxW * 0.5f, cy + boxH * 0.5f, 0.004f, 0xFF0E241C, light);

        String povName = "";
        if (seats.size() > 0 && seats.get(0).isJsonObject()) {
            JsonObject p0 = seats.get(0).getAsJsonObject();
            povName = BroadcastText.string(p0, "name");
            JsonArray hand = p0.has("hand") ? p0.getAsJsonArray("hand") : new JsonArray();
            int n = Math.max(1, hand.size());
            float tileW = Math.min((cw - 0.24f) / Math.max(14, n), ch * 0.085f);
            float tileH = tileW * 1.38f;
            float startX = cx - (n * tileW * 1.08f) * 0.5f;
            float baseY = 0.09f;
            for (int i = 0; i < hand.size(); i++) {
                float tx = startX + i * tileW * 1.08f;
                int tile = hand.get(i).getAsInt();
                drawRect(vc, mat, tx, baseY, tx + tileW, baseY + tileH, 0.005f, tile == 0 ? 0xFF2E6B52 : 0xFFF5F0E1, light);
            }
        }

        drawRect(vc, mat, 0.05f, ch - headerH - 0.04f, cw - 0.05f, ch - 0.04f, 0.004f, 0xFF0E141C, light);
        String header = "LIVE · " + mahjongHeader(obj, povName);
        textSink.draw(ps, header, cw * 0.5f, ch - headerH * 0.5f - 0.03f, 0.008f, headerH * 0.40f, 0xFFFFE082, true, light);

        StringBuilder doraStr = new StringBuilder(BroadcastText.tr("dora"));
        if (obj.has("dora") && obj.get("dora").isJsonArray()) {
            for (JsonElement e : obj.getAsJsonArray("dora")) {
                doraStr.append(tileShort(e.getAsInt())).append(' ');
            }
        }
        textSink.draw(ps, BroadcastText.tr("remaining", rem), cx, cy + boxH * 0.16f, 0.008f, boxH * 0.26f, 0xFFFFFFFF, true, light);
        textSink.draw(ps, doraStr.toString().trim(), cx, cy - boxH * 0.18f, 0.008f, boxH * 0.22f, 0xFFFFD54F, true, light);

        float[][] seatPos = {
                {cx, cy - boxH * 0.85f},
                {cx + boxW * 0.95f, cy},
                {cx, cy + boxH * 0.95f},
                {cx - boxW * 0.95f, cy}
        };
        float fs = Math.min(cw, ch) * 0.048f;
        for (int i = 0; i < Math.min(4, seats.size()); i++) {
            JsonObject sp = seats.get(i).getAsJsonObject();
            String nm = BroadcastText.string(sp, "name").isEmpty() ? BroadcastText.tr("seat", i + 1) : BroadcastText.string(sp, "name");
            int sc = sp.has("score") ? sp.get("score").getAsInt() : 0;
            boolean rch = sp.has("riichi") && sp.get("riichi").getAsBoolean();
            String badge = (i == 0 ? "▶ " : "") + nm + " " + sc + (rch ? " [" + BroadcastText.tr("riichi") + "]" : "");
            textSink.draw(ps, badge, seatPos[i][0], seatPos[i][1], 0.008f, fs, i == 0 ? 0xFFFFE082 : 0xFFE0F2F1, true, light);

            if (sp.has("discards") && sp.get("discards").isJsonArray()) {
                JsonArray disc = sp.getAsJsonArray("discards");
                StringBuilder sb = new StringBuilder();
                int start = Math.max(0, disc.size() - 8);
                for (int k = start; k < disc.size(); k++) {
                    sb.append(tileShort(disc.get(k).getAsInt())).append(' ');
                }
                if (sb.length() > 0) {
                    textSink.draw(ps, sb.toString().trim(), seatPos[i][0], seatPos[i][1] - fs * 1.45f,
                            0.008f, fs * 0.78f, 0xFFB2DFDB, true, light);
                }
            }
        }

        if (seats.size() > 0 && seats.get(0).isJsonObject()) {
            JsonArray hand = seats.get(0).getAsJsonObject().getAsJsonArray("hand");
            if (hand != null && hand.size() > 0) {
                int n = hand.size();
                float tileW = Math.min((cw - 0.24f) / Math.max(14, n), ch * 0.085f);
                float tileH = tileW * 1.38f;
                float startX = cx - (n * tileW * 1.08f) * 0.5f;
                float baseY = 0.09f;
                for (int i = 0; i < n; i++) {
                    int tile = hand.get(i).getAsInt();
                    if (tile == 0) continue;
                    float tx = startX + i * tileW * 1.08f + tileW * 0.5f;
                    textSink.draw(ps, tileShort(tile), tx, baseY + tileH * 0.5f, 0.009f, tileW * 0.78f, 0xFF1A1A1A, true, light);
                }
            }
        }
    }

    private static void drawRect(VertexConsumer vc, Matrix4f mat, float x0, float y0, float x1, float y1,
                                 float z, int argb, int light) {
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        RenderCompat.v(vc, mat, x0, y0, z, r, g, b, a, 0, 1, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
        RenderCompat.v(vc, mat, x1, y0, z, r, g, b, a, 1, 1, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
        RenderCompat.v(vc, mat, x1, y1, z, r, g, b, a, 1, 0, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
        RenderCompat.v(vc, mat, x0, y1, z, r, g, b, a, 0, 0, OverlayTexture.NO_OVERLAY, light, 0, 0, 1);
    }

    private static String mahjongHeader(JsonObject snapshot, String player) {
        String rule = BroadcastText.string(snapshot, "rule");
        String source = switch (rule) {
            case "GB" -> BroadcastText.tr("guobiao");
            case "riichi" -> BroadcastText.tr("riichi");
            case "sichuan", "SBR" -> BroadcastText.tr("sichuan");
            default -> BroadcastText.name(rule, "filter.mahjong");
        };
        int round = snapshot.has("round") ? snapshot.get("round").getAsInt() : 1;
        int remaining = snapshot.has("rem") ? snapshot.get("rem").getAsInt() : 0;
        return BroadcastText.tr("mahjong_header", source, round, remaining)
                + (player.isEmpty() ? "" : " · " + BroadcastText.tr("view_player", player));
    }

    private static String xiangqiChar(int p) {
        boolean red = p > 0;
        return switch (Math.abs(p)) {
            case 1 -> red ? "帅" : "将";
            case 2 -> red ? "仕" : "士";
            case 3 -> red ? "相" : "象";
            case 4 -> "马";
            case 5 -> "车";
            case 6 -> "炮";
            case 7 -> red ? "兵" : "卒";
            default -> "";
        };
    }

    private static String chessChar(int piece) {
        int kind = Math.abs(piece);
        if (kind < 1 || kind > 6) return "?";
        return String.valueOf((char) ((piece > 0 ? 0x265A : 0x2660) - kind));
    }

    private static String shogiChar(int p) {
        return switch (Math.abs(p)) {
            case 1 -> "歩"; case 2 -> "香"; case 3 -> "桂"; case 4 -> "銀";
            case 5 -> "金"; case 6 -> "角"; case 7 -> "飛"; case 8 -> p > 0 ? "玉" : "王";
            case 11 -> "と"; case 12 -> "杏"; case 13 -> "圭"; case 14 -> "全";
            case 16 -> "馬"; case 17 -> "龍";
            default -> "";
        };
    }

    private static String tileShort(int t) {
        if (t <= 0) return "?";
        int suit = t / 10;
        int num = t % 10;
        if (suit == 1) return num + "万";
        if (suit == 2) return num + "筒";
        if (suit == 3) return num + "索";
        return switch (t) {
            case 41 -> "东"; case 42 -> "南"; case 43 -> "西"; case 44 -> "北";
            case 45 -> "白"; case 46 -> "发"; case 47 -> "中";
            default -> String.valueOf(t);
        };
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}

package cn.salasasa.broadcast.client.render;

import cn.salasasa.broadcast.block.BroadcastScreenBlock;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.client.BroadcastText;
import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Full-bright connected wall monitor renderer for BroadcastScreenBlockEntity.
 * Only the bottom-left master controller of a merged rectangle renders the seamless W x H display!
 */
public class BroadcastScreenRenderer implements BlockEntityRenderer<BroadcastScreenBlockEntity> {
    private static final ResourceLocation WHITE_TEX = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private final Font font;
    private final java.util.WeakHashMap<BroadcastScreenBlockEntity, ScreenSnapshot> snapshots = new java.util.WeakHashMap<>();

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
        this.font = ctx.getFont();
    }

    @Override
    public void render(BroadcastScreenBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        // Prevent recursive picture-in-picture rendering during off-screen broadcast camera pass
        if (BroadcastCameraManager.isRenderingCamera()) return;
        if (be.getLevel() == null) return;
        Direction facing = be.getBlockState().getValue(BroadcastScreenBlock.FACING);
        var info = BroadcastScreenBlockEntity.computeCluster(be.getLevel(), be.getBlockPos(), facing);
        if (!info.isMaster()) return;

        int cw = info.width();
        int ch = info.height();
        int light = LightTexture.FULL_BRIGHT;
        BroadcastCameraManager.markScreenVisible(be, cw, ch);

        poseStack.pushPose();
        // Transform into local monitor space: origin = bottom-left front corner of master block,
        // +X = screen right (0..cw), +Y = screen up (0..ch), +Z = out from wall!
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
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(WHITE_TEX));

        // Sleek dark studio monitor bezel
        float pad = 0.045f;
        drawRect(vc, mat, 0f, 0f, cw, ch, 0.000f, 0xFF12161E, light);

        String snap = be.getSnapshotJson();
        TextureTarget liveFbo = be.hasBinding() ? BroadcastCameraManager.getLiveTexture(be.getBlockPos()) : null;

        if (!be.hasBinding() || snap == null || snap.isEmpty()) {
            drawRect(vc, mat, pad, pad, cw - pad, ch - pad, 0.002f, 0xFF1A222E, light);
            renderStandby(poseStack, buffers, vc, mat, cw, ch, light);
        } else if (liveFbo != null) {
            // LIVE REAL-TIME 3D CAMERA VIDEO STREAM!
            if (buffers instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch();
            }
            drawLiveFboQuad(mat, pad, pad, cw - pad, ch - pad, 0.004f, liveFbo.getColorTextureId());
            renderLiveCaptionBar(poseStack, buffers, snapshot(be, snap), cw, ch, pad, light);
        } else {
            // Out-of-render-distance / cross-dimension 2D live fallback
            drawRect(vc, mat, pad, pad, cw - pad, ch - pad, 0.002f, 0xFF1A222E, light);
            try {
                JsonObject obj = snapshot(be, snap);
                String kind = obj.has("kind") ? obj.get("kind").getAsString() : "";
                if ("BOARD".equals(kind)) {
                    renderBoardBroadcast(poseStack, buffers, vc, mat, obj, cw, ch, light, be.isFollowBoardTurn());
                } else if ("MAHJONG".equals(kind)) {
                    renderMahjongBroadcast(poseStack, buffers, vc, mat, obj, cw, ch, light);
                } else {
                    String status = BroadcastText.string(obj, "status");
                    String msg = status.isEmpty() ? BroadcastText.name(BroadcastText.string(obj, "title"), "waiting")
                            : BroadcastText.tr(status, BroadcastText.string(obj, "detail"));
                    drawText(poseStack, buffers, "LIVE · " + msg, cw * 0.5f, ch * 0.5f, 0.008f,
                            Math.min(cw, ch) * 0.08f, 0xFFFFE082, true, light);
                }
            } catch (Exception e) {
                drawText(poseStack, buffers, BroadcastText.tr("invalid"), cw * 0.5f, ch * 0.5f, 0.008f,
                        Math.min(cw, ch) * 0.08f, 0xFFFFAB91, true, light);
            }
        }

        int seconds = be.photoSeconds();
        if (seconds > 0) {
            String countdown = Component.translatable("broadcast_for_minecraft.ui.photo_countdown", seconds).getString();
            float size = Math.min(ch * 0.14f, cw * 7f / (font.width(countdown) + 20));
            float extent = size * (font.width(countdown) + 12) / 16f;
            var plate = buffers.getBuffer(RenderType.entitySolid(WHITE_TEX));
            drawRect(plate, mat, cw * 0.5f - extent, ch * 0.5f - size, cw * 0.5f + extent,
                    ch * 0.5f + size, 0.012f, 0xFF1A2028, light);
            drawText(poseStack, buffers, countdown, cw * 0.5f, ch * 0.5f, 0.015f, size,
                    0xFFFFE082, true, light);
        }
        poseStack.popPose();
    }

    /** Draws the live real-time FBO video texture directly onto the wall monitor face (full bright, smooth linear). */
    private static void drawLiveFboQuad(Matrix4f mat, float x0, float y0, float x1, float y1, float z, int glTexId) {
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, glTexId);
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        // OpenGL FBO texture has v=0 at bottom, v=1 at top
        bb.addVertex(mat, x0, y0, z).setUv(0f, 0f).setColor(255, 255, 255, 255);
        bb.addVertex(mat, x1, y0, z).setUv(1f, 0f).setColor(255, 255, 255, 255);
        bb.addVertex(mat, x1, y1, z).setUv(1f, 1f).setColor(255, 255, 255, 255);
        bb.addVertex(mat, x0, y1, z).setUv(0f, 1f).setColor(255, 255, 255, 255);
        BufferUploader.drawWithShader(bb.buildOrThrow());
    }

    /** Minimal translucent LIVE caption strip overlaid along the top edge of the real-time 3D video feed. */
    private void renderLiveCaptionBar(PoseStack ps, MultiBufferSource buffers, JsonObject snapshot,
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
        VertexConsumer barVc = buffers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
        drawRect(barVc, ps.last().pose(), pad, ch - pad - barH, cw - pad, ch - pad, 0.007f, 0x99080C12, light);
        drawText(ps, buffers, caption, cw * 0.5f, ch - pad - barH * 0.5f, 0.009f, Math.min(barH * 0.54f, (cw - 2 * pad) * 8f / Math.max(1, font.width(caption))), 0xFFFFF8E1, true, light);
    }

    private void renderStandby(PoseStack ps, MultiBufferSource buffers, VertexConsumer vc, Matrix4f mat,
                               float cw, float ch, int light) {
        drawRect(vc, mat, 0.08f, ch - 0.16f, cw - 0.08f, ch - 0.14f, 0.004f, 0xFF29B6F6, light);
        String brand = BroadcastText.tr("brand");
        String standby = BroadcastText.tr("standby");
        float available = cw * 0.84f;
        float ts = Math.min(cw, ch) * 0.10f;
        drawText(ps, buffers, brand, cw * 0.5f, ch * 0.58f, 0.008f, Math.min(ts, available * 9f / Math.max(1, font.width(brand))), 0xFF4FC3F7, true, light);
        drawText(ps, buffers, standby, cw * 0.5f, ch * 0.42f, 0.008f, Math.min(ts * 0.58f, available * 9f / Math.max(1, font.width(standby))), 0xFFCFD8DC, true, light);
    }

    private void renderBoardBroadcast(PoseStack ps, MultiBufferSource buffers, VertexConsumer vc, Matrix4f mat,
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

        // Header bar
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

        // Pieces (shapes first, then text labels!)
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

        // Header text & piece characters (switches buffer to Font)
        String side0 = BroadcastText.tr(isChess ? "white" : isGo ? "black" : isXq ? "red" : "first");
        String side1 = BroadcastText.tr(isChess || isXq ? "black" : isGo ? "white" : "second");
        String players = BroadcastText.tr("players", s0.isEmpty() ? side0 : s0, s1.isEmpty() ? side1 : s1);
        String title = "LIVE · " + BroadcastText.game(game) + "  " + BroadcastText.tr("move", moves) + "  " + players
                + (winner >= 0 ? " · " + BroadcastText.tr("finished") : " · " + (turn == 0 ? side0 : side1));
        drawText(ps, buffers, title, cw * 0.5f, ch - headerH * 0.5f - 0.03f, 0.008f, headerH * 0.42f, 0xFFE0F7FA, true, light);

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
                    drawText(ps, buffers, chStr, cx, cy, 0.009f, pr * 1.35f, tc, true, light);
                }
            }
        }
    }

    /**
     * Renders live Mahjong table broadcast automatically rotated to current_player_index (seats[0] at bottom!).
     */
    private void renderMahjongBroadcast(PoseStack ps, MultiBufferSource buffers, VertexConsumer vc, Matrix4f mat,
                                        JsonObject obj, float cw, float ch, int light) {
        int rem = obj.has("rem") ? obj.get("rem").getAsInt() : 0;
        JsonArray seats = obj.has("seats") ? obj.getAsJsonArray("seats") : new JsonArray();

        float headerH = Math.min(0.24f, ch * 0.14f);
        // Emerald green Mahjong felt
        drawRect(vc, mat, 0.06f, 0.06f, cw - 0.06f, ch - headerH - 0.05f, 0.003f, 0xFF145238, light);
        // Center compass table box
        float cx = cw * 0.5f;
        float cy = (ch - headerH) * 0.52f;
        float boxW = Math.min(cw * 0.30f, ch * 0.34f);
        float boxH = boxW * 0.72f;
        drawRect(vc, mat, cx - boxW * 0.5f, cy - boxH * 0.5f, cx + boxW * 0.5f, cy + boxH * 0.5f, 0.004f, 0xFF0E241C, light);

        // Draw bottom (POV = current turn!) player's hand tiles strip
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

        // Header bar
        drawRect(vc, mat, 0.05f, ch - headerH - 0.04f, cw - 0.05f, ch - 0.04f, 0.004f, 0xFF0E141C, light);
        String header = "LIVE · " + mahjongHeader(obj, povName);
        drawText(ps, buffers, header, cw * 0.5f, ch - headerH * 0.5f - 0.03f, 0.008f, headerH * 0.40f, 0xFFFFE082, true, light);

        // Center round & dora
        StringBuilder doraStr = new StringBuilder(BroadcastText.tr("dora"));
        if (obj.has("dora") && obj.get("dora").isJsonArray()) {
            for (JsonElement e : obj.getAsJsonArray("dora")) {
                doraStr.append(tileShort(e.getAsInt())).append(' ');
            }
        }
        drawText(ps, buffers, BroadcastText.tr("remaining", rem), cx, cy + boxH * 0.16f, 0.008f, boxH * 0.26f, 0xFFFFFFFF, true, light);
        drawText(ps, buffers, doraStr.toString().trim(), cx, cy - boxH * 0.18f, 0.008f, boxH * 0.22f, 0xFFFFD54F, true, light);

        // Seat labels + discard rivers (0=Bottom POV, 1=Right, 2=Top, 3=Left)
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
            drawText(ps, buffers, badge, seatPos[i][0], seatPos[i][1], 0.008f, fs, i == 0 ? 0xFFFFE082 : 0xFFE0F2F1, true, light);

            // Show last 8 discards cleanly under seat label
            if (sp.has("discards") && sp.get("discards").isJsonArray()) {
                JsonArray disc = sp.getAsJsonArray("discards");
                StringBuilder sb = new StringBuilder();
                int start = Math.max(0, disc.size() - 8);
                for (int k = start; k < disc.size(); k++) {
                    sb.append(tileShort(disc.get(k).getAsInt())).append(' ');
                }
                if (sb.length() > 0) {
                    drawText(ps, buffers, sb.toString().trim(), seatPos[i][0], seatPos[i][1] - fs * 1.45f,
                            0.008f, fs * 0.78f, 0xFFB2DFDB, true, light);
                }
            }
        }

        // Draw POV hand tile labels on top of the tile boxes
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
                    drawText(ps, buffers, tileShort(tile), tx, baseY + tileH * 0.5f, 0.009f, tileW * 0.78f, 0xFF1A1A1A, true, light);
                }
            }
        }
    }

    private void drawText(PoseStack ps, MultiBufferSource buffers, String text,
                          float x, float y, float z, float targetHeight, int color, boolean centered, int light) {
        ps.pushPose();
        ps.translate(x, y, z);
        float scale = targetHeight / 9.0f;
        ps.scale(scale, -scale, scale);
        float dx = centered ? -font.width(text) * 0.5f : 0f;
        font.drawInBatch(text, dx, -4.5f, color, false, ps.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
        ps.popPose();
    }

    private static void drawRect(VertexConsumer vc, Matrix4f mat, float x0, float y0, float x1, float y1,
                                 float z, int argb, int light) {
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        vc.addVertex(mat, x0, y0, z).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x1, y0, z).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x1, y1, z).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x0, y1, z).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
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
    public boolean shouldRenderOffScreen(BroadcastScreenBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}

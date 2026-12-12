package cn.salasasa.broadcast.client.camera;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.block.BroadcastScreenBlock;
import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.client.mixin.MinecraftAccessor;
import com.mojang.blaze3d.platform.NativeImage;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Manages real-time live 3D camera Render-to-Texture (FBO) video feeds for visible Broadcast Display screens.
 * Renders the ACTUAL 3D Minecraft tabletop (Mahjong, Shogi, Go, Xiangqi, Demo Board, and future mods)
 * from the real player seated perspective, smoothly swinging between Mahjong seats on every turn change!
 */
public final class BroadcastCameraManager {
    private static final double MAX_VIEW_DIST_SQ = 48.0 * 48.0;

    private static final class LiveFeed {
        final BlockPos masterPos;
        TextureTarget fbo;
        int texW, texH;
        int clusterW = 1, clusterH = 1;
        long lastVisibleFrame;
        String parsedSnapshot;
        boolean hasFrame = false;

        // Current target camera metadata
        String targetDim = "";
        BlockPos targetPos = BlockPos.ZERO;
        String camKind = "";
        String gameId = "";
        String targetFacing = "south";
        int activeChair = 0;
        double boardTop, boardBack, boardHeight, boardFov;
        boolean followBoardTurn = false;
        boolean showSpectators = true;
        // Direct camera block parameters
        boolean camStand = false;
        String camMount = "south";
        float camYaw = 0f, camPitch = 0f, camFov = 62f;

        // Smooth camera interpolation state (for fluid cinematic turn-switch glides!)
        boolean poseInit = false;
        boolean loggedRenderError;
        Vec3 curEye = Vec3.ZERO;
        float curYaw = 0f, curPitch = 45f;

        LiveFeed(BlockPos masterPos) {
            this.masterPos = masterPos.immutable();
        }

        void ensureFbo(int targetW, int targetH) {
            int w = Math.max(64, targetW);
            int h = Math.max(64, targetH);
            if (fbo == null || texW != w || texH != h) {
                if (fbo != null) fbo.destroyBuffers();
                fbo = new TextureTarget(w, h, true, Minecraft.ON_OSX);
                fbo.setFilterMode(GL11.GL_LINEAR);
                fbo.setClearColor(0.08f, 0.10f, 0.14f, 1.0f);
                texW = w;
                texH = h;
                hasFrame = false;
            }
        }


        void destroy() {
            if (fbo != null) {
                fbo.destroyBuffers();
                fbo = null;
            }
            hasFrame = false;
        }
    }

    private static final Map<BlockPos, LiveFeed> FEEDS = new HashMap<>();
    private static long frameCounter = 0;
    private static int roundRobinIndex = 0;
    private static boolean renderingCamera = false;
    private static boolean activeShowSpectators = true;
    private static double activeFov = 45.0;
    private static double activeAspect = 1.0;
    private static Marker virtualCamera = null;
    private static BlockPos activeCameraBlock;
    private static PendingPhoto pendingPhoto;

    private record PendingPhoto(BlockPos screen, String screenDimension, BlockPos source,
                                String sourceDimension, long captureTick) {}

    private BroadcastCameraManager() {}

    public static boolean isRenderingCamera() {
        return renderingCamera;
    }

    public static boolean isShowSpectators() {
        return activeShowSpectators;
    }

    public static double getActiveFov() {
        return activeFov;
    }

    public static double getActiveAspect() {
        return activeAspect;
    }

    public static boolean isActiveCameraBlock(BlockPos pos) {
        return renderingCamera && pos.equals(activeCameraBlock);
    }

    public static boolean isVirtualCamera(Entity entity) {
        return renderingCamera && entity == virtualCamera;
    }

    public static boolean acceptPhoto(BroadcastScreenBlockEntity screen, long captureTick) {
        if (!screen.hasBinding() || screen.getLevel() == null || pendingPhoto != null) return false;
        pendingPhoto = new PendingPhoto(screen.getBlockPos().immutable(), screen.getLevel().dimension().location().toString(),
                screen.getBoundPos().immutable(), screen.getBoundDim(), captureTick);
        return true;
    }

    public static void clearAll() {
        for (LiveFeed f : FEEDS.values()) f.destroy();
        FEEDS.clear();
        virtualCamera = null;
        pendingPhoto = null;
    }

    /** Called by BroadcastScreenRenderer whenever a master screen is visible in the player's viewport. */
    public static void markScreenVisible(BroadcastScreenBlockEntity be, int clusterW, int clusterH) {
        if (!be.hasBinding()) return;
        String snap = be.getSnapshotJson();
        if (snap == null || snap.isEmpty()) return;

        LiveFeed feed = FEEDS.computeIfAbsent(be.getBlockPos().immutable(), LiveFeed::new);
        feed.lastVisibleFrame = frameCounter;
        updateFeed(feed, be, clusterW, clusterH, snap);
    }

    /** A cluster's master can be off-screen while part of the monitor is still visible. */
    private static boolean screenAhead(BlockPos master, Direction facing, int width, int height, Camera camera) {
        Vec3 eye = camera.getPosition();
        Direction right = BroadcastScreenBlockEntity.screenRight(facing);
        double dx = master.getX() + 0.5 + right.getStepX() * (width - 1) * 0.5 - eye.x;
        double dy = master.getY() + height * 0.5 - eye.y;
        double dz = master.getZ() + 0.5 + right.getStepZ() * (width - 1) * 0.5 - eye.z;
        if (dx * facing.getStepX() + dz * facing.getStepZ() > 0.5) return false;
        var look = camera.getLookVector();
        double ahead = dx * look.x() + dy * look.y() + dz * look.z();
        double radius = Math.hypot(width, height) * 0.5;
        return ahead + radius > Math.sqrt(dx * dx + dy * dy + dz * dz) * 0.32;
    }

    private static void updateFeed(LiveFeed feed, BroadcastScreenBlockEntity be, int clusterW, int clusterH, String snap) {
        feed.clusterW = Math.max(1, clusterW);
        feed.clusterH = Math.max(1, clusterH);
        feed.followBoardTurn = be.isFollowBoardTurn();
        feed.showSpectators = be.isShowSpectators();
        if (snap.equals(feed.parsedSnapshot)) return;
        feed.parsedSnapshot = snap;

        try {
            JsonObject o = JsonParser.parseString(snap).getAsJsonObject();
            if (o.has("tx") && o.has("ty") && o.has("tz")) {
                var position = new BlockPos(o.get("tx").getAsInt(), o.get("ty").getAsInt(), o.get("tz").getAsInt());
                String dimension = o.has("dim") ? o.get("dim").getAsString() : "";
                String kind = o.has("camKind") ? o.get("camKind").getAsString() : "";
                if (!position.equals(feed.targetPos) || !dimension.equals(feed.targetDim) || !kind.equals(feed.camKind)) {
                    feed.hasFrame = false;
                    feed.loggedRenderError = false;
                }
                feed.targetPos = position;
                feed.targetDim = dimension;
                feed.camKind = kind;
                feed.gameId = o.has("game") ? o.get("game").getAsString() : "";
                feed.targetFacing = o.has("facing") ? o.get("facing").getAsString() : "south";
                feed.activeChair = o.has("activeChair") ? o.get("activeChair").getAsInt() : 0;
                boolean chess = "chess".equals(feed.gameId);
                boolean go = feed.gameId.startsWith("go") || "gomoku".equals(feed.gameId);
                boolean xiangqi = "xiangqi".equals(feed.gameId);
                feed.boardTop = o.has("boardTop") ? o.get("boardTop").getAsDouble() : go ? 0.50 : chess || xiangqi ? 0.09375 : 0.40625;
                feed.boardBack = o.has("boardBack") ? o.get("boardBack").getAsDouble() : chess ? 0.98 : go ? 0.70 : xiangqi ? 0.65 : 0.60;
                feed.boardHeight = o.has("boardHeight") ? o.get("boardHeight").getAsDouble() : chess ? 1.35 : go ? 1.68 : xiangqi ? 1.54 : 1.30;
                feed.boardFov = o.has("boardFov") ? o.get("boardFov").getAsDouble() : 46.0;
                if ("CAMERA".equals(feed.camKind)) {
                    feed.camStand = o.has("stand") && o.get("stand").getAsBoolean();
                    feed.camMount = o.has("mount") ? o.get("mount").getAsString() : "south";
                    feed.camYaw = o.has("yaw") ? o.get("yaw").getAsFloat() : 0f;
                    feed.camPitch = o.has("pitch") ? o.get("pitch").getAsFloat() : 0f;
                    feed.camFov = o.has("fov") ? o.get("fov").getAsFloat() : 62f;
                }
                return;
            }
        } catch (RuntimeException ignored) {}
        feed.camKind = "";
        feed.hasFrame = false;
    }

    /** Returns the live FBO TextureTarget if it has a valid live 3D video frame ready to draw. */
    @Nullable
    public static TextureTarget getLiveTexture(BlockPos masterPos) {
        LiveFeed feed = FEEDS.get(masterPos);
        if (feed == null || !feed.hasFrame || feed.fbo == null) return null;
        return feed.fbo;
    }

    /**
     * Invoked from GameRendererMixin at HEAD of renderLevel (outside BlockEntityRenderer, Sodium-safe!).
     * Renders live 3D video for visible screens whose bound table is loaded in the local client world.
     */
    public static void renderVisibleScreens(GameRenderer gameRenderer, Camera playerCamera, DeltaTracker deltaTracker,
                                            Consumer<Boolean> setRenderHand) {
        Minecraft mc = Minecraft.getInstance();
        frameCounter++;
        if (mc.level == null || mc.player == null) {
            clearAll();
            return;
        }
        var photo = pendingPhoto;
        if (photo != null && mc.level.getGameTime() >= photo.captureTick()) {
            pendingPhoto = null;
            takePhoto(mc, gameRenderer, deltaTracker, setRenderHand, photo);
            return;
        }
        String currentDim = mc.level.dimension().location().toString();
        Vec3 playerPos = mc.player.position();

        // Collect active visible feeds within render range and clean up stale FBOs.
        // A nested Sodium pass can skip drawing the screen briefly even while the viewer faces it.
        List<LiveFeed> active = new ArrayList<>();
        Iterator<Map.Entry<BlockPos, LiveFeed>> it = FEEDS.entrySet().iterator();
        while (it.hasNext()) {
            LiveFeed f = it.next().getValue();
            if (frameCounter - f.lastVisibleFrame > 300) {
                f.destroy();
                it.remove();
                continue;
            }
            if (!(mc.level.getBlockEntity(f.masterPos) instanceof BroadcastScreenBlockEntity screen)) {
                f.destroy();
                it.remove();
                continue;
            }
            if (!screenAhead(f.masterPos, screen.getBlockState().getValue(BroadcastScreenBlock.FACING),
                    f.clusterW, f.clusterH, playerCamera)) continue;
            f.lastVisibleFrame = frameCounter;
            if (!screen.hasBinding()) {
                f.hasFrame = false;
                continue;
            }
            // Sodium may omit a screen's block-entity pass while the nested camera is rebuilding visibility.
            updateFeed(f, screen, f.clusterW, f.clusterH, screen.getSnapshotJson());
            if (f.camKind.isEmpty() || !currentDim.equals(f.targetDim)) {
                f.hasFrame = false;
                continue;
            }
            if (f.masterPos.distToCenterSqr(playerPos) > MAX_VIEW_DIST_SQ) continue;
            if (!mc.level.isLoaded(f.targetPos)) {
                f.hasFrame = false;
                continue;
            }
            active.add(f);
        }
        if (active.isEmpty()) return;

        if ((frameCounter & 1L) != 0L && active.stream().allMatch(feed -> feed.hasFrame)) return;

        // Render 1 visible screen per active update (round-robin across multiple screens)
        LiveFeed feed = active.get(Math.floorMod(roundRobinIndex, active.size()));
        roundRobinIndex++;
        renderFeed(mc, gameRenderer, deltaTracker, setRenderHand, feed);
    }

    private static void takePhoto(Minecraft mc, GameRenderer renderer, DeltaTracker delta,
                                  Consumer<Boolean> setRenderHand, PendingPhoto photo) {
        String currentDim = mc.level.dimension().location().toString();
        if (currentDim.equals(photo.screenDimension()) && currentDim.equals(photo.sourceDimension())
                && mc.level.isLoaded(photo.screen()) && mc.level.isLoaded(photo.source())
                && mc.level.getBlockEntity(photo.screen()) instanceof BroadcastScreenBlockEntity screen
                && screen.hasBinding() && screen.getBoundPos().equals(photo.source())
                && screen.getBoundDim().equals(photo.sourceDimension())) {
            var cluster = BroadcastScreenBlockEntity.computeCluster(mc.level, photo.screen(),
                    screen.getBlockState().getValue(BroadcastScreenBlock.FACING));
            if (cluster.isMaster()) {
                var feed = FEEDS.computeIfAbsent(photo.screen(), LiveFeed::new);
                updateFeed(feed, screen, cluster.width(), cluster.height(), screen.getSnapshotJson());
                if (!feed.camKind.isEmpty() && feed.targetPos.equals(photo.source()) && currentDim.equals(feed.targetDim)) {
                    renderFeed(mc, renderer, delta, setRenderHand, feed);
                    if (feed.hasFrame) {
                        savePhoto(mc, feed);
                        return;
                    }
                }
            }
        }
        mc.gui.getChat().addMessage(Component.translatable("broadcast_for_minecraft.ui.photo_unavailable"));
    }

    private static void savePhoto(Minecraft mc, LiveFeed feed) {
        var image = Screenshot.takeScreenshot(feed.fbo);
        double aspect = (double) feed.clusterW / feed.clusterH;
        var directory = mc.gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR);
        Util.ioPool().execute(() -> {
            Component message;
            try (image) {
                Files.createDirectories(directory);
                var file = Files.createTempFile(directory, "broadcast-", ".png");
                try {
                    int w = image.getWidth(), h = image.getHeight();
                    int photoW = Math.max(1, Math.min(w, (int) Math.round(h * aspect)));
                    int photoH = Math.max(1, Math.min(h, (int) Math.round(w / aspect)));
                    if (photoW == w && photoH == h) {
                        image.writeToFile(file);
                    } else {
                        try (var resized = new NativeImage(photoW, photoH, false)) {
                            image.resizeSubRectTo(0, 0, w, h, resized);
                            resized.writeToFile(file);
                        }
                    }
                } catch (IOException | RuntimeException failure) {
                    Files.deleteIfExists(file);
                    throw failure;
                }
                var link = Component.literal(file.getFileName().toString()).withStyle(style ->
                        style.withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE,
                                file.toAbsolutePath().toString())));
                message = Component.translatable("screenshot.success", link);
            } catch (IOException | RuntimeException failure) {
                BroadcastMod.LOGGER.warn("Unable to save broadcast photo", failure);
                message = Component.translatable("screenshot.failure", failure.getMessage());
            }
            var chat = message;
            mc.execute(() -> mc.gui.getChat().addMessage(chat));
        });
    }

    private static void renderFeed(Minecraft mc, GameRenderer gameRenderer, DeltaTracker deltaTracker,
                                   Consumer<Boolean> setRenderHand, LiveFeed feed) {
        RenderTarget oldMainTarget = mc.getMainRenderTarget();
        // Match mainRenderTarget dimensions 1:1 so internal LevelRenderer/Sodium targets & glViewport
        // NEVER mismatch between terrain chunks, entities, and BlockEntityRenderers!
        feed.ensureFbo(oldMainTarget.width, oldMainTarget.height);
        // Live zero-latency read when bound directly to a loaded camera block in the client world
        if ("CAMERA".equals(feed.camKind)
                && mc.level.getBlockEntity(feed.targetPos) instanceof BroadcastCameraBlockEntity camBe) {
            feed.camStand = camBe.isStandCamera();
            feed.camMount = camBe.getMountFace().getName();
            feed.camYaw = camBe.getCamYaw();
            feed.camPitch = camBe.getCamPitch();
            feed.camFov = camBe.getCamFov();
        }

        double aspect = feed.clusterW / (double) feed.clusterH;
        activeAspect = aspect;
        activeShowSpectators = feed.showSpectators;
        double[] goal = computeTargetPose(feed, aspect);
        Vec3 goalEye = new Vec3(goal[0], goal[1], goal[2]);
        float goalYaw = (float) goal[3];
        float goalPitch = (float) goal[4];
        activeFov = goal[5];

        // Instant broadcast camera cut (no smooth glide/swoop animation)
        feed.curEye = goalEye;
        feed.curYaw = goalYaw;
        feed.curPitch = goalPitch;
        feed.poseInit = true;

        if (virtualCamera == null || virtualCamera.level() != mc.level) {
            virtualCamera = new Marker(EntityType.PLAYER, mc.level);
        }
        virtualCamera.setPos(feed.curEye);
        virtualCamera.setYRot(feed.curYaw);
        virtualCamera.setXRot(feed.curPitch);
        virtualCamera.setOldPosAndRot();

        Entity oldCamEntity = mc.getCameraEntity();
        CameraType oldCamType = mc.options.getCameraType();
        boolean oldHideGui = mc.options.hideGui;
        Matrix4f oldProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        float[] oldFogColor = RenderSystem.getShaderFogColor().clone();
        float[] oldShaderColor = RenderSystem.getShaderColor().clone();
        float oldFogStart = RenderSystem.getShaderFogStart(), oldFogEnd = RenderSystem.getShaderFogEnd();
        var oldFogShape = RenderSystem.getShaderFogShape();

        activeCameraBlock = "CAMERA".equals(feed.camKind) ? feed.targetPos : null;
        renderingCamera = true;
        try {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            setRenderHand.accept(false);
            mc.setCameraEntity(virtualCamera);

            ((MinecraftAccessor) mc).salasasa$setMainRenderTarget(feed.fbo);
            feed.fbo.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.colorMask(true, true, true, true);
            feed.fbo.clear(Minecraft.ON_OSX);
            feed.fbo.bindWrite(true);

            gameRenderer.renderLevel(deltaTracker);
            feed.hasFrame = true;
        } catch (RuntimeException t) {
            if (!feed.loggedRenderError) {
                BroadcastMod.LOGGER.warn("Could not render broadcast feed at {}", feed.masterPos, t);
                feed.loggedRenderError = true;
            }
            feed.hasFrame = false;
        } finally {
            renderingCamera = false;
            activeCameraBlock = null;
            mc.setCameraEntity(oldCamEntity);
            mc.options.setCameraType(oldCamType);
            mc.options.hideGui = oldHideGui;
            ((MinecraftAccessor) mc).salasasa$setMainRenderTarget(oldMainTarget);
            oldMainTarget.bindWrite(true);
            RenderSystem.setProjectionMatrix(oldProj, oldSorting);
            RenderSystem.setShaderColor(oldShaderColor[0], oldShaderColor[1], oldShaderColor[2], oldShaderColor[3]);
            RenderSystem.setShaderFogStart(oldFogStart);
            RenderSystem.setShaderFogEnd(oldFogEnd);
            RenderSystem.setShaderFogShape(oldFogShape);
            RenderSystem.setShaderFogColor(oldFogColor[0], oldFogColor[1], oldFogColor[2], oldFogColor[3]);
        }
    }

    /**
     * Computes exact real-player seated camera pose {eyeX, eyeY, eyeZ, yaw, pitch, fov}
     * matching salasasa_for_minecraft's TableCameraFraming and boardgames_for_minecraft's SeatedBoardCamera!
     */
    public static double[] computeTargetPose(LiveFeed feed, double aspect) {
        double cx = feed.targetPos.getX() + 0.5;
        double cy = feed.targetPos.getY();
        double cz = feed.targetPos.getZ() + 0.5;

        if ("CAMERA".equals(feed.camKind)) {
            // Position virtual camera right in front of the physical camera lens so its housing never blocks the view
            double baseY = feed.camStand ? 1.88 : ("down".equals(feed.camMount) ? 0.72 : 0.50);
            double yawRad = Math.toRadians(feed.camYaw);
            double pitchRad = Math.toRadians(feed.camPitch);
            double lookX = -Math.sin(yawRad) * Math.cos(pitchRad);
            double lookY = -Math.sin(pitchRad);
            double lookZ = Math.cos(yawRad) * Math.cos(pitchRad);
            double forward = feed.camStand ? 0.36 : 0.24;
            double eyeX = cx + lookX * forward;
            double eyeY = cy + baseY + lookY * forward;
            double eyeZ = cz + lookZ * forward;
            return new double[]{eyeX, eyeY, eyeZ, feed.camYaw, feed.camPitch, feed.camFov};
        }

        if ("MAHJONG".equals(feed.camKind)) {
            // Exact real Mahjong seated player POV (FOV 40, pitch 45, rotating around chair 0..3!)
            // Fit full 3x3 cabinet + standing tiles cleanly across any monitor aspect ratio
            int side = feed.activeChair & 3;
            double turn = Math.toRadians(side * 90.0);
            double pitchDeg = 46.0;
            double tilt = Math.toRadians(pitchDeg);
            double fov = 40.0;
            double fitScale = 1.0 / Math.min(1.0, Math.max(0.45, aspect));
            double dist = 4.35 * fitScale;
            double eyeX = cx - Math.sin(turn) * Math.cos(tilt) * dist;
            double eyeY = (cy + 0.95) + Math.sin(tilt) * dist;
            double eyeZ = cz + Math.cos(turn) * Math.cos(tilt) * dist;
            double yaw = lookYaw(cx - eyeX, cz - eyeZ);
            return new double[]{eyeX, eyeY, eyeZ, yaw, pitchDeg, fov};
        }

        Direction facing = parseFacing(feed.targetFacing);
        if ("DEMO".equals(feed.camKind)) {
            // Squarely facing the giant 2.2-wide floor Demo Board
            double fitScale = 1.0 / Math.min(1.0, Math.max(0.50, aspect));
            double dist = 2.75 * fitScale;
            double eyeX = cx + facing.getStepX() * dist;
            double eyeY = cy + 1.42;
            double eyeZ = cz + facing.getStepZ() * dist;
            double yaw = lookYaw(cx - eyeX, cz - eyeZ);
            return new double[]{eyeX, eyeY, eyeZ, yaw, 2.0, 48.0};
        }

        double fitScale = 1.0 / Math.min(1.0, Math.max(0.50, aspect));
        double backDist = feed.boardBack * fitScale;
        double height = feed.boardHeight * fitScale;
        Direction seatDir = (feed.followBoardTurn && feed.activeChair == 1) ? facing.getOpposite() : facing;

        double targetY = cy + feed.boardTop;
        double eyeX = cx + seatDir.getStepX() * backDist;
        double eyeY = targetY + height;
        double eyeZ = cz + seatDir.getStepZ() * backDist;
        double dx = cx - eyeX;
        double dy = targetY - eyeY;
        double dz = cz - eyeZ;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        double yaw = lookYaw(dx, dz);
        double pitch = Math.toDegrees(-Math.atan2(dy, horiz));
        return new double[]{eyeX, eyeY, eyeZ, yaw, pitch, feed.boardFov};
    }

    private static double lookYaw(double dx, double dz) {
        return Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
    }

    private static Direction parseFacing(String name) {
        return switch (name == null ? "" : name.toLowerCase()) {
            case "north" -> Direction.NORTH;
            case "east" -> Direction.EAST;
            case "west" -> Direction.WEST;
            default -> Direction.SOUTH;
        };
    }
}

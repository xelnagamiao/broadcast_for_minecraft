package cn.salasasa.broadcast.client;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import cn.salasasa.broadcast.client.render.RenderCompat;
import cn.salasasa.broadcast.client.screen.BroadcastBindScreen;
import cn.salasasa.broadcast.client.screen.CameraAdjustScreen;
import cn.salasasa.broadcast.network.BroadcastPayloads;
//? if <1.21.9 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class BroadcastClient {
    public static final ResourceLocation[] HELD_MODEL_IDS = {
            BroadcastMod.id("held/broadcast_screen"),
            BroadcastMod.id("held/security_camera"),
            BroadcastMod.id("held/stand_camera")
    };

    private BroadcastClient() {}

    public static void onDisconnect() {
        BroadcastCameraManager.clearAll();
    }

    //? if <1.21.9 {
    public static void renderLocalPlayerInBroadcastPass(Camera camera, float pt, PoseStack poseStack, MultiBufferSource consumers) {
        if (!BroadcastCameraManager.isRenderingCamera()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (!BroadcastCameraManager.isShowSpectators() && !player.isPassenger()) return;

        Vec3 camPos = camera.getPosition();
        double px = Mth.lerp(pt, player.xOld, player.getX());
        double py = Mth.lerp(pt, player.yOld, player.getY());
        double pz = Mth.lerp(pt, player.zOld, player.getZ());
        var dispatcher = mc.getEntityRenderDispatcher();
        int light = dispatcher.getPackedLightCoords(player, pt);
        dispatcher.render(player, px - camPos.x, py - camPos.y, pz - camPos.z,
                player.getYRot(), pt, poseStack, consumers, light);
    }
    //?}

    public static void onRenderHud(GuiGraphics guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (RenderCompat.getScreen(mc) != null) return;
        if (!(mc.hitResult instanceof BlockHitResult bhr) || bhr.getType() != HitResult.Type.BLOCK) return;
        var bs = mc.level.getBlockState(bhr.getBlockPos());
        if (!bs.is(BroadcastMod.STAND_CAMERA_BLOCK) && !bs.is(BroadcastMod.SECURITY_CAMERA_BLOCK)) return;

        Component hint = Component.translatable("broadcast_for_minecraft.ui.stand_cam_hint");
        int sw = guiGraphics.guiWidth();
        int sh = guiGraphics.guiHeight();
        int tw = mc.font.width(hint);
        int x = (sw - tw) / 2;
        int y = sh - 54;
        guiGraphics.fill(x - 6, y - 3, x + tw + 6, y + 11, 0xAA10141C);
        guiGraphics.drawString(mc.font, hint, x, y, 0xFFFFF8E1, true);
    }

    public static void handleOpenBindScreen(Minecraft client, BroadcastPayloads.OpenBindScreenPayload payload) {
        var screen = new BroadcastBindScreen(payload.masterPos(), payload.boundLabel(), payload.sourcesJson());
        if (RenderCompat.getScreen(client) instanceof BroadcastBindScreen previous) screen.keepFilterFrom(previous);
        RenderCompat.setScreen(client, screen);
    }

    public static void handleOpenCameraAdjust(Minecraft client, BroadcastPayloads.OpenCameraAdjustPayload payload) {
        RenderCompat.setScreen(client, new CameraAdjustScreen(
                payload.camPos(), payload.yaw(), payload.pitch(), payload.fov(), payload.label()));
    }

    public static void handlePhotoAccepted(Minecraft client, BroadcastPayloads.PhotoAcceptedPayload payload) {
        if (client.level != null && client.level.getBlockEntity(payload.masterPos()) instanceof BroadcastScreenBlockEntity screen) {
            BroadcastCameraManager.acceptPhoto(screen, payload.captureTick());
        }
    }
}

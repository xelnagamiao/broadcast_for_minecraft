package cn.salasasa.broadcast.client;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import cn.salasasa.broadcast.client.render.BroadcastCameraBlockEntityRenderer;
import cn.salasasa.broadcast.client.render.BroadcastScreenRenderer;
import cn.salasasa.broadcast.client.screen.BroadcastBindScreen;
import cn.salasasa.broadcast.client.screen.CameraAdjustScreen;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BroadcastClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLoadingPlugin.register(context -> context.addModels(
                BroadcastMod.id("held/broadcast_screen"),
                BroadcastMod.id("held/security_camera"),
                BroadcastMod.id("held/stand_camera")));
        BlockEntityRenderers.register(BroadcastMod.BROADCAST_SCREEN_BE, BroadcastScreenRenderer::new);
        BlockEntityRenderers.register(BroadcastMod.BROADCAST_CAMERA_BE, BroadcastCameraBlockEntityRenderer::new);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(BroadcastCameraManager::clearAll));

        // Vanilla LevelRenderer skips LocalPlayer whenever cameraEntity != mc.player;
        // render the local player explicitly during the broadcast camera pass when spectators are enabled (or seated)!
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (!BroadcastCameraManager.isRenderingCamera()) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || context.matrixStack() == null || context.consumers() == null) return;
            if (!BroadcastCameraManager.isShowSpectators() && !player.isPassenger()) return;

            float pt = context.tickCounter().getGameTimeDeltaPartialTick(true);
            Vec3 camPos = context.camera().getPosition();
            double px = Mth.lerp(pt, player.xOld, player.getX());
            double py = Mth.lerp(pt, player.yOld, player.getY());
            double pz = Mth.lerp(pt, player.zOld, player.getZ());
            var dispatcher = mc.getEntityRenderDispatcher();
            int light = dispatcher.getPackedLightCoords(player, pt);
            dispatcher.render(player, px - camPos.x, py - camPos.y, pz - camPos.z,
                    player.getYRot(), pt, context.matrixStack(), context.consumers(), light);
        });

        // Show crisp bottom prompt "右键调整摄像机角度" whenever crosshair points at either camera block
        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            if (mc.screen != null) return;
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
        });

        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.OpenBindScreenPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                var screen = new BroadcastBindScreen(payload.masterPos(), payload.boundLabel(), payload.sourcesJson());
                if (context.client().screen instanceof BroadcastBindScreen previous) screen.keepFilterFrom(previous);
                context.client().setScreen(screen);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.OpenCameraAdjustPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                context.client().setScreen(new CameraAdjustScreen(
                        payload.camPos(), payload.yaw(), payload.pitch(), payload.fov(), payload.label()));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.PhotoAcceptedPayload.TYPE, (payload, context) -> {
            var client = context.client();
            if (client.level != null && client.level.getBlockEntity(payload.masterPos()) instanceof BroadcastScreenBlockEntity screen)
                BroadcastCameraManager.acceptPhoto(screen, payload.captureTick());
        });
    }
}

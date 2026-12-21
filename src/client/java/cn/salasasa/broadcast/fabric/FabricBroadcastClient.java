//? if fabric {
package cn.salasasa.broadcast.fabric;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.client.BroadcastClient;
import cn.salasasa.broadcast.client.platform.BroadcastClientPlatform;
import cn.salasasa.broadcast.client.render.BroadcastCameraBlockEntityRenderer;
import cn.salasasa.broadcast.client.render.BroadcastScreenRenderer;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import net.fabricmc.api.ClientModInitializer;
//? if <1.21.4 {
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
//?}
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? if <26.4 {
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
//?} else {
/*import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
*///?}
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
*///?} else {
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
//?}
//? if <1.21.9 {
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
//?}
//? if >=1.20.5 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
*///?}

public final class FabricBroadcastClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BroadcastClientPlatform.init(new BroadcastClientPlatform() {
            //? if >=1.20.5 {
            @Override
            public void sendToServer(CustomPacketPayload payload) {
                ClientPlayNetworking.send(payload);
            }

            @Override
            public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
                return ClientPlayNetworking.canSend(type);
            }
            //?} else {
            /*@Override
            public void sendToServer(Object payload) {
                FriendlyByteBuf buf = PacketByteBufs.create();
                if (payload instanceof BroadcastPayloads.PhotoStartPayload p) {
                    BroadcastPayloads.PhotoStartPayload.encode(p, buf);
                    ClientPlayNetworking.send(BroadcastPayloads.PhotoStartPayload.ID, buf);
                } else if (payload instanceof BroadcastPayloads.BindActionPayload p) {
                    BroadcastPayloads.BindActionPayload.encode(p, buf);
                    ClientPlayNetworking.send(BroadcastPayloads.BindActionPayload.ID, buf);
                } else if (payload instanceof BroadcastPayloads.CameraAdjustPayload p) {
                    BroadcastPayloads.CameraAdjustPayload.encode(p, buf);
                    ClientPlayNetworking.send(BroadcastPayloads.CameraAdjustPayload.ID, buf);
                }
            }

            @Override
            public boolean canSendToServer(ResourceLocation id) {
                return ClientPlayNetworking.canSend(id);
            }
            *///?}

            //? if <1.21.4 {
            @Override
            public BakedModel getHeldModel(ModelManager manager, ResourceLocation modelId) {
                return ((FabricBakedModelManager) manager).getModel(modelId);
            }
            //?}
        });

        //? if <1.21.4 {
        ModelLoadingPlugin.register(context -> context.addModels(BroadcastClient.HELD_MODEL_IDS));
        //?}
        //? if >=26.4 {
        /*Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BroadcastMod.saveId("broadcast_screen"),
                (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity, BroadcastScreenRenderer.State>) BroadcastScreenRenderer::new);
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BroadcastMod.saveId("broadcast_camera"),
                (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity, BroadcastCameraBlockEntityRenderer.State>) BroadcastCameraBlockEntityRenderer::new);
        *///?} else {
        BlockEntityRenderers.register(BroadcastMod.BROADCAST_SCREEN_BE, BroadcastScreenRenderer::new);
        BlockEntityRenderers.register(BroadcastMod.BROADCAST_CAMERA_BE, BroadcastCameraBlockEntityRenderer::new);
        //?}
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(BroadcastClient::onDisconnect));

        //? if >=1.21 && <1.21.9 {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() == null || context.consumers() == null) return;
            BroadcastClient.renderLocalPlayerInBroadcastPass(
                    context.camera(), context.tickCounter().getGameTimeDeltaPartialTick(true),
                    context.matrixStack(), context.consumers());
        });
        //?} else if <1.21 {
        /*WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() == null || context.consumers() == null) return;
            BroadcastClient.renderLocalPlayerInBroadcastPass(
                    context.camera(), context.tickDelta(),
                    context.matrixStack(), context.consumers());
        });
        *///?}

        //? if >=26.4 {
        /*HudElementRegistry.addLast(BroadcastMod.id("hud"), BroadcastClient::onRenderHud);
        *///?} else if >=26.1 {
        /*HudElementRegistry.addLast(BroadcastMod.id("hud"), (graphics, tickCounter) -> BroadcastClient.onRenderHud(graphics));
        *///?} else {
        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) -> BroadcastClient.onRenderHud(guiGraphics));
        //?}

        //? if >=1.20.5 {
        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.OpenBindScreenPayload.TYPE, (payload, context) ->
                context.client().execute(() -> BroadcastClient.handleOpenBindScreen(context.client(), payload)));
        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.OpenCameraAdjustPayload.TYPE, (payload, context) ->
                context.client().execute(() -> BroadcastClient.handleOpenCameraAdjust(context.client(), payload)));
        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.PhotoAcceptedPayload.TYPE, (payload, context) ->
                context.client().execute(() -> BroadcastClient.handlePhotoAccepted(context.client(), payload)));
        //?} else {
        /*ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.OpenBindScreenPayload.ID, (client, handler, buf, responseSender) -> {
            BroadcastPayloads.OpenBindScreenPayload payload = BroadcastPayloads.OpenBindScreenPayload.decode(buf);
            client.execute(() -> BroadcastClient.handleOpenBindScreen(client, payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.OpenCameraAdjustPayload.ID, (client, handler, buf, responseSender) -> {
            BroadcastPayloads.OpenCameraAdjustPayload payload = BroadcastPayloads.OpenCameraAdjustPayload.decode(buf);
            client.execute(() -> BroadcastClient.handleOpenCameraAdjust(client, payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(BroadcastPayloads.PhotoAcceptedPayload.ID, (client, handler, buf, responseSender) -> {
            BroadcastPayloads.PhotoAcceptedPayload payload = BroadcastPayloads.PhotoAcceptedPayload.decode(buf);
            client.execute(() -> BroadcastClient.handlePhotoAccepted(client, payload));
        });
        *///?}
    }
}
//?}

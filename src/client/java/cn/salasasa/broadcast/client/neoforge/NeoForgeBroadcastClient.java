//? if neoforge {
/*package cn.salasasa.broadcast.client.neoforge;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.client.BroadcastClient;
import cn.salasasa.broadcast.client.platform.BroadcastClientPlatform;
import cn.salasasa.broadcast.client.render.BroadcastCameraBlockEntityRenderer;
import cn.salasasa.broadcast.client.render.BroadcastScreenRenderer;
import cn.salasasa.broadcast.neoforge.NeoForgeBroadcastMod;
import net.minecraft.client.Minecraft;
//? if <1.21.4 {
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
//?}
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
//? if >=26.4 {
/^import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
^///?} else {
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
//?}
//? if <1.21.9 {
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
//?}
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = BroadcastMod.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeBroadcastClient {
    public NeoForgeBroadcastClient(IEventBus modBus) {
        BroadcastClientPlatform.init(new BroadcastClientPlatform() {
            @Override
            public void sendToServer(CustomPacketPayload payload) {
                //? if >=1.21.5 {
                /^net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
                ^///?} else {
                PacketDistributor.sendToServer(payload);
                //?}
            }

            @Override
            public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
                var conn = Minecraft.getInstance().getConnection();
                return conn != null && conn.hasChannel(type);
            }

            //? if <1.21.4 {
            @Override
            public BakedModel getHeldModel(ModelManager manager, ResourceLocation modelId) {
                return manager.getModel(ModelResourceLocation.standalone(modelId));
            }
            //?}
        });

        NeoForgeBroadcastMod.clientOpenBindHandler = payload ->
                BroadcastClient.handleOpenBindScreen(Minecraft.getInstance(), payload);
        NeoForgeBroadcastMod.clientOpenCameraHandler = payload ->
                BroadcastClient.handleOpenCameraAdjust(Minecraft.getInstance(), payload);
        NeoForgeBroadcastMod.clientPhotoAcceptedHandler = payload ->
                BroadcastClient.handlePhotoAccepted(Minecraft.getInstance(), payload);

        //? if <1.21.4 {
        modBus.addListener(NeoForgeBroadcastClient::onRegisterAdditionalModels);
        //?}
        //? if >=26.4 {
        /^modBus.addListener(NeoForgeBroadcastClient::onRegisterClient);
        ^///?} else {
        modBus.addListener(NeoForgeBroadcastClient::onRegisterRenderers);
        //?}

        NeoForge.EVENT_BUS.addListener(NeoForgeBroadcastClient::onDisconnect);
        //? if <1.21.9 {
        NeoForge.EVENT_BUS.addListener(NeoForgeBroadcastClient::onRenderLevelStage);
        //?}
        //? if >=26.4 {
        /^NeoForge.EVENT_BUS.addListener(NeoForgeBroadcastClient::onRenderHud);
        ^///?} else {
        NeoForge.EVENT_BUS.addListener(NeoForgeBroadcastClient::onRenderGui);
        //?}
    }

    //? if <1.21.4 {
    private static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        for (ResourceLocation id : BroadcastClient.HELD_MODEL_IDS) {
            event.register(ModelResourceLocation.standalone(id));
        }
    }
    //?}

    //? if >=26.4 {
    /^private static void onRegisterClient(RegisterEvent event) {
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            helper.register(BroadcastMod.saveId("broadcast_screen"),
                    (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity, BroadcastScreenRenderer.State>) BroadcastScreenRenderer::new);
            helper.register(BroadcastMod.saveId("broadcast_camera"),
                    (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity, BroadcastCameraBlockEntityRenderer.State>) BroadcastCameraBlockEntityRenderer::new);
        });
    }

    private static void onRenderHud(RenderHudEvent.Post event) {
        BroadcastClient.onRenderHud(event.getGuiGraphics());
    }
    ^///?} else {
    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BroadcastMod.BROADCAST_SCREEN_BE, BroadcastScreenRenderer::new);
        event.registerBlockEntityRenderer(BroadcastMod.BROADCAST_CAMERA_BE, BroadcastCameraBlockEntityRenderer::new);
    }

    private static void onRenderGui(RenderGuiEvent.Post event) {
        BroadcastClient.onRenderHud(event.getGuiGraphics());
    }
    //?}

    //? if <1.21.9 {
    private static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        BroadcastClient.renderLocalPlayerInBroadcastPass(
                event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(true),
                event.getPoseStack(), mc.renderBuffers().bufferSource());
    }
    //?}

    private static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft.getInstance().execute(BroadcastClient::onDisconnect);
    }
}
*///?}

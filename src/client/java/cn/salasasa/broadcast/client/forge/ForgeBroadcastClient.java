//? if forge {
/*package cn.salasasa.broadcast.client.forge;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.client.BroadcastClient;
import cn.salasasa.broadcast.client.platform.BroadcastClientPlatform;
import cn.salasasa.broadcast.client.render.BroadcastCameraBlockEntityRenderer;
import cn.salasasa.broadcast.client.render.BroadcastScreenRenderer;
import cn.salasasa.broadcast.forge.ForgeBroadcastMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = BroadcastMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeBroadcastClient {
    private ForgeBroadcastClient() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        BroadcastClientPlatform.init(new BroadcastClientPlatform() {
            @Override
            public void sendToServer(Object payload) {
                ForgeBroadcastMod.CHANNEL.sendToServer(payload);
            }

            @Override
            public boolean canSendToServer(ResourceLocation id) {
                return Minecraft.getInstance().getConnection() != null;
            }

            @Override
            public BakedModel getHeldModel(ModelManager manager, ResourceLocation modelId) {
                return manager.getModel(modelId);
            }
        });

        ForgeBroadcastMod.clientOpenBindHandler = p ->
                Minecraft.getInstance().execute(() -> BroadcastClient.handleOpenBindScreen(Minecraft.getInstance(), p));
        ForgeBroadcastMod.clientOpenCamAdjustHandler = p ->
                Minecraft.getInstance().execute(() -> BroadcastClient.handleOpenCameraAdjust(Minecraft.getInstance(), p));
        ForgeBroadcastMod.clientPhotoAcceptedHandler = p ->
                Minecraft.getInstance().execute(() -> BroadcastClient.handlePhotoAccepted(Minecraft.getInstance(), p));

        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) ->
                Minecraft.getInstance().execute(BroadcastClient::onDisconnect));
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) ->
                BroadcastClient.onRenderHud(e.getGuiGraphics()));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        BlockEntityRenderers.register(BroadcastMod.BROADCAST_SCREEN_BE, BroadcastScreenRenderer::new);
        BlockEntityRenderers.register(BroadcastMod.BROADCAST_CAMERA_BE, BroadcastCameraBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        for (ResourceLocation id : BroadcastClient.HELD_MODEL_IDS) {
            event.register(id);
        }
    }
}
*///?}

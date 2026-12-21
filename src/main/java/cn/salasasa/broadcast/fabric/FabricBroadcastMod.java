//? if fabric {
package cn.salasasa.broadcast.fabric;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import cn.salasasa.broadcast.platform.BroadcastPlatform;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
*///?} else {
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
//?}
//? if >=1.20.5 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
*///?}
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;

public final class FabricBroadcastMod implements ModInitializer {
    @Override
    public void onInitialize() {
        BroadcastPlatform.init(new BroadcastPlatform() {
            //? if >=1.20.5 {
            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                ServerPlayNetworking.send(player, payload);
            }
            //?} else {
            /*@Override
            public void sendToPlayer(ServerPlayer player, Object payload) {
                FriendlyByteBuf buf = PacketByteBufs.create();
                if (payload instanceof BroadcastPayloads.OpenBindScreenPayload p) {
                    BroadcastPayloads.OpenBindScreenPayload.encode(p, buf);
                    ServerPlayNetworking.send(player, BroadcastPayloads.OpenBindScreenPayload.ID, buf);
                } else if (payload instanceof BroadcastPayloads.OpenCameraAdjustPayload p) {
                    BroadcastPayloads.OpenCameraAdjustPayload.encode(p, buf);
                    ServerPlayNetworking.send(player, BroadcastPayloads.OpenCameraAdjustPayload.ID, buf);
                } else if (payload instanceof BroadcastPayloads.PhotoAcceptedPayload p) {
                    BroadcastPayloads.PhotoAcceptedPayload.encode(p, buf);
                    ServerPlayNetworking.send(player, BroadcastPayloads.PhotoAcceptedPayload.ID, buf);
                }
            }
            *///?}

            @Override
            public CreativeModeTab.Builder creativeTabBuilder() {
                //? if >=26.1 {
                /*return FabricCreativeModeTab.builder();
                *///?} else {
                return FabricItemGroup.builder();
                //?}
            }

            @Override
            public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(
                    BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
                return FabricBlockEntityTypeBuilder.create(factory::apply, blocks).build();
            }
        });

        BroadcastMod.registerBlocks((id, block) -> Registry.register(BuiltInRegistries.BLOCK, id, block));
        BroadcastMod.registerItems((id, item) -> Registry.register(BuiltInRegistries.ITEM, id, item));
        BroadcastMod.registerBlockEntities((id, be) -> Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, be));
        BroadcastMod.registerCreativeTabs((id, tab) -> Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, tab));

        //? if >=26.1 {
        /*CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> BroadcastMod.fillFunctionalBlocksTab(entries::accept));
        *///?} else {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> BroadcastMod.fillFunctionalBlocksTab(entries::accept));
        //?}

        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(BroadcastSourceBridge::onBlockEntityLoad);
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register(BroadcastSourceBridge::onBlockEntityUnload);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BroadcastSourceBridge.clearAll());

        //? if >=26.1 {
        /*PayloadTypeRegistry.clientboundPlay().register(BroadcastPayloads.OpenBindScreenPayload.TYPE, BroadcastPayloads.OpenBindScreenPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BroadcastPayloads.BindActionPayload.TYPE, BroadcastPayloads.BindActionPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BroadcastPayloads.OpenCameraAdjustPayload.TYPE, BroadcastPayloads.OpenCameraAdjustPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BroadcastPayloads.CameraAdjustPayload.TYPE, BroadcastPayloads.CameraAdjustPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BroadcastPayloads.PhotoStartPayload.TYPE, BroadcastPayloads.PhotoStartPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BroadcastPayloads.PhotoAcceptedPayload.TYPE, BroadcastPayloads.PhotoAcceptedPayload.CODEC);
        *///?} else if >=1.20.5 {
        PayloadTypeRegistry.playS2C().register(BroadcastPayloads.OpenBindScreenPayload.TYPE, BroadcastPayloads.OpenBindScreenPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcastPayloads.BindActionPayload.TYPE, BroadcastPayloads.BindActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastPayloads.OpenCameraAdjustPayload.TYPE, BroadcastPayloads.OpenCameraAdjustPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcastPayloads.CameraAdjustPayload.TYPE, BroadcastPayloads.CameraAdjustPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcastPayloads.PhotoStartPayload.TYPE, BroadcastPayloads.PhotoStartPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastPayloads.PhotoAcceptedPayload.TYPE, BroadcastPayloads.PhotoAcceptedPayload.CODEC);
        //?}

        //? if >=1.20.5 {
        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.PhotoStartPayload.TYPE, (payload, context) ->
                context.server().execute(() -> BroadcastMod.handlePhotoStart(context.player(), payload)));
        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.BindActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> BroadcastMod.handleBindAction(context.player(), payload)));
        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.CameraAdjustPayload.TYPE, (payload, context) ->
                context.server().execute(() -> BroadcastMod.handleCameraAdjust(context.player(), payload)));
        //?} else {
        /*ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.PhotoStartPayload.ID, (server, player, handler, buf, responseSender) -> {
            BroadcastPayloads.PhotoStartPayload payload = BroadcastPayloads.PhotoStartPayload.decode(buf);
            server.execute(() -> BroadcastMod.handlePhotoStart(player, payload));
        });
        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.BindActionPayload.ID, (server, player, handler, buf, responseSender) -> {
            BroadcastPayloads.BindActionPayload payload = BroadcastPayloads.BindActionPayload.decode(buf);
            server.execute(() -> BroadcastMod.handleBindAction(player, payload));
        });
        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.CameraAdjustPayload.ID, (server, player, handler, buf, responseSender) -> {
            BroadcastPayloads.CameraAdjustPayload payload = BroadcastPayloads.CameraAdjustPayload.decode(buf);
            server.execute(() -> BroadcastMod.handleCameraAdjust(player, payload));
        });
        *///?}

        BroadcastMod.logInitialized();
    }
}
//?}

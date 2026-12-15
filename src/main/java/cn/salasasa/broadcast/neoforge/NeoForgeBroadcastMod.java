//? if neoforge {
/*package cn.salasasa.broadcast.neoforge;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import cn.salasasa.broadcast.platform.BroadcastPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.function.BiFunction;
import java.util.function.Consumer;

@Mod(BroadcastMod.MOD_ID)
public final class NeoForgeBroadcastMod {
    public static Consumer<BroadcastPayloads.OpenBindScreenPayload> clientOpenBindHandler = p -> {};
    public static Consumer<BroadcastPayloads.OpenCameraAdjustPayload> clientOpenCameraHandler = p -> {};
    public static Consumer<BroadcastPayloads.PhotoAcceptedPayload> clientPhotoAcceptedHandler = p -> {};

    public NeoForgeBroadcastMod(IEventBus modBus) {
        BroadcastPlatform.init(new BroadcastPlatform() {
            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                PacketDistributor.sendToPlayer(player, payload);
            }

            @Override
            public CreativeModeTab.Builder creativeTabBuilder() {
                return CreativeModeTab.builder();
            }

            @Override
            public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(
                    BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
                //? if >=1.21.2 {
                /^return new BlockEntityType<>(factory::apply, blocks);
                ^///?} else {
                return BlockEntityType.Builder.of(factory::apply, blocks).build(null);
                //?}
            }
        });

        modBus.addListener(this::onRegister);
        modBus.addListener(this::onBuildCreativeTab);
        modBus.addListener(this::onRegisterPayloads);

        NeoForge.EVENT_BUS.addListener(this::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(this::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(this::onServerStopped);

        BroadcastMod.logInitialized();
    }

    private void onRegister(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> BroadcastMod.registerBlocks(helper::register));
        event.register(Registries.ITEM, helper -> BroadcastMod.registerItems(helper::register));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> BroadcastMod.registerBlockEntities(helper::register));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> BroadcastMod.registerCreativeTabs(helper::register));
    }

    private void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            BroadcastMod.fillFunctionalBlocksTab(event::accept);
        }
    }

    private void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(BroadcastPayloads.OpenBindScreenPayload.TYPE, BroadcastPayloads.OpenBindScreenPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> clientOpenBindHandler.accept(payload)));
        registrar.playToClient(BroadcastPayloads.OpenCameraAdjustPayload.TYPE, BroadcastPayloads.OpenCameraAdjustPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> clientOpenCameraHandler.accept(payload)));
        registrar.playToClient(BroadcastPayloads.PhotoAcceptedPayload.TYPE, BroadcastPayloads.PhotoAcceptedPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> clientPhotoAcceptedHandler.accept(payload)));
        registrar.playToServer(BroadcastPayloads.BindActionPayload.TYPE, BroadcastPayloads.BindActionPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) BroadcastMod.handleBindAction(sp, payload);
                }));
        registrar.playToServer(BroadcastPayloads.CameraAdjustPayload.TYPE, BroadcastPayloads.CameraAdjustPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) BroadcastMod.handleCameraAdjust(sp, payload);
                }));
        registrar.playToServer(BroadcastPayloads.PhotoStartPayload.TYPE, BroadcastPayloads.PhotoStartPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) BroadcastMod.handlePhotoStart(sp, payload);
                }));
    }

    private void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel sl && event.getChunk() instanceof LevelChunk lc) {
            for (BlockEntity be : lc.getBlockEntities().values()) {
                BroadcastSourceBridge.onBlockEntityLoad(be, sl);
            }
        }
    }

    private void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel sl && event.getChunk() instanceof LevelChunk lc) {
            for (BlockEntity be : lc.getBlockEntities().values()) {
                BroadcastSourceBridge.onBlockEntityUnload(be, sl);
            }
        }
    }

    private void onServerStopped(ServerStoppedEvent event) {
        BroadcastSourceBridge.clearAll();
    }
}
*///?}

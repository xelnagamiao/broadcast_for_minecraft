//? if forge {
/*package cn.salasasa.broadcast.forge;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import cn.salasasa.broadcast.platform.BroadcastPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;

@Mod(BroadcastMod.MOD_ID)
public final class ForgeBroadcastMod {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    public static Consumer<BroadcastPayloads.OpenBindScreenPayload> clientOpenBindHandler = p -> {};
    public static Consumer<BroadcastPayloads.OpenCameraAdjustPayload> clientOpenCamAdjustHandler = p -> {};
    public static Consumer<BroadcastPayloads.PhotoAcceptedPayload> clientPhotoAcceptedHandler = p -> {};

    public ForgeBroadcastMod() {
        BroadcastPlatform.init(new BroadcastPlatform() {
            @Override
            public void sendToPlayer(ServerPlayer player, Object payload) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
            }

            @Override
            public CreativeModeTab.Builder creativeTabBuilder() {
                return CreativeModeTab.builder();
            }

            @Override
            public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(
                    BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
                return BlockEntityType.Builder.of(factory::apply, blocks).build(null);
            }
        });

        int id = 0;
        CHANNEL.registerMessage(id++, BroadcastPayloads.PhotoStartPayload.class,
                BroadcastPayloads.PhotoStartPayload::encode,
                BroadcastPayloads.PhotoStartPayload::decode,
                (msg, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer player = ctx.getSender();
                        if (player != null) BroadcastMod.handlePhotoStart(player, msg);
                    });
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, BroadcastPayloads.BindActionPayload.class,
                BroadcastPayloads.BindActionPayload::encode,
                BroadcastPayloads.BindActionPayload::decode,
                (msg, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer player = ctx.getSender();
                        if (player != null) BroadcastMod.handleBindAction(player, msg);
                    });
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, BroadcastPayloads.CameraAdjustPayload.class,
                BroadcastPayloads.CameraAdjustPayload::encode,
                BroadcastPayloads.CameraAdjustPayload::decode,
                (msg, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer player = ctx.getSender();
                        if (player != null) BroadcastMod.handleCameraAdjust(player, msg);
                    });
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, BroadcastPayloads.OpenBindScreenPayload.class,
                BroadcastPayloads.OpenBindScreenPayload::encode,
                BroadcastPayloads.OpenBindScreenPayload::decode,
                (msg, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> clientOpenBindHandler.accept(msg));
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, BroadcastPayloads.OpenCameraAdjustPayload.class,
                BroadcastPayloads.OpenCameraAdjustPayload::encode,
                BroadcastPayloads.OpenCameraAdjustPayload::decode,
                (msg, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> clientOpenCamAdjustHandler.accept(msg));
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, BroadcastPayloads.PhotoAcceptedPayload.class,
                BroadcastPayloads.PhotoAcceptedPayload::encode,
                BroadcastPayloads.PhotoAcceptedPayload::decode,
                (msg, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> clientPhotoAcceptedHandler.accept(msg));
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::onRegister);
        modBus.addListener(this::onCreativeTabContents);

        MinecraftForge.EVENT_BUS.addListener(this::onChunkLoad);
        MinecraftForge.EVENT_BUS.addListener(this::onChunkUnload);
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> BroadcastSourceBridge.clearAll());

        BroadcastMod.logInitialized();
    }

    private void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            BroadcastMod.registerBlocks((key, block) -> event.register(Registries.BLOCK, key, () -> block));
        } else if (event.getRegistryKey().equals(Registries.ITEM)) {
            BroadcastMod.registerItems((key, item) -> event.register(Registries.ITEM, key, () -> item));
        } else if (event.getRegistryKey().equals(Registries.BLOCK_ENTITY_TYPE)) {
            BroadcastMod.registerBlockEntities((key, be) -> event.register(Registries.BLOCK_ENTITY_TYPE, key, () -> be));
        } else if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
            BroadcastMod.registerCreativeTabs((key, tab) -> event.register(Registries.CREATIVE_MODE_TAB, key, () -> tab));
        }
    }

    private void onCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            BroadcastMod.fillFunctionalBlocksTab(event::accept);
        }
    }

    private void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel sl && event.getChunk() instanceof LevelChunk chunk) {
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                BroadcastSourceBridge.onBlockEntityLoad(be, sl);
            }
        }
    }

    private void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel sl && event.getChunk() instanceof LevelChunk chunk) {
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                BroadcastSourceBridge.onBlockEntityUnload(be, sl);
            }
        }
    }
}
*///?}

package cn.salasasa.broadcast;

import cn.salasasa.broadcast.block.BroadcastScreenBlock;
import cn.salasasa.broadcast.block.SecurityCameraBlock;
import cn.salasasa.broadcast.block.StandCameraBlock;
import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BroadcastMod implements ModInitializer {
    public static final String MOD_ID = "broadcast_for_minecraft";
    // Keep the saved item, block and block-entity IDs readable in 1.21.1.
    private static final String SAVE_NAMESPACE = "salasasa_broadcast";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static BroadcastScreenBlock BROADCAST_SCREEN_BLOCK;
    public static SecurityCameraBlock SECURITY_CAMERA_BLOCK;
    public static StandCameraBlock STAND_CAMERA_BLOCK;
    public static BlockEntityType<BroadcastScreenBlockEntity> BROADCAST_SCREEN_BE;
    public static BlockEntityType<BroadcastCameraBlockEntity> BROADCAST_CAMERA_BE;
    public static CreativeModeTab CREATIVE_TAB;

    @Override
    public void onInitialize() {
        ResourceLocation key = saveId("broadcast_screen");
        BROADCAST_SCREEN_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                key,
                new BroadcastScreenBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.COLOR_BLACK)
                        .strength(2.0f, 3.0f)
                        .sound(SoundType.GLASS)
                        .lightLevel(state -> 15)
                        .noOcclusion())
        );
        Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(BROADCAST_SCREEN_BLOCK, new Item.Properties()));

        ResourceLocation secKey = saveId("security_camera");
        SECURITY_CAMERA_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                secKey,
                new SecurityCameraBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL).strength(1.5f, 3.0f).sound(SoundType.METAL).noOcclusion())
        );
        Registry.register(BuiltInRegistries.ITEM, secKey, new BlockItem(SECURITY_CAMERA_BLOCK, new Item.Properties()));

        ResourceLocation standKey = saveId("stand_camera");
        STAND_CAMERA_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                standKey,
                new StandCameraBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL).strength(1.5f, 3.0f).sound(SoundType.METAL).noOcclusion())
        );
        Registry.register(BuiltInRegistries.ITEM, standKey, new BlockItem(STAND_CAMERA_BLOCK, new Item.Properties()));

        BROADCAST_SCREEN_BE = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                key,
                BlockEntityType.Builder.of(BroadcastScreenBlockEntity::new, BROADCAST_SCREEN_BLOCK).build(null)
        );
        BROADCAST_CAMERA_BE = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                saveId("broadcast_camera"),
                BlockEntityType.Builder.of(BroadcastCameraBlockEntity::new,
                        SECURITY_CAMERA_BLOCK, STAND_CAMERA_BLOCK).build(null)
        );

        CREATIVE_TAB = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                id("broadcast_tab"),
                FabricItemGroup.builder()
                        .title(Component.translatable("itemGroup.broadcast_for_minecraft.main"))
                        .icon(() -> new ItemStack(BROADCAST_SCREEN_BLOCK))
                        .displayItems((params, output) -> {
                            output.accept(BROADCAST_SCREEN_BLOCK);
                            output.accept(SECURITY_CAMERA_BLOCK);
                            output.accept(STAND_CAMERA_BLOCK);
                        })
                        .build()
        );
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(e -> {
            e.accept(BROADCAST_SCREEN_BLOCK);
            e.accept(SECURITY_CAMERA_BLOCK);
            e.accept(STAND_CAMERA_BLOCK);
        });

        // Track Mahjong, Shogi, Go, Xiangqi, Demo tables, and Cameras dynamically with zero hard dependencies!
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(BroadcastSourceBridge::onBlockEntityLoad);
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register(BroadcastSourceBridge::onBlockEntityUnload);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BroadcastSourceBridge.clearAll());

        PayloadTypeRegistry.playS2C().register(BroadcastPayloads.OpenBindScreenPayload.TYPE, BroadcastPayloads.OpenBindScreenPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcastPayloads.BindActionPayload.TYPE, BroadcastPayloads.BindActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastPayloads.OpenCameraAdjustPayload.TYPE, BroadcastPayloads.OpenCameraAdjustPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcastPayloads.CameraAdjustPayload.TYPE, BroadcastPayloads.CameraAdjustPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcastPayloads.PhotoStartPayload.TYPE, BroadcastPayloads.PhotoStartPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastPayloads.PhotoAcceptedPayload.TYPE, BroadcastPayloads.PhotoAcceptedPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.PhotoStartPayload.TYPE, (payload, context) -> {
            var player = context.player();
            var level = player.serverLevel();
            if (!level.isLoaded(payload.masterPos())
                    || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(payload.masterPos())) > 144
                    || !(level.getBlockEntity(payload.masterPos()) instanceof BroadcastScreenBlockEntity screen)
                    || !BroadcastScreenBlockEntity.computeCluster(level, payload.masterPos(),
                    screen.getBlockState().getValue(BroadcastScreenBlock.FACING)).isMaster()) return;
            long captureTick = screen.startPhoto(payload.delay());
            if (captureTick > 0)
                ServerPlayNetworking.send(player, new BroadcastPayloads.PhotoAcceptedPayload(payload.masterPos(), captureTick));
        });

        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.BindActionPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                var player = context.player();
                if (!(player.level() instanceof ServerLevel sl)) return;
                if (!(sl.getBlockEntity(payload.masterPos()) instanceof BroadcastScreenBlockEntity master)) return;
                switch (payload.action()) {
                    case "BIND" -> master.bindTarget(payload.targetDim(), payload.targetPos(), sl);
                    case "UNBIND" -> master.unbind();
                    case "TOGGLE_FOLLOW" -> master.toggleFollowBoardTurn();
                    case "TOGGLE_SPECTATORS" -> master.toggleShowSpectators();
                    case "REFRESH" -> {
                        String sourcesJson = BroadcastSourceBridge.listAllSourcesJson(sl.getServer(), payload.masterPos());
                        ServerPlayNetworking.send(player, new BroadcastPayloads.OpenBindScreenPayload(
                                payload.masterPos(), master.getBoundLabel(), sourcesJson));
                    }
                    default -> {}
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(BroadcastPayloads.CameraAdjustPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                var player = context.player();
                if (player.level().getBlockEntity(payload.camPos()) instanceof BroadcastCameraBlockEntity cam) {
                    cam.updateAngles(payload.yaw(), payload.pitch(), payload.fov(), payload.label());
                }
            });
        });

        LOGGER.info("Initialized {} (zero-hard-dependency broadcast display mod)", MOD_ID);
    }

    private static ResourceLocation saveId(String path) {
        return ResourceLocation.fromNamespaceAndPath(SAVE_NAMESPACE, path);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}

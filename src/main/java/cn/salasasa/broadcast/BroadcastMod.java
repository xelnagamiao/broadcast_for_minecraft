package cn.salasasa.broadcast;

import cn.salasasa.broadcast.block.BroadcastScreenBlock;
import cn.salasasa.broadcast.block.SecurityCameraBlock;
import cn.salasasa.broadcast.block.StandCameraBlock;
import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import cn.salasasa.broadcast.platform.BroadcastPlatform;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
//? if <26.4 {
import net.minecraft.world.level.block.SoundType;
//?} else {
/*import net.minecraft.world.level.block.sounds.BlockSoundSets;
*///?}
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class BroadcastMod {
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

    private BroadcastMod() {}

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registrar) {
        ResourceLocation screenKey = saveId("broadcast_screen");
        BROADCAST_SCREEN_BLOCK = new BroadcastScreenBlock(blockProps(screenKey)
                .mapColor(MapColor.COLOR_BLACK)
                .strength(2.0f, 3.0f)
                //? if >=26.4 {
                /*.sound(BlockSoundSets.GLASS)
                *///?} else {
                .sound(SoundType.GLASS)
                //?}
                .lightLevel(state -> 15)
                .noOcclusion());

        ResourceLocation secKey = saveId("security_camera");
        SECURITY_CAMERA_BLOCK = new SecurityCameraBlock(blockProps(secKey)
                .mapColor(MapColor.METAL)
                .strength(1.5f, 3.0f)
                //? if >=26.4 {
                /*.sound(BlockSoundSets.METAL)
                *///?} else {
                .sound(SoundType.METAL)
                //?}
                .noOcclusion());

        ResourceLocation standKey = saveId("stand_camera");
        STAND_CAMERA_BLOCK = new StandCameraBlock(blockProps(standKey)
                .mapColor(MapColor.METAL)
                .strength(1.5f, 3.0f)
                //? if >=26.4 {
                /*.sound(BlockSoundSets.METAL)
                *///?} else {
                .sound(SoundType.METAL)
                //?}
                .noOcclusion());

        registrar.accept(screenKey, BROADCAST_SCREEN_BLOCK);
        registrar.accept(secKey, SECURITY_CAMERA_BLOCK);
        registrar.accept(standKey, STAND_CAMERA_BLOCK);
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registrar) {
        registerBlockItem(registrar, saveId("broadcast_screen"), BROADCAST_SCREEN_BLOCK);
        registerBlockItem(registrar, saveId("security_camera"), SECURITY_CAMERA_BLOCK);
        registerBlockItem(registrar, saveId("stand_camera"), STAND_CAMERA_BLOCK);
    }

    private static void registerBlockItem(BiConsumer<ResourceLocation, Item> registrar, ResourceLocation key, Block block) {
        Item.Properties props = new Item.Properties();
        //? if >=1.21.2 {
        /*props = props.setId(ResourceKey.create(Registries.ITEM, key)).useBlockDescriptionPrefix();
        *///?}
        registrar.accept(key, new BlockItem(block, props));
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registrar) {
        var platform = BroadcastPlatform.get();
        BROADCAST_SCREEN_BE = platform.createBlockEntityType(BroadcastScreenBlockEntity::new, BROADCAST_SCREEN_BLOCK);
        BROADCAST_CAMERA_BE = platform.createBlockEntityType(BroadcastCameraBlockEntity::new,
                SECURITY_CAMERA_BLOCK, STAND_CAMERA_BLOCK);
        registrar.accept(saveId("broadcast_screen"), BROADCAST_SCREEN_BE);
        registrar.accept(saveId("broadcast_camera"), BROADCAST_CAMERA_BE);
    }

    public static void registerCreativeTabs(BiConsumer<ResourceLocation, CreativeModeTab> registrar) {
        CREATIVE_TAB = BroadcastPlatform.get().creativeTabBuilder()
                .title(Component.translatable("itemGroup.broadcast_for_minecraft.main"))
                .icon(() -> new ItemStack(BROADCAST_SCREEN_BLOCK))
                .displayItems((params, output) -> fillFunctionalBlocksTab(output::accept))
                .build();
        registrar.accept(id("broadcast_tab"), CREATIVE_TAB);
    }

    public static void fillFunctionalBlocksTab(Consumer<ItemLike> output) {
        output.accept(BROADCAST_SCREEN_BLOCK);
        output.accept(SECURITY_CAMERA_BLOCK);
        output.accept(STAND_CAMERA_BLOCK);
    }

    public static void handlePhotoStart(ServerPlayer player, BroadcastPayloads.PhotoStartPayload payload) {
        if (!(player.level() instanceof ServerLevel level)) return;
        if (!level.isLoaded(payload.masterPos())
                || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(payload.masterPos())) > 144
                || !(level.getBlockEntity(payload.masterPos()) instanceof BroadcastScreenBlockEntity screen)
                || !BroadcastScreenBlockEntity.computeCluster(level, payload.masterPos(),
                screen.getBlockState().getValue(BroadcastScreenBlock.FACING)).isMaster()) return;
        long captureTick = screen.startPhoto(payload.delay());
        if (captureTick > 0) {
            BroadcastPlatform.get().sendToPlayer(player, new BroadcastPayloads.PhotoAcceptedPayload(payload.masterPos(), captureTick));
        }
    }

    public static void handleBindAction(ServerPlayer player, BroadcastPayloads.BindActionPayload payload) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        if (!(sl.getBlockEntity(payload.masterPos()) instanceof BroadcastScreenBlockEntity master)) return;
        switch (payload.action()) {
            case "BIND" -> master.bindTarget(payload.targetDim(), payload.targetPos(), sl);
            case "UNBIND" -> master.unbind();
            case "TOGGLE_FOLLOW" -> master.toggleFollowBoardTurn();
            case "TOGGLE_SPECTATORS" -> master.toggleShowSpectators();
            case "REFRESH" -> {
                String sourcesJson = BroadcastSourceBridge.listAllSourcesJson(sl.getServer(), payload.masterPos());
                BroadcastPlatform.get().sendToPlayer(player, new BroadcastPayloads.OpenBindScreenPayload(
                        payload.masterPos(), master.getBoundLabel(), sourcesJson));
            }
            default -> {}
        }
    }

    public static void handleCameraAdjust(ServerPlayer player, BroadcastPayloads.CameraAdjustPayload payload) {
        if (player.level().getBlockEntity(payload.camPos()) instanceof BroadcastCameraBlockEntity cam) {
            cam.updateAngles(payload.yaw(), payload.pitch(), payload.fov(), payload.label());
        }
    }

    public static void logInitialized() {
        LOGGER.info("Initialized {} (zero-hard-dependency broadcast display mod)", MOD_ID);
    }

    private static BlockBehaviour.Properties blockProps(ResourceLocation key) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of();
        //? if >=1.21.2 {
        /*props = props.setId(ResourceKey.create(Registries.BLOCK, key));
        *///?}
        return props;
    }

    public static ResourceLocation saveId(String path) {
        return ResourceLocation.fromNamespaceAndPath(SAVE_NAMESPACE, path);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}

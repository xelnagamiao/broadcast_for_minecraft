package cn.salasasa.broadcast.block;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import cn.salasasa.broadcast.platform.BroadcastPlatform;
//? if >=1.20.5 && <26.3 {
import com.mojang.serialization.MapCodec;
//? }
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Wall-mounted self-illuminating connectable Broadcast Display block (转播方块).
 * Adjacent co-planar blocks with the same facing automatically merge into a single seamless large monitor!
 */
public class BroadcastScreenBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape SHAPE_SOUTH = Block.box(0, 0, 0, 16, 16, 2.5);
    private static final VoxelShape SHAPE_NORTH = Block.box(0, 0, 13.5, 16, 16, 16);
    private static final VoxelShape SHAPE_EAST = Block.box(0, 0, 0, 2.5, 16, 16);
    private static final VoxelShape SHAPE_WEST = Block.box(13.5, 0, 0, 16, 16, 16);

    public BroadcastScreenBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    //? if >=1.20.5 && <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        throw new UnsupportedOperationException("Codec not used for direct registration");
    }
    //? }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clickedFace = ctx.getClickedFace();
        if (clickedFace.getAxis().isHorizontal()) {
            return defaultBlockState().setValue(FACING, clickedFace);
        }
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case NORTH -> SHAPE_NORTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_SOUTH;
        };
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BroadcastScreenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return createTickerHelper(type, BroadcastMod.BROADCAST_SCREEN_BE, BroadcastScreenBlockEntity::serverTick);
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return handleUse(state, level, pos, player);
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        return handleUse(state, level, pos, player);
    }
    *///?}

    private InteractionResult handleUse(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

        // Forward right-click on ANY tile in the multi-block screen to its bottom-left master controller!
        BroadcastScreenBlockEntity.ClusterInfo cluster = BroadcastScreenBlockEntity.computeCluster(level, pos, state.getValue(FACING));
        if (!(level.getBlockEntity(cluster.masterPos()) instanceof BroadcastScreenBlockEntity master)) {
            return InteractionResult.PASS;
        }
        String sourcesJson = BroadcastSourceBridge.listAllSourcesJson(level.getServer(), cluster.masterPos());
        BroadcastPlatform.get().sendToPlayer(serverPlayer, new BroadcastPayloads.OpenBindScreenPayload(
                cluster.masterPos(), master.getBoundLabel(), sourcesJson
        ));
        return InteractionResult.CONSUME;
    }
}

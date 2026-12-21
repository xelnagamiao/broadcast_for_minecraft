package cn.salasasa.broadcast.block;

import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import cn.salasasa.broadcast.platform.BroadcastPlatform;
//? if >=1.20.5 && <26.3 {
import com.mojang.serialization.MapCodec;
//? }
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Wall / corner / angled-corner / ceiling mountable Wall Camera (壁挂式摄像机).
 * Automatically detects adjacent walls (inner/outer corners) and placement direction to lock
 * into an optimal angle, and also supports right-clicking to fine-tune angles!
 */
public class SecurityCameraBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    // Generous mount-aware selection shapes covering both wall/ceiling bracket and angled camera housing
    private static final VoxelShape SHAPE_SOUTH = Block.box(3, 4, 0, 13, 13, 13);
    private static final VoxelShape SHAPE_NORTH = Block.box(3, 4, 3, 13, 13, 16);
    private static final VoxelShape SHAPE_EAST  = Block.box(0, 4, 3, 13, 13, 13);
    private static final VoxelShape SHAPE_WEST  = Block.box(3, 4, 3, 16, 13, 13);
    private static final VoxelShape SHAPE_DOWN  = Block.box(3, 6, 3, 13, 16, 13);
    private static final VoxelShape SHAPE_UP    = Block.box(3, 0, 3, 13, 12, 13);

    public SecurityCameraBlock(Properties properties) {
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
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        if (!(level.getBlockEntity(pos) instanceof BroadcastCameraBlockEntity be)) return;

        Direction mountFace = state.getValue(FACING);
        // Detect solid walls around this block (for automatic 45-degree corner aiming!)
        double openX = 0, openZ = 0;
        int solidWalls = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos adj = pos.relative(d);
            //? if >=1.21.2 {
            /*boolean solid = level.getBlockState(adj).isSolidRender();*/
            //? } else {
            boolean solid = level.getBlockState(adj).isSolidRender(level, adj);
            //? }
            if (solid) {
                openX -= d.getStepX();
                openZ -= d.getStepZ();
                solidWalls++;
            }
        }

        float yaw;
        float pitch;
        if (solidWalls >= 2 && (Math.abs(openX) > 0.1 || Math.abs(openZ) > 0.1)) {
            // Inner corner (墙角/折角): aim cleanly along the 45-degree diagonal into the room!
            yaw = (float) (Math.toDegrees(Math.atan2(openZ, openX)) - 90.0);
            pitch = mountFace == Direction.DOWN ? 34f : 26f;
        } else if (mountFace.getAxis().isHorizontal()) {
            // Wall mount: snap player's aim in 22.5° steps facing outward from wall
            float wallYaw = mountFace.toYRot();
            if (placer != null) {
                float towardPlacer = BroadcastCameraBlockEntity.wrapYaw(placer.getYRot() + 180f);
                float diff = BroadcastCameraBlockEntity.wrapYaw(towardPlacer - wallYaw);
                float clamped = Math.max(-55f, Math.min(55f, diff));
                yaw = wallYaw + Math.round(clamped / 22.5f) * 22.5f;
            } else {
                yaw = wallYaw;
            }
            pitch = 24f;
        } else {
            // Ceiling or floor mount: snap to 22.5° increments facing toward the placer
            float base = placer != null ? BroadcastCameraBlockEntity.wrapYaw(placer.getYRot() + 180f) : 0f;
            yaw = Math.round(base / 22.5f) * 22.5f;
            pitch = mountFace == Direction.DOWN ? 36f : -12f;
        }
        be.configure(false, mountFace, yaw, pitch, 65f);
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return handleUse(level, pos, player);
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        return handleUse(level, pos, player);
    }
    *///?}

    private InteractionResult handleUse(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof BroadcastCameraBlockEntity be)) return InteractionResult.PASS;
        BroadcastPlatform.get().sendToPlayer(sp, new BroadcastPayloads.OpenCameraAdjustPayload(
                pos, be.getCamYaw(), be.getCamPitch(), be.getCamFov(), be.getLabel()
        ));
        return InteractionResult.CONSUME;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case NORTH -> SHAPE_NORTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            case DOWN -> SHAPE_DOWN;
            case UP -> SHAPE_UP;
            default -> SHAPE_SOUTH;
        };
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BroadcastCameraBlockEntity(pos, state);
    }
}

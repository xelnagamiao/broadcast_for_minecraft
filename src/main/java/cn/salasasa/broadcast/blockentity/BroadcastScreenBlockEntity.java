package cn.salasasa.broadcast.blockentity;

import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.block.BroadcastScreenBlock;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;*/
//? }
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;
import java.util.List;

/**
 * Block entity for the connectable wall-mounted Broadcast Display (转播方块).
 * Bottom-left block of a connected same-facing rectangle acts as master controller,
 * polling the bound Mahjong / Boardgame table purely on the local server and syncing compact snapshots.
 */
public class BroadcastScreenBlockEntity extends BlockEntity {
    public static final int MAX_WIDTH = 8;
    public static final int MAX_HEIGHT = 6;
    public static final List<Integer> PHOTO_DELAYS = List.of(5, 10, 15, 20, 30);

    public record ClusterInfo(BlockPos masterPos, int width, int height, boolean isMaster) {}

    private String boundDim = "";
    private BlockPos boundPos = BlockPos.ZERO;
    private boolean hasBinding = false;
    private String boundLabel = "";
    private boolean followBoardTurn = false;
    private boolean showSpectators = true;
    private String snapshotJson = "";
    private int tickCounter = 0;
    private long photoCaptureTick;

    public BroadcastScreenBlockEntity(BlockPos pos, BlockState state) {
        super(BroadcastMod.BROADCAST_SCREEN_BE, pos, state);
    }

    public boolean hasBinding() {
        return hasBinding;
    }

    public String getBoundDim() {
        return boundDim;
    }

    public BlockPos getBoundPos() {
        return boundPos;
    }

    public boolean isFollowBoardTurn() {
        return followBoardTurn;
    }

    public void toggleFollowBoardTurn() {
        this.followBoardTurn = !this.followBoardTurn;
        sync();
    }

    public boolean isShowSpectators() {
        return showSpectators;
    }

    public void toggleShowSpectators() {
        this.showSpectators = !this.showSpectators;
        sync();
    }

    public String getBoundLabel() {
        return hasBinding ? boundLabel : "";
    }

    public String getSnapshotJson() {
        return snapshotJson;
    }

    public long startPhoto(int seconds) {
        if (level == null || level.isClientSide() || !hasBinding || photoSeconds() > 0 || !PHOTO_DELAYS.contains(seconds))
            return 0;
        photoCaptureTick = level.getGameTime() + seconds * 20L;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        return photoCaptureTick;
    }

    public int photoSeconds() {
        return level == null ? 0 : (int) Math.max(0, (photoCaptureTick - level.getGameTime() + 19) / 20);
    }

    public void bindTarget(String dim, BlockPos targetPos, ServerLevel level) {
        this.photoCaptureTick = 0;
        this.boundDim = dim == null ? "" : dim;
        this.boundPos = targetPos.immutable();
        this.hasBinding = !this.boundDim.isEmpty();
        this.boundLabel = this.boundDim + " (" + targetPos.getX() + "," + targetPos.getY() + "," + targetPos.getZ() + ")";
        this.snapshotJson = this.hasBinding
                ? BroadcastSourceBridge.captureSnapshotJson(level.getServer(), this.boundDim, this.boundPos)
                : "";
        sync();
    }

    public void unbind() {
        this.photoCaptureTick = 0;
        this.boundDim = "";
        this.boundPos = BlockPos.ZERO;
        this.hasBinding = false;
        this.boundLabel = "";
        this.snapshotJson = "";
        sync();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BroadcastScreenBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || !be.hasBinding) return;
        be.tickCounter++;
        if (be.tickCounter % 3 != 0) return;

        ClusterInfo info = computeCluster(level, pos, state.getValue(BroadcastScreenBlock.FACING));
        if (!info.isMaster()) return;

        String fresh = BroadcastSourceBridge.captureSnapshotJson(sl.getServer(), be.boundDim, be.boundPos);
        if (!fresh.equals(be.snapshotJson)) {
            be.snapshotJson = fresh;
            be.sync();
        }
    }

    /** Horizontal "right" direction when looking at the front face of a wall-mounted screen. */
    public static Direction screenRight(Direction facing) {
        return facing.getCounterClockWise();
    }

    public static ClusterInfo computeCluster(Level level, BlockPos pos, Direction facing) {
        Direction right = screenRight(facing);
        return computeClusterWithPredicate(pos, right,
                p -> {
                    BlockState bs = level.getBlockState(p);
                    return bs.getBlock() instanceof BroadcastScreenBlock
                            && bs.getValue(BroadcastScreenBlock.FACING) == facing;
                });
    }

    /** Pure testable cluster-merging math (finds bottom-left master and maximal rectangular width x height). */
    public static ClusterInfo computeClusterWithPredicate(BlockPos pos, Direction right, Predicate<BlockPos> isSameScreen) {
        Direction left = right.getOpposite();
        BlockPos cur = pos;
        // Walk left and down as far as possible within connected screen plane
        for (int step = 0; step < MAX_WIDTH + MAX_HEIGHT; step++) {
            boolean moved = false;
            if (isSameScreen.test(cur.below())) {
                cur = cur.below();
                moved = true;
            }
            if (isSameScreen.test(cur.relative(left))) {
                cur = cur.relative(left);
                moved = true;
            }
            if (!moved) break;
        }
        BlockPos master = cur.immutable();
        int width = 1;
        while (width < MAX_WIDTH && isSameScreen.test(master.relative(right, width))) {
            width++;
        }
        int height = 1;
        while (height < MAX_HEIGHT) {
            boolean fullRow = true;
            for (int dx = 0; dx < width; dx++) {
                if (!isSameScreen.test(master.relative(right, dx).above(height))) {
                    fullRow = false;
                    break;
                }
            }
            if (!fullRow) break;
            height++;
        }
        return new ClusterInfo(master, width, height, master.equals(pos));
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    //? if >=1.21.6 {
    /*@Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("HasBinding", hasBinding);
        out.putBoolean("FollowBoardTurn", followBoardTurn);
        out.putBoolean("ShowSpectators", showSpectators);
        if (hasBinding) {
            out.putString("BoundDim", boundDim);
            out.putInt("BoundX", boundPos.getX());
            out.putInt("BoundY", boundPos.getY());
            out.putInt("BoundZ", boundPos.getZ());
            out.putString("BoundLabel", boundLabel);
        }
        if (!snapshotJson.isEmpty()) {
            out.putString("Snapshot", snapshotJson);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        hasBinding = in.getBooleanOr("HasBinding", false);
        followBoardTurn = in.getBooleanOr("FollowBoardTurn", false);
        showSpectators = in.getBooleanOr("ShowSpectators", true);
        if (hasBinding) {
            boundDim = in.getStringOr("BoundDim", "");
            boundPos = new BlockPos(in.getIntOr("BoundX", 0), in.getIntOr("BoundY", 0), in.getIntOr("BoundZ", 0));
            boundLabel = in.getStringOr("BoundLabel", "");
        } else {
            boundDim = "";
            boundPos = BlockPos.ZERO;
            boundLabel = "";
        }
        snapshotJson = in.getStringOr("Snapshot", "");
        photoCaptureTick = in.getLongOr("PhotoCaptureTick", 0L);
    }*/
    //? } else if >=1.20.5 {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeScreenData(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readScreenData(tag);
    }
    //? } else {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeScreenData(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readScreenData(tag);
    }
    *///? }

    //? if <1.21.6 {
    private void writeScreenData(CompoundTag tag) {
        tag.putBoolean("HasBinding", hasBinding);
        tag.putBoolean("FollowBoardTurn", followBoardTurn);
        tag.putBoolean("ShowSpectators", showSpectators);
        if (hasBinding) {
            tag.putString("BoundDim", boundDim);
            tag.putInt("BoundX", boundPos.getX());
            tag.putInt("BoundY", boundPos.getY());
            tag.putInt("BoundZ", boundPos.getZ());
            tag.putString("BoundLabel", boundLabel);
        }
        if (!snapshotJson.isEmpty()) {
            tag.putString("Snapshot", snapshotJson);
        }
    }

    private void readScreenData(CompoundTag tag) {
        hasBinding = tag.getBoolean("HasBinding");
        followBoardTurn = tag.getBoolean("FollowBoardTurn");
        showSpectators = !tag.contains("ShowSpectators") || tag.getBoolean("ShowSpectators");
        if (hasBinding) {
            boundDim = tag.getString("BoundDim");
            boundPos = new BlockPos(tag.getInt("BoundX"), tag.getInt("BoundY"), tag.getInt("BoundZ"));
            boundLabel = tag.getString("BoundLabel");
        } else {
            boundDim = "";
            boundPos = BlockPos.ZERO;
            boundLabel = "";
        }
        snapshotJson = tag.contains("Snapshot") ? tag.getString("Snapshot") : "";
        photoCaptureTick = tag.getLong("PhotoCaptureTick");
    }
    //?}

    //? if >=1.20.5 {
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        if (photoSeconds() > 0) tag.putLong("PhotoCaptureTick", photoCaptureTick);
        return tag;
    }
    //? } else {
    /*@Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        if (photoSeconds() > 0) tag.putLong("PhotoCaptureTick", photoCaptureTick);
        return tag;
    }
    *///? }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

package cn.salasasa.broadcast.blockentity;

import cn.salasasa.broadcast.BroadcastMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;*/
//? }
import org.jetbrains.annotations.Nullable;

/**
 * Shared block entity for both Security Camera (fixed wall/corner/ceiling angle)
 * and 2-meter Stand Camera (interactive right-click adjustable yaw/pitch/FOV).
 */
public class BroadcastCameraBlockEntity extends BlockEntity {
    private boolean standCamera = false;
    private Direction mountFace = Direction.SOUTH;
    private float camYaw = 0f;
    private float camPitch = 0f;
    private float camFov = 62f;
    private String label = "";

    public BroadcastCameraBlockEntity(BlockPos pos, BlockState state) {
        super(BroadcastMod.BROADCAST_CAMERA_BE, pos, state);
        this.standCamera = state.is(BroadcastMod.STAND_CAMERA_BLOCK);
    }

    public boolean isStandCamera() {
        return standCamera;
    }

    public Direction getMountFace() {
        return mountFace;
    }

    public float getCamYaw() {
        return camYaw;
    }

    public float getCamPitch() {
        return camPitch;
    }

    public float getCamFov() {
        return camFov;
    }

    public String getLabel() {
        return label;
    }

    public void configure(boolean stand, Direction mountFace, float yaw, float pitch, float fov) {
        this.standCamera = stand;
        this.mountFace = mountFace == null ? Direction.SOUTH : mountFace;
        this.camYaw = wrapYaw(yaw);
        this.camPitch = clampPitch(pitch);
        this.camFov = Math.max(28f, Math.min(95f, fov));
        sync();
    }

    public void updateAngles(float yaw, float pitch, float fov, String newLabel) {
        this.camYaw = wrapYaw(yaw);
        this.camPitch = clampPitch(pitch);
        this.camFov = Math.max(28f, Math.min(95f, fov));
        if (newLabel != null) {
            this.label = newLabel.length() > 24 ? newLabel.substring(0, 24) : newLabel;
        }
        sync();
    }

    public static float wrapYaw(float yaw) {
        float y = ((yaw + 180f) % 360f + 360f) % 360f - 180f;
        return y;
    }

    public static float clampPitch(float pitch) {
        return Math.max(-75f, Math.min(75f, pitch));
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
        out.putBoolean("Stand", standCamera);
        out.putString("Mount", mountFace.getName());
        out.putFloat("Yaw", camYaw);
        out.putFloat("Pitch", camPitch);
        out.putFloat("Fov", camFov);
        if (!label.isEmpty()) out.putString("Label", label);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        standCamera = in.getBooleanOr("Stand", false);
        Direction parsed = Direction.byName(in.getStringOr("Mount", "south"));
        mountFace = parsed != null ? parsed : Direction.SOUTH;
        camYaw = in.getFloatOr("Yaw", 0f);
        camPitch = in.getFloatOr("Pitch", 0f);
        camFov = in.getFloatOr("Fov", 62f);
        label = in.getStringOr("Label", "");
    }*/
    //? } else if >=1.20.5 {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeCameraData(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readCameraData(tag);
    }
    //? } else {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeCameraData(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readCameraData(tag);
    }
    *///? }

    //? if <1.21.6 {
    private void writeCameraData(CompoundTag tag) {
        tag.putBoolean("Stand", standCamera);
        tag.putString("Mount", mountFace.getName());
        tag.putFloat("Yaw", camYaw);
        tag.putFloat("Pitch", camPitch);
        tag.putFloat("Fov", camFov);
        if (!label.isEmpty()) tag.putString("Label", label);
    }

    private void readCameraData(CompoundTag tag) {
        standCamera = tag.getBoolean("Stand");
        Direction parsed = Direction.byName(tag.getString("Mount"));
        mountFace = parsed != null ? parsed : Direction.SOUTH;
        camYaw = tag.getFloat("Yaw");
        camPitch = tag.getFloat("Pitch");
        camFov = tag.contains("Fov") ? tag.getFloat("Fov") : 62f;
        label = tag.contains("Label") ? tag.getString("Label") : "";
    }
    //?}

    //? if >=1.20.5 {
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    //? } else {
    /*@Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
    *///? }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

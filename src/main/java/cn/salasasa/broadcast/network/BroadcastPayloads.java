package cn.salasasa.broadcast.network;

import cn.salasasa.broadcast.BroadcastMod;
import net.minecraft.core.BlockPos;
//? if >=1.20.5 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.network.FriendlyByteBuf;
*///?}
import net.minecraft.resources.ResourceLocation;

public final class BroadcastPayloads {
    //? if >=1.20.5 {
    public record PhotoStartPayload(BlockPos masterPos, int delay) implements CustomPacketPayload {
        public static final Type<PhotoStartPayload> TYPE = new Type<>(BroadcastMod.id("photo_start"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PhotoStartPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, PhotoStartPayload::masterPos,
                ByteBufCodecs.VAR_INT, PhotoStartPayload::delay,
                PhotoStartPayload::new);

        @Override
        public Type<PhotoStartPayload> type() { return TYPE; }
    }

    public record PhotoAcceptedPayload(BlockPos masterPos, long captureTick) implements CustomPacketPayload {
        public static final Type<PhotoAcceptedPayload> TYPE = new Type<>(BroadcastMod.id("photo_accepted"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PhotoAcceptedPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, PhotoAcceptedPayload::masterPos,
                ByteBufCodecs.VAR_LONG, PhotoAcceptedPayload::captureTick,
                PhotoAcceptedPayload::new);

        @Override
        public Type<PhotoAcceptedPayload> type() { return TYPE; }
    }

    public record OpenBindScreenPayload(BlockPos masterPos, String boundLabel, String sourcesJson) implements CustomPacketPayload {
        public static final Type<OpenBindScreenPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "open_bind_screen"));

        public static final StreamCodec<RegistryFriendlyByteBuf, OpenBindScreenPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, OpenBindScreenPayload::masterPos,
                ByteBufCodecs.STRING_UTF8, OpenBindScreenPayload::boundLabel,
                ByteBufCodecs.STRING_UTF8, OpenBindScreenPayload::sourcesJson,
                OpenBindScreenPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BindActionPayload(BlockPos masterPos, String action, String targetDim, BlockPos targetPos) implements CustomPacketPayload {
        public static final Type<BindActionPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "bind_action"));

        public static final StreamCodec<RegistryFriendlyByteBuf, BindActionPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, BindActionPayload::masterPos,
                ByteBufCodecs.STRING_UTF8, BindActionPayload::action,
                ByteBufCodecs.STRING_UTF8, BindActionPayload::targetDim,
                BlockPos.STREAM_CODEC, BindActionPayload::targetPos,
                BindActionPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenCameraAdjustPayload(BlockPos camPos, float yaw, float pitch, float fov, String label) implements CustomPacketPayload {
        public static final Type<OpenCameraAdjustPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "open_camera_adjust"));

        public static final StreamCodec<RegistryFriendlyByteBuf, OpenCameraAdjustPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, OpenCameraAdjustPayload::camPos,
                ByteBufCodecs.FLOAT, OpenCameraAdjustPayload::yaw,
                ByteBufCodecs.FLOAT, OpenCameraAdjustPayload::pitch,
                ByteBufCodecs.FLOAT, OpenCameraAdjustPayload::fov,
                ByteBufCodecs.STRING_UTF8, OpenCameraAdjustPayload::label,
                OpenCameraAdjustPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record CameraAdjustPayload(BlockPos camPos, float yaw, float pitch, float fov, String label) implements CustomPacketPayload {
        public static final Type<CameraAdjustPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "camera_adjust"));

        public static final StreamCodec<RegistryFriendlyByteBuf, CameraAdjustPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, CameraAdjustPayload::camPos,
                ByteBufCodecs.FLOAT, CameraAdjustPayload::yaw,
                ByteBufCodecs.FLOAT, CameraAdjustPayload::pitch,
                ByteBufCodecs.FLOAT, CameraAdjustPayload::fov,
                ByteBufCodecs.STRING_UTF8, CameraAdjustPayload::label,
                CameraAdjustPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
    //?} else {
    /*public record PhotoStartPayload(BlockPos masterPos, int delay) {
        public static final ResourceLocation ID = BroadcastMod.id("photo_start");

        public static void encode(PhotoStartPayload p, FriendlyByteBuf buf) {
            buf.writeBlockPos(p.masterPos);
            buf.writeVarInt(p.delay);
        }

        public static PhotoStartPayload decode(FriendlyByteBuf buf) {
            return new PhotoStartPayload(buf.readBlockPos(), buf.readVarInt());
        }
    }

    public record PhotoAcceptedPayload(BlockPos masterPos, long captureTick) {
        public static final ResourceLocation ID = BroadcastMod.id("photo_accepted");

        public static void encode(PhotoAcceptedPayload p, FriendlyByteBuf buf) {
            buf.writeBlockPos(p.masterPos);
            buf.writeVarLong(p.captureTick);
        }

        public static PhotoAcceptedPayload decode(FriendlyByteBuf buf) {
            return new PhotoAcceptedPayload(buf.readBlockPos(), buf.readVarLong());
        }
    }

    public record OpenBindScreenPayload(BlockPos masterPos, String boundLabel, String sourcesJson) {
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "open_bind_screen");

        public static void encode(OpenBindScreenPayload p, FriendlyByteBuf buf) {
            buf.writeBlockPos(p.masterPos);
            buf.writeUtf(p.boundLabel == null ? "" : p.boundLabel, 32767);
            buf.writeUtf(p.sourcesJson == null ? "" : p.sourcesJson, 262144);
        }

        public static OpenBindScreenPayload decode(FriendlyByteBuf buf) {
            return new OpenBindScreenPayload(buf.readBlockPos(), buf.readUtf(32767), buf.readUtf(262144));
        }
    }

    public record BindActionPayload(BlockPos masterPos, String action, String targetDim, BlockPos targetPos) {
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "bind_action");

        public static void encode(BindActionPayload p, FriendlyByteBuf buf) {
            buf.writeBlockPos(p.masterPos);
            buf.writeUtf(p.action == null ? "" : p.action, 64);
            buf.writeUtf(p.targetDim == null ? "" : p.targetDim, 256);
            buf.writeBlockPos(p.targetPos);
        }

        public static BindActionPayload decode(FriendlyByteBuf buf) {
            return new BindActionPayload(buf.readBlockPos(), buf.readUtf(64), buf.readUtf(256), buf.readBlockPos());
        }
    }

    public record OpenCameraAdjustPayload(BlockPos camPos, float yaw, float pitch, float fov, String label) {
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "open_camera_adjust");

        public static void encode(OpenCameraAdjustPayload p, FriendlyByteBuf buf) {
            buf.writeBlockPos(p.camPos);
            buf.writeFloat(p.yaw);
            buf.writeFloat(p.pitch);
            buf.writeFloat(p.fov);
            buf.writeUtf(p.label == null ? "" : p.label, 256);
        }

        public static OpenCameraAdjustPayload decode(FriendlyByteBuf buf) {
            return new OpenCameraAdjustPayload(buf.readBlockPos(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readUtf(256));
        }
    }

    public record CameraAdjustPayload(BlockPos camPos, float yaw, float pitch, float fov, String label) {
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(BroadcastMod.MOD_ID, "camera_adjust");

        public static void encode(CameraAdjustPayload p, FriendlyByteBuf buf) {
            buf.writeBlockPos(p.camPos);
            buf.writeFloat(p.yaw);
            buf.writeFloat(p.pitch);
            buf.writeFloat(p.fov);
            buf.writeUtf(p.label == null ? "" : p.label, 256);
        }

        public static CameraAdjustPayload decode(FriendlyByteBuf buf) {
            return new CameraAdjustPayload(buf.readBlockPos(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readUtf(256));
        }
    }
    *///?}
}

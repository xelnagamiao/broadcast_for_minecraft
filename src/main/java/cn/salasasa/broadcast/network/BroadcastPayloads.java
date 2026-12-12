package cn.salasasa.broadcast.network;

import cn.salasasa.broadcast.BroadcastMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class BroadcastPayloads {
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
}

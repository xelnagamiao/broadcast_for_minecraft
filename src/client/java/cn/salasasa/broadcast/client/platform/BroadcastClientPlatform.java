package cn.salasasa.broadcast.client.platform;

//? if <1.21.4 {
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
//?}
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Objects;

public interface BroadcastClientPlatform {
    void sendToServer(CustomPacketPayload payload);

    boolean canSendToServer(CustomPacketPayload.Type<?> type);

    //? if <1.21.4 {
    BakedModel getHeldModel(ModelManager manager, ResourceLocation modelId);
    //?}

    final class Holder {
        private static BroadcastClientPlatform instance;
        private Holder() {}
    }

    static void init(BroadcastClientPlatform platform) {
        Holder.instance = Objects.requireNonNull(platform, "platform");
    }

    static BroadcastClientPlatform get() {
        return Objects.requireNonNull(Holder.instance, "BroadcastClientPlatform has not been initialized");
    }
}

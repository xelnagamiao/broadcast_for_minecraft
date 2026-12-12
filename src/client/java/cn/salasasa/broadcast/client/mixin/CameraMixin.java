package cn.salasasa.broadcast.client.mixin;

import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);

    @Inject(method = "setup", at = @At("TAIL"))
    private void salasasa$useBroadcastLens(BlockGetter level, Entity entity, boolean thirdPerson,
                                           boolean mirrored, float partialTick, CallbackInfo ci) {
        if (BroadcastCameraManager.isVirtualCamera(entity)) setPosition(entity.position());
    }
}

package cn.salasasa.broadcast.client.mixin;

import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
//? if <1.21.11 {
import net.minecraft.world.level.BlockGetter;
//?} else if <26.1 {
/*import net.minecraft.world.level.Level;
*///?}
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=26.1 {
/*import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);

    //? if >=26.1 {
    /*@Shadow private Entity entity;

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void salasasa$useBroadcastLens(float partialTick, CallbackInfo ci) {
        if (BroadcastCameraManager.isVirtualCamera(this.entity)) setPosition(this.entity.position());
    }

    @Inject(method = "calculateFov", at = @At("HEAD"), cancellable = true)
    private void salasasa$overrideBroadcastFov(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (BroadcastCameraManager.isRenderingCamera()) {
            cir.setReturnValue((float) BroadcastCameraManager.getActiveFov());
        }
    }

    @ModifyVariable(method = "setupPerspective", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float salasasa$overrideBroadcastWidth(float width) {
        return BroadcastCameraManager.isRenderingCamera() ? (float) BroadcastCameraManager.getActiveAspect() : width;
    }

    @ModifyVariable(method = "setupPerspective", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private float salasasa$overrideBroadcastHeight(float height) {
        return BroadcastCameraManager.isRenderingCamera() ? 1.0f : height;
    }
    *///?} else if >=1.21.11 {
    /*@Inject(method = "setup", at = @At("TAIL"))
    private void salasasa$useBroadcastLens(Level level, Entity entity, boolean thirdPerson,
                                           boolean mirrored, float partialTick, CallbackInfo ci) {
        if (BroadcastCameraManager.isVirtualCamera(entity)) setPosition(entity.position());
    }
    *///?} else {
    @Inject(method = "setup", at = @At("TAIL"))
    private void salasasa$useBroadcastLens(BlockGetter level, Entity entity, boolean thirdPerson,
                                           boolean mirrored, float partialTick, CallbackInfo ci) {
        if (BroadcastCameraManager.isVirtualCamera(entity)) setPosition(entity.position());
    }
    //?}
}

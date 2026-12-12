package cn.salasasa.broadcast.client.mixin;

import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    private boolean renderHand;
    @Shadow @Final @Mutable private Camera mainCamera;
    @org.spongepowered.asm.mixin.Unique private final Camera salasasa$lensCamera = new Camera();

    @Shadow
    public abstract float getDepthFar();

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void salasasa$renderBroadcastCameras(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (BroadcastCameraManager.isRenderingCamera()) return;
        boolean oldHand = this.renderHand;
        Camera playerCamera = mainCamera;
        try {
            mainCamera = salasasa$lensCamera;
            BroadcastCameraManager.renderVisibleScreens((GameRenderer) (Object) this, playerCamera, deltaTracker,
                    v -> this.renderHand = v);
        } finally {
            mainCamera = playerCamera;
            this.renderHand = oldHand;
        }
    }

    @Inject(method = "getFov", at = @At("HEAD"), cancellable = true)
    private void salasasa$overrideBroadcastFov(Camera camera, float partialTick, boolean useFovSetting,
                                               CallbackInfoReturnable<Double> cir) {
        if (BroadcastCameraManager.isRenderingCamera()) {
            cir.setReturnValue(BroadcastCameraManager.getActiveFov());
        }
    }

    @Inject(method = "getProjectionMatrix", at = @At("HEAD"), cancellable = true)
    private void salasasa$overrideBroadcastProjection(double fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (BroadcastCameraManager.isRenderingCamera()) {
            Matrix4f proj = new Matrix4f().perspective(
                    (float) Math.toRadians(fov),
                    (float) BroadcastCameraManager.getActiveAspect(),
                    0.05f,
                    this.getDepthFar()
            );
            cir.setReturnValue(proj);
        }
    }
}

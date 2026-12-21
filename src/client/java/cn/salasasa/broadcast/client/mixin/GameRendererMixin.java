package cn.salasasa.broadcast.client.mixin;

import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
//? if >=1.21.5 {
/*import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.renderer.GlobalSettingsUniform;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
//? if >=1.21 {
import net.minecraft.client.DeltaTracker;
//?}
import net.minecraft.client.renderer.GameRenderer;
//? if <26.1 {
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    //? if <1.21.5 {
    @Shadow
    private boolean renderHand;
    //?}
    //? if >=26.2 {
    /*@Shadow @Final @Mutable private RenderTarget mainRenderTarget;
    *///?}
    //? if >=1.21.5 {
    /*@Shadow @Final private GlobalSettingsUniform globalSettingsUniform;
    *///?}
    @Shadow @Final @Mutable private Camera mainCamera;
    @Unique private final Camera salasasa$lensCamera = new Camera();

    //? if >=26.3 {
    /*@Unique
    private void salasasa$syncGlobalUniform(Camera cam, RenderTarget target, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        double glint = mc.options.glintStrength().get();
        long gameTime = mc.level == null ? 0L : mc.level.getGameTime();
        int blur = mc.options.getMenuBackgroundBlurriness();
        boolean rgss = mc.options.textureFiltering().get() == TextureFilteringMethod.RGSS;
        float partial = deltaTracker == null ? 0f : deltaTracker.getGameTimeDeltaPartialTick(false);
        this.globalSettingsUniform.update(target.width, target.height, glint, gameTime, partial, blur, cam.position(), rgss);
    }
    *///?} else if >=26.1 {
    /*@Unique
    private void salasasa$syncGlobalUniform(Camera cam, RenderTarget target, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        double glint = mc.options.glintStrength().get();
        long gameTime = mc.level == null ? 0L : mc.level.getGameTime();
        int blur = mc.options.getMenuBackgroundBlurriness();
        boolean rgss = mc.options.textureFiltering().get() == TextureFilteringMethod.RGSS;
        this.globalSettingsUniform.update(target.width, target.height, glint, gameTime, deltaTracker, blur, cam.position(), rgss);
    }
    *///?} else if >=1.21.5 {
    /*@Unique
    private void salasasa$syncGlobalUniform(Camera cam, RenderTarget target, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        double glint = mc.options.glintStrength().get();
        long gameTime = mc.level == null ? 0L : mc.level.getGameTime();
        int blur = mc.options.getMenuBackgroundBlurriness();
        boolean rgss = mc.options.textureFiltering().get() == TextureFilteringMethod.RGSS;
        this.globalSettingsUniform.update(target.width, target.height, glint, gameTime, deltaTracker, blur, cam, rgss);
    }
    *///?}

    //? if <26.1 {
    @Shadow
    public abstract float getDepthFar();
    //?}

    //? if >=26.3 {
    /*@Inject(method = "extract", at = @At("HEAD"))
    private void salasasa$renderBroadcastCameras(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (!renderLevel || BroadcastCameraManager.isRenderingCamera()) return;
        Camera playerCamera = mainCamera;
        try {
            mainCamera = salasasa$lensCamera;
            BroadcastCameraManager.renderVisibleScreens((GameRenderer) (Object) this, playerCamera, deltaTracker,
                    v -> {}, target -> this.mainRenderTarget = target,
                    (cam, target) -> salasasa$syncGlobalUniform(cam, target, deltaTracker));
        } finally {
            mainCamera = playerCamera;
        }
    }
    *///?} else if >=26.2 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"))
    private void salasasa$renderBroadcastCameras(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (BroadcastCameraManager.isRenderingCamera()) return;
        Camera playerCamera = mainCamera;
        try {
            mainCamera = salasasa$lensCamera;
            BroadcastCameraManager.renderVisibleScreens((GameRenderer) (Object) this, playerCamera, deltaTracker,
                    v -> {}, target -> this.mainRenderTarget = target,
                    (cam, target) -> salasasa$syncGlobalUniform(cam, target, deltaTracker));
        } finally {
            mainCamera = playerCamera;
        }
    }
    *///?} else if >=1.21.5 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"))
    private void salasasa$renderBroadcastCameras(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (BroadcastCameraManager.isRenderingCamera()) return;
        Camera playerCamera = mainCamera;
        Minecraft mc = Minecraft.getInstance();
        try {
            mainCamera = salasasa$lensCamera;
            BroadcastCameraManager.renderVisibleScreens((GameRenderer) (Object) this, playerCamera, deltaTracker,
                    v -> {}, target -> ((MinecraftAccessor) mc).salasasa$setMainRenderTarget(target),
                    (cam, target) -> salasasa$syncGlobalUniform(cam, target, deltaTracker));
        } finally {
            mainCamera = playerCamera;
        }
    }
    *///?} else if >=1.21 {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void salasasa$renderBroadcastCameras(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (BroadcastCameraManager.isRenderingCamera()) return;
        boolean oldHand = this.renderHand;
        Camera playerCamera = mainCamera;
        Minecraft mc = Minecraft.getInstance();
        try {
            mainCamera = salasasa$lensCamera;
            BroadcastCameraManager.renderVisibleScreens((GameRenderer) (Object) this, playerCamera, deltaTracker,
                    v -> this.renderHand = v,
                    target -> ((MinecraftAccessor) mc).salasasa$setMainRenderTarget(target),
                    (cam, target) -> {});
        } finally {
            mainCamera = playerCamera;
            this.renderHand = oldHand;
        }
    }
    //?} else {
    /*@Inject(method = "renderLevel", at = @At("HEAD"))
    private void salasasa$renderBroadcastCameras(float partialTick, long finishTimeNano, com.mojang.blaze3d.vertex.PoseStack poseStack, CallbackInfo ci) {
        if (BroadcastCameraManager.isRenderingCamera()) return;
        boolean oldHand = this.renderHand;
        Camera playerCamera = mainCamera;
        Minecraft mc = Minecraft.getInstance();
        try {
            mainCamera = salasasa$lensCamera;
            BroadcastCameraManager.renderVisibleScreens((GameRenderer) (Object) this, playerCamera, partialTick,
                    v -> this.renderHand = v,
                    target -> ((MinecraftAccessor) mc).salasasa$setMainRenderTarget(target),
                    (cam, target) -> {});
        } finally {
            mainCamera = playerCamera;
            this.renderHand = oldHand;
        }
    }
    *///?}

    //? if >=1.21.5 {
    /*@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void salasasa$skipHandInBroadcast(CallbackInfo ci) {
        if (BroadcastCameraManager.isRenderingCamera()) {
            ci.cancel();
        }
    }
    *///?}

    //? if <26.1 && >=1.21.2 {
    /*@Inject(method = "getFov", at = @At("HEAD"), cancellable = true)
    private void salasasa$overrideBroadcastFov(Camera camera, float partialTick, boolean useFovSetting,
                                               CallbackInfoReturnable<Float> cir) {
        if (BroadcastCameraManager.isRenderingCamera()) {
            cir.setReturnValue((float) BroadcastCameraManager.getActiveFov());
        }
    }

    @Inject(method = "getProjectionMatrix", at = @At("HEAD"), cancellable = true)
    private void salasasa$overrideBroadcastProjection(float fov, CallbackInfoReturnable<Matrix4f> cir) {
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
    *///?} else if <1.21.2 {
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
    //?}
}

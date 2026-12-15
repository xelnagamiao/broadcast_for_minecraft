package cn.salasasa.broadcast.client.mixin;

import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * When "关闭围观群众" (showSpectators == false) is active on a broadcast screen,
 * hides unseated bystander players & wandering mobs during the off-screen camera pass
 * while keeping seated players (riding a seat entity) and seat entities themselves visible!
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    //? if >=26.3 {
    /*@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void salasasa$filterBystanders(E entity, Frustum frustum,
                                                             double camX, double camY, double camZ, float partialTick,
                                                             CallbackInfoReturnable<Boolean> cir) {
        if (BroadcastCameraManager.isRenderingCamera() && !BroadcastCameraManager.isShowSpectators()) {
            if (entity instanceof LivingEntity && !entity.isPassenger()) {
                cir.setReturnValue(false);
            }
        }
    }
    *///?} else {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void salasasa$filterBystanders(E entity, Frustum frustum,
                                                             double camX, double camY, double camZ,
                                                             CallbackInfoReturnable<Boolean> cir) {
        if (BroadcastCameraManager.isRenderingCamera() && !BroadcastCameraManager.isShowSpectators()) {
            if (entity instanceof LivingEntity && !entity.isPassenger()) {
                cir.setReturnValue(false);
            }
        }
    }
    //?}
}

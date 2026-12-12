package cn.salasasa.broadcast.client.mixin;

import cn.salasasa.broadcast.client.camera.BroadcastCameraManager;
import cn.salasasa.broadcast.client.render.BroadcastSky;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.LevelHeightAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.joml.Matrix4f;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"))
    private void salasasa$drawLensSky(VertexBuffer buffer, Matrix4f view, Matrix4f projection, ShaderInstance shader) {
        if (BroadcastCameraManager.isRenderingCamera()) {
            VertexBuffer.unbind();
            BroadcastSky.draw(view, projection);
        } else {
            buffer.drawWithShader(view, projection, shader);
        }
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;getHorizonHeight(Lnet/minecraft/world/level/LevelHeightAccessor;)D"))
    private double salasasa$hideVoidDiscInBroadcast(ClientLevel.ClientLevelData data, LevelHeightAccessor level) {
        // Keep the lens view continuous at low altitudes. The player-relative void disc is not part of its feed.
        return BroadcastCameraManager.isRenderingCamera() ? Double.NEGATIVE_INFINITY : data.getHorizonHeight(level);
    }
}

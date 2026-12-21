package cn.salasasa.broadcast.client.render;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.11 {
/*import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
*///?} else {
import net.minecraft.client.renderer.RenderType;
//?}
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RenderCompat {
    public static final int FULL_BRIGHT = 0x00F000F0;

    private RenderCompat() {}

    public static void v(VertexConsumer vc, Matrix4f mat, float x, float y, float z,
                         float u, float vv, int overlay, int light, float nx, float ny, float nz) {
        v(vc, mat, x, y, z, 255, 255, 255, 255, u, vv, overlay, light, nx, ny, nz);
    }

    public static void v(VertexConsumer vc, Matrix4f mat, float x, float y, float z,
                         int r, int g, int b, int a, float u, float vv,
                         int overlay, int light, float nx, float ny, float nz) {
        //? if >=1.21 {
        vc.addVertex(mat, x, y, z).setColor(r, g, b, a).setUv(u, vv)
                .setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
        //?} else {
        /*vc.vertex(mat, x, y, z).color(r, g, b, a).uv(u, vv)
                .overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        *///?}
    }

    public static RenderType entitySolid(ResourceLocation tex) {
        //? if >=1.21.11 {
        /*return RenderTypes.entitySolid(tex);
        *///?} else {
        return RenderType.entitySolid(tex);
        //?}
    }

    public static RenderType entityCutoutNoCull(ResourceLocation tex) {
        //? if >=26.1 {
        /*return RenderTypes.entityCutout(tex);
        *///?} else if >=1.21.11 {
        /*return RenderTypes.entityCutoutNoCull(tex);
        *///?} else {
        return RenderType.entityCutoutNoCull(tex);
        //?}
    }

    public static RenderType entityTranslucent(ResourceLocation tex) {
        //? if >=1.21.11 {
        /*return RenderTypes.entityTranslucent(tex);
        *///?} else {
        return RenderType.entityTranslucent(tex);
        //?}
    }

    public static Vec3 camPos(Camera cam) {
        //? if >=1.21.11 {
        /*return cam.position();
        *///?} else {
        return cam.getPosition();
        //?}
    }

    public static Vector3f camLook(Camera cam) {
        //? if >=1.21.11 {
        /*return new Vector3f(cam.forwardVector());
        *///?} else {
        return cam.getLookVector();
        //?}
    }

    public static Screen getScreen(Minecraft mc) {
        //? if >=26.2 {
        /*return mc.gui.screen();
        *///?} else {
        return mc.screen;
        //?}
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        //? if >=26.2 {
        /*mc.gui.setScreen(screen);
        *///?} else {
        mc.setScreen(screen);
        //?}
    }

    public static boolean isHudHidden(Minecraft mc) {
        //? if >=26.2 {
        /*return mc.gui.hud.isHidden();
        *///?} else {
        return mc.options.hideGui;
        //?}
    }

    public static void setHudHidden(Minecraft mc, boolean hidden) {
        //? if >=26.2 {
        /*if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle();
        *///?} else {
        mc.options.hideGui = hidden;
        //?}
    }
}

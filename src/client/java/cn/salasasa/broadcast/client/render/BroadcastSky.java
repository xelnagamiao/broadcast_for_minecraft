//? if <1.21.5 {
package cn.salasasa.broadcast.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

// A continuous background behind distant terrain, including the lower half of a camera's view.
public final class BroadcastSky {
    private static final int LONGITUDES = 32, LATITUDES = 48;
    private static final float[][] POINTS = makePoints();

    private BroadcastSky() {}

    public static void draw(Matrix4f view, Matrix4f projection) {
        float[] sky = RenderSystem.getShaderColor().clone();
        float[] fog = RenderSystem.getShaderFogColor();
        var shader = GameRenderer.getPositionColorShader();
        if (shader == null) return;
        var skyView = new Matrix4f(view).scale(Minecraft.getInstance().gameRenderer.getDepthFar() * 0.9f);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        //? if >=1.21 {
        var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        //?} else {
        /*var mesh = Tesselator.getInstance().getBuilder();
        mesh.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        *///?}
        for (int y = 0; y < LATITUDES; y++) {
            for (int x = 0; x < LONGITUDES; x++) {
                vertex(mesh, skyView, x, y, sky, fog);
                vertex(mesh, skyView, x, y + 1, sky, fog);
                vertex(mesh, skyView, x + 1, y + 1, sky, fog);
                vertex(mesh, skyView, x + 1, y, sky, fog);
            }
        }
        var buffer = DefaultVertexFormat.POSITION_COLOR.getImmediateDrawVertexBuffer();
        buffer.bind();
        try {
            //? if >=1.21 {
            buffer.upload(mesh.buildOrThrow());
            //?} else {
            /*buffer.upload(mesh.end());
            *///?}
            buffer.drawWithShader(new Matrix4f(), projection, shader);
        } finally {
            VertexBuffer.unbind();
            RenderSystem.setShaderColor(sky[0], sky[1], sky[2], sky[3]);
        }
    }

    private static void vertex(BufferBuilder mesh, Matrix4f view, int x, int y, float[] sky, float[] fog) {
        float[] point = POINTS[y * (LONGITUDES + 1) + x];
        float t = Mth.clamp(point[1] / 0.28f, 0, 1);
        t *= t * (3 - 2 * t);
        //? if >=1.21 {
        mesh.addVertex(view, point[0], point[1], point[2])
                .setColor(Math.round(Mth.lerp(t, fog[0], sky[0]) * 255),
                        Math.round(Mth.lerp(t, fog[1], sky[1]) * 255),
                        Math.round(Mth.lerp(t, fog[2], sky[2]) * 255), 255);
        //?} else {
        /*mesh.vertex(view, point[0], point[1], point[2])
                .color(Math.round(Mth.lerp(t, fog[0], sky[0]) * 255),
                        Math.round(Mth.lerp(t, fog[1], sky[1]) * 255),
                        Math.round(Mth.lerp(t, fog[2], sky[2]) * 255), 255).endVertex();
        *///?}
    }

    private static float[][] makePoints() {
        var points = new float[(LATITUDES + 1) * (LONGITUDES + 1)][];
        for (int y = 0; y <= LATITUDES; y++) {
            double pitch = Math.PI * ((double) y / LATITUDES - 0.5);
            double r = Math.cos(pitch);
            for (int x = 0; x <= LONGITUDES; x++) {
                double yaw = -2 * Math.PI * x / LONGITUDES;
                points[y * (LONGITUDES + 1) + x] = new float[]{
                        (float) (r * Math.cos(yaw)), (float) Math.sin(pitch), (float) (r * Math.sin(yaw))
                };
            }
        }
        return points;
    }
}
//?}

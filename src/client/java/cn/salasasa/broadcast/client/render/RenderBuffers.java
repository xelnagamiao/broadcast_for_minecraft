package cn.salasasa.broadcast.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
//? if >=1.21.11 {
/*import net.minecraft.client.renderer.rendertype.RenderType;
*///?} else {
import net.minecraft.client.renderer.RenderType;
//?}

@FunctionalInterface
public interface RenderBuffers {
    VertexConsumer getBuffer(RenderType renderType);
}

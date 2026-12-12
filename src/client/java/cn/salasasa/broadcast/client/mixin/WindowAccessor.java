package cn.salasasa.broadcast.client.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Window.class)
public interface WindowAccessor {
    @Accessor("framebufferWidth")
    int salasasa$getFramebufferWidth();

    @Accessor("framebufferHeight")
    int salasasa$getFramebufferHeight();

    @Accessor("framebufferWidth")
    void salasasa$setFramebufferWidth(int width);

    @Accessor("framebufferHeight")
    void salasasa$setFramebufferHeight(int height);
}

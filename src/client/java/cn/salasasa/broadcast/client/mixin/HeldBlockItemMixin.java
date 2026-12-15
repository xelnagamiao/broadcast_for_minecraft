package cn.salasasa.broadcast.client.mixin;

//? if <1.21.4 {
import cn.salasasa.broadcast.BroadcastMod;
import cn.salasasa.broadcast.client.platform.BroadcastClientPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemRenderer.class)
abstract class HeldBlockItemMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private BakedModel broadcast$heldModel(BakedModel inventoryModel, ItemStack stack, ItemDisplayContext view) {
        if (!view.firstPerson() && view != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && view != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return inventoryModel;
        var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!(stack.is(BroadcastMod.BROADCAST_SCREEN_BLOCK.asItem())
                || stack.is(BroadcastMod.SECURITY_CAMERA_BLOCK.asItem())
                || stack.is(BroadcastMod.STAND_CAMERA_BLOCK.asItem()))) return inventoryModel;
        var manager = Minecraft.getInstance().getModelManager();
        var model = BroadcastClientPlatform.get().getHeldModel(manager, BroadcastMod.id("held/" + itemId.getPath()));
        return model == null || model == manager.getMissingModel() ? inventoryModel : model;
    }
}
//?} else {
/*import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Minecraft.class)
abstract class HeldBlockItemMixin {
}
*///?}

package me.bestnuts.shaderlink.fabric.v1_21.mixin;

import me.bestnuts.shaderlink.fabric.render.LegacyEntityBridge21;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EntityRenderDispatcher.class)
abstract class LegacyEntityMixin21 {

    @ModifyArg(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"), index = 2)
    private SubmitNodeCollector shaderlink$intercept(SubmitNodeCollector collector) {
        return LegacyEntityBridge21.intercept(collector);
    }
}

package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.render.ShaderLinkEntityRenderBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {

    @Unique
    private boolean shaderlink$capturingAvatar;

    @Inject(method = "submit", at = @At("HEAD"))
    private void shaderlink$beginEntity(
            EntityRenderState state,
            CameraRenderState camera,
            double x,
            double y,
            double z,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CallbackInfo callbackInfo
    ) {
        shaderlink$capturingAvatar = state instanceof AvatarRenderState;
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void shaderlink$endEntity(
            EntityRenderState state,
            CameraRenderState camera,
            double x,
            double y,
            double z,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CallbackInfo callbackInfo
    ) {
        shaderlink$capturingAvatar = false;
    }

    @ModifyArg(
            method = "submit",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"
            ),
            index = 2
    )
    private SubmitNodeCollector shaderlink$interceptEntityModels(SubmitNodeCollector collector) {
        return ShaderLinkEntityRenderBridge.intercept(collector, shaderlink$capturingAvatar);
    }
}

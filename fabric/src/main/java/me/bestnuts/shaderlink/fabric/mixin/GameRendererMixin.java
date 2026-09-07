package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.render.ShaderLinkRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkBlockRenderBridge;
import me.bestnuts.shaderlink.fabric.binding.ShaderLinkGeometryUniformBridge;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void shaderlink$beginUniformFrame(
            DeltaTracker deltaTracker,
            boolean renderLevel,
            CallbackInfo callbackInfo
    ) {
        ShaderLinkGeometryUniformBridge.beginFrame();
        ShaderLinkRenderBridge.beginFrame();
    }

    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"
            )
    )
    private void shaderlink$captureWorldDepth(
            DeltaTracker deltaTracker,
            CallbackInfo callbackInfo
    ) {
        ShaderLinkRenderBridge.captureGeometryDepth(((GameRenderer) (Object) this).mainRenderTarget());
    }

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"
            )
    )
    private void shaderlink$renderPipelines(
            DeltaTracker deltaTracker,
            boolean renderLevel,
            CallbackInfo callbackInfo
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        try {
            if (renderLevel && minecraft.level != null) {
                com.mojang.blaze3d.pipeline.RenderTarget target =
                        ((GameRenderer) (Object) this).mainRenderTarget();
                ShaderLinkRenderBridge.render(target);
            }
        } finally {
            ShaderLinkBlockRenderBridge.endFrame();
        }
    }
}

package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.render.ShaderLinkRenderBridge;
import me.bestnuts.shaderlink.fabric.binding.ShaderLinkGeometryUniformBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void shaderlink$beginUniformFrame(CallbackInfo callbackInfo) {
        ShaderLinkGeometryUniformBridge.beginFrame();
        ShaderLinkRenderBridge.beginFrame();
    }

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;applyPostEffects()V"
            )
    )
    private void shaderlink$renderWorldPipelines(CallbackInfo callbackInfo) {
        if (shaderlink$worldRendered()) {
            ShaderLinkRenderBridge.renderWorld(((GameRenderer) (Object) this).mainRenderTarget());
        }
    }

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"
            )
    )
    private void shaderlink$renderScreenPipelines(CallbackInfo callbackInfo) {
        if (shaderlink$worldRendered()) {
            ShaderLinkRenderBridge.renderScreen(((GameRenderer) (Object) this).mainRenderTarget());
        }
    }

    private boolean shaderlink$worldRendered() {
        return ShaderLinkRenderBridge.levelRendered() && Minecraft.getInstance().level != null;
    }
}

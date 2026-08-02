package me.bestnuts.shaderlink.fabric.v1_21.mixin;

import me.bestnuts.shaderlink.fabric.render.LegacyItemBridge21;
import me.bestnuts.shaderlink.fabric.render.LegacyMapBridge21;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkRenderBridge26;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class LegacyGameRendererMixin21 {

    @Inject(method = "render", at = @At("HEAD"))
    private void shaderlink$beginFrame(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        ShaderLinkRenderBridge26.beginFrame();
        LegacyItemBridge21.beginFrame();
        LegacyMapBridge21.beginFrame();
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"))
    private void shaderlink$renderPipelines(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (renderLevel && minecraft.level != null) {
            LegacyItemBridge21.renderAfterComposite();
            LegacyMapBridge21.renderAfterComposite();
            ShaderLinkRenderBridge26.render(minecraft.getMainRenderTarget());
        }
    }
}

package me.bestnuts.shaderlink.fabric.v1_21.mixin;

import me.bestnuts.shaderlink.fabric.render.LegacyItemBridge21;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFeatureRenderer.class)
abstract class LegacyItemMixin21 {

    @Inject(method = "render", at = @At("HEAD"))
    private void shaderlink$prepareItems(SubmitNodeCollection submits, MultiBufferSource.BufferSource buffers, OutlineBufferSource outlines, CallbackInfo callbackInfo) {
        LegacyItemBridge21.prepare(submits, buffers);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void shaderlink$renderItems(SubmitNodeCollection submits, MultiBufferSource.BufferSource buffers, OutlineBufferSource outlines, CallbackInfo callbackInfo) {
        LegacyItemBridge21.render(submits, buffers);
    }
}

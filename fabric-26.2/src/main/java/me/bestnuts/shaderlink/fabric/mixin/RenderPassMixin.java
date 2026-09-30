package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import me.bestnuts.shaderlink.fabric.binding.ShaderLinkGeometryUniformBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderPass.class)
abstract class RenderPassMixin {

    @Inject(method = "setPipeline", at = @At("RETURN"))
    private void shaderlink$bindGeometryUniforms(RenderPipeline pipeline, CallbackInfo callbackInfo) {
        ShaderLinkGeometryUniformBridge.bind((RenderPass) (Object) this, pipeline);
    }
}

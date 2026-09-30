package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import me.bestnuts.shaderlink.fabric.binding.ShaderLinkGeometryUniformBridge;
import me.bestnuts.shaderlink.fabric.shader.ShaderLinkCompiledPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.frontend.FrontendRenderPass")
abstract class RenderPassMixin {

    @Inject(method = "setPipeline", at = @At("RETURN"))
    private void shaderlink$bindGeometryUniforms(CompiledRenderPipeline compiled, CallbackInfo callbackInfo) {
        RenderPipeline pipeline = ShaderLinkCompiledPipelines.source(compiled);
        if (pipeline != null) {
            ShaderLinkGeometryUniformBridge.bind((RenderPass) (Object) this, pipeline);
        }
    }
}

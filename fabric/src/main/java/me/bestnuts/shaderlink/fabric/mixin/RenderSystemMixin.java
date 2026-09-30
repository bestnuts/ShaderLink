package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import me.bestnuts.shaderlink.fabric.shader.ShaderLinkCompiledPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderSystem.class)
abstract class RenderSystemMixin {

    @Inject(method = "getCompiledPipelineNullable", at = @At("HEAD"), cancellable = true)
    private static void shaderlink$resolveShaderLinkPipeline(
            RenderPipeline pipeline,
            CallbackInfoReturnable<CompiledRenderPipeline> callback
    ) {
        CompiledRenderPipeline compiled = ShaderLinkCompiledPipelines.compiled(pipeline);
        if (compiled != null) {
            callback.setReturnValue(compiled);
        }
    }
}

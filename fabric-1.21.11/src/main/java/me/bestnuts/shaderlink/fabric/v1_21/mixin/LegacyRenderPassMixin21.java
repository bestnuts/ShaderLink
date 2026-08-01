package me.bestnuts.shaderlink.fabric.v1_21.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.systems.RenderPass;
import me.bestnuts.shaderlink.fabric.binding.ShaderLinkGeometryUniformBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlRenderPass.class)
abstract class LegacyRenderPassMixin21 {

    @Inject(method = "setPipeline", at = @At("RETURN"))
    private void shaderlink$bindUniforms(RenderPipeline pipeline, CallbackInfo callbackInfo) {
        ShaderLinkGeometryUniformBridge.bind((RenderPass) (Object) this, pipeline);
    }
}

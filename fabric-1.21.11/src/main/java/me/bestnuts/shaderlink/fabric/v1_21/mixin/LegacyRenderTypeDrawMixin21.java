package me.bestnuts.shaderlink.fabric.v1_21.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import me.bestnuts.shaderlink.fabric.compat.IrisPipelineBypass21;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RenderType.class)
abstract class LegacyRenderTypeDrawMixin21 {

    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"))
    private void shaderlink$useRuntimePipeline(RenderPass pass, RenderPipeline pipeline) {
        IrisPipelineBypass21.run(pipeline, () -> pass.setPipeline(pipeline));
    }
}

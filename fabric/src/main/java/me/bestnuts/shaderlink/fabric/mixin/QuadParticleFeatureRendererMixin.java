package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.commands.RenderPass;
import me.bestnuts.shaderlink.fabric.mixin.accessor.QuadParticlePreparedGroupAccessor;
import me.bestnuts.shaderlink.fabric.render.ParticleColorFilteredBuilder;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkParticleRenderBridge;
import me.bestnuts.shaderlink.fabric.shader.ShaderLinkCompiledPipelines;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.IntPredicate;

@Mixin(QuadParticleFeatureRenderer.class)
abstract class QuadParticleFeatureRendererMixin {

    @Shadow
    @Final
    private List<?> groups;

    /** Leaves out the particles a ShaderLink replace pass draws instead. */
    @Redirect(
            method = "prepareGroup",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState;buildLayer(Lnet/minecraft/client/particle/SingleQuadParticle$Layer;Lcom/mojang/blaze3d/vertex/VertexConsumer;)V"
            )
    )
    private void shaderlink$buildVanillaLayer(
            QuadParticleRenderState particles,
            SingleQuadParticle.Layer layer,
            VertexConsumer consumer
    ) {
        IntPredicate filter = ShaderLinkParticleRenderBridge.vanillaFilter();
        if (filter == null) {
            particles.buildLayer(layer, consumer);
        } else {
            ((ParticleColorFilteredBuilder) particles).shaderlink$buildLayer(layer, consumer, filter);
        }
    }

    @Inject(method = "prepareGroup", at = @At("TAIL"))
    private void shaderlink$prepareParticleGeometry(
            FeatureFrameContext context,
            List<QuadParticleFeatureRenderer.Submit> submits,
            boolean translucent,
            CallbackInfo callbackInfo
    ) {
        if (submits.isEmpty()) {
            return;
        }
        Object prepared = groups.getLast();
        QuadParticlePreparedGroupAccessor group = (QuadParticlePreparedGroupAccessor) prepared;
        ShaderLinkParticleRenderBridge.submit(
                context,
                submits,
                group.shaderlink$layers(),
                group.shaderlink$textures()
        );
    }

    /**
     * Translucent particles are drawn in the OIT stages when order independent transparency is on.
     * A ShaderLink layer has no OIT pipeline set, so Minecraft would reject it there; it is dropped
     * from the group instead of being drawn with the vanilla OIT shaders.
     */
    @Inject(method = "drawLayers", at = @At("HEAD"))
    private static void shaderlink$skipOitLayers(
            StagedVertexBuffer stagedVertexBuffer,
            @Coerce Object prepared,
            RenderPass renderPass,
            OitStage oitStage,
            CallbackInfo callbackInfo
    ) {
        if (oitStage == null) {
            return;
        }
        QuadParticlePreparedGroupAccessor group = (QuadParticlePreparedGroupAccessor) prepared;
        group.shaderlink$layers().keySet()
                .removeIf(layer -> ShaderLinkCompiledPipelines.compiled(layer.pipeline()) != null);
    }
}

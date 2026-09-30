package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.mixin.accessor.QuadParticlePreparedGroupAccessor;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkParticleRenderBridge;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(QuadParticleFeatureRenderer.class)
abstract class QuadParticleFeatureRendererMixin {

    @Shadow
    @Final
    private List<?> groups;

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
                group.shaderlink$layers()
        );
    }
}

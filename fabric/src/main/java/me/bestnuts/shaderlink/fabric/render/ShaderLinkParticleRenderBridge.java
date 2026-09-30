package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntPredicate;

public final class ShaderLinkParticleRenderBridge {

    private static volatile @Nullable ParticlePipelineRenderer renderer;

    private ShaderLinkParticleRenderBridge() {
    }

    public static synchronized void install(ParticlePipelineRenderer particleRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink particle render bridge is already installed");
        }
        renderer = Objects.requireNonNull(particleRenderer, "particleRenderer");
    }

    public static void submit(
            FeatureFrameContext context,
            List<QuadParticleFeatureRenderer.Submit> submits,
            Map<SingleQuadParticle.Layer, StagedVertexBuffer.Draw> draws,
            Map<SingleQuadParticle.Layer, AbstractTexture> textures
    ) {
        ParticlePipelineRenderer current = renderer;
        if (current != null) {
            current.submit(context, submits, draws, textures);
        }
    }

    public static @Nullable IntPredicate vanillaFilter() {
        ParticlePipelineRenderer current = renderer;
        return current == null ? null : current.vanillaFilter();
    }

    public static synchronized void uninstall(ParticlePipelineRenderer particleRenderer) {
        if (renderer == particleRenderer) {
            renderer = null;
        }
    }
}

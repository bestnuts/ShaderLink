package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import net.minecraft.client.particle.SingleQuadParticle;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

final class ParticleLayerFactory {

    private final Map<CompiledRenderPass, Map<SingleQuadParticle.Layer, SingleQuadParticle.Layer>> cache =
            new IdentityHashMap<>();

    SingleQuadParticle.Layer resolve(CompiledRenderPass pass, SingleQuadParticle.Layer original) {
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        SingleQuadParticle.Layer originalLayer = Objects.requireNonNull(original, "original");
        return cache.computeIfAbsent(renderPass, ignored -> new IdentityHashMap<>())
                .computeIfAbsent(originalLayer, layer -> create(renderPass, layer));
    }

    void clear() {
        cache.clear();
    }

    private SingleQuadParticle.Layer create(
            CompiledRenderPass pass,
            SingleQuadParticle.Layer original
    ) {
        if (!(pass.program() instanceof MinecraftCompiledProgram program)) {
            throw new IllegalArgumentException("Particle pass was not compiled by MinecraftRenderBackend");
        }
        return new SingleQuadParticle.Layer(
                original.translucent(),
                original.textureAtlasLocation(),
                program.pipeline()
        );
    }
}

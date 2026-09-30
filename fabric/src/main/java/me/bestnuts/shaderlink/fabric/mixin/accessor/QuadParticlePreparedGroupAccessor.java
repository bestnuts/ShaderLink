package me.bestnuts.shaderlink.fabric.mixin.accessor;

import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(targets = "net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer$PreparedGroup")
public interface QuadParticlePreparedGroupAccessor {

    @Accessor("layers")
    Map<SingleQuadParticle.Layer, StagedVertexBuffer.Draw> shaderlink$layers();

    @Accessor("textures")
    Map<SingleQuadParticle.Layer, AbstractTexture> shaderlink$textures();
}

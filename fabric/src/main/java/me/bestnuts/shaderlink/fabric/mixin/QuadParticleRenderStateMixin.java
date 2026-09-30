package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.fabric.mixin.accessor.QuadParticleStorageInvoker;
import me.bestnuts.shaderlink.fabric.render.ParticleColorFilteredBuilder;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Map;
import java.util.function.IntPredicate;

@Mixin(QuadParticleRenderState.class)
abstract class QuadParticleRenderStateMixin implements ParticleColorFilteredBuilder {

    @Shadow
    @Final
    private Map<SingleQuadParticle.Layer, ?> particles;

    @Shadow
    protected abstract void renderRotatedQuad(
            VertexConsumer builder,
            float x,
            float y,
            float z,
            float xRot,
            float yRot,
            float zRot,
            float wRot,
            float scale,
            float u0,
            float u1,
            float v0,
            float v1,
            int color,
            int lightCoords
    );

    @Override
    public void shaderlink$buildLayer(SingleQuadParticle.Layer layer, VertexConsumer consumer, IntPredicate color) {
        Object storage = particles.get(layer);
        if (storage == null) {
            return;
        }
        ((QuadParticleStorageInvoker) storage).shaderlink$forEachParticle(
                (x, y, z, xRot, yRot, zRot, wRot, scale, u0, u1, v0, v1, particleColor, lightCoords) -> {
                    if (color.test(particleColor)) {
                        renderRotatedQuad(
                                consumer, x, y, z, xRot, yRot, zRot, wRot, scale, u0, u1, v0, v1,
                                particleColor, lightCoords
                        );
                    }
                }
        );
    }
}

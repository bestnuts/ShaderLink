package me.bestnuts.shaderlink.fabric.mixin.accessor;

import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.minecraft.client.renderer.state.level.QuadParticleRenderState$Storage")
public interface QuadParticleStorageInvoker {

    @Invoker("forEachParticle")
    void shaderlink$forEachParticle(QuadParticleRenderState.ParticleConsumer consumer);
}

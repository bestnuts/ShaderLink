package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.particle.SingleQuadParticle;

import java.util.function.IntPredicate;

/** Implemented on Minecraft's quad particle state to build only the particles whose color matches. */
public interface ParticleColorFilteredBuilder {

    void shaderlink$buildLayer(SingleQuadParticle.Layer layer, VertexConsumer consumer, IntPredicate color);
}

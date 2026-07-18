package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;

interface FullscreenPassDevice extends AutoCloseable {

    void draw(CompiledRenderPass pass, RenderTarget output, PassBindings bindings);

    void copy(RenderTarget source, RenderTarget destination);

    default void reset() {
    }

    @Override
    default void close() {
    }
}

package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;

import java.util.Objects;

final class AdaptiveFullscreenPassDevice implements FullscreenPassDevice {

    private final ShaderPackState shaderPackState;
    private final FullscreenPassDevice minecraft;
    private final FullscreenPassDevice postComposite;

    AdaptiveFullscreenPassDevice(ShaderPackState shaderPackState) {
        this(
                shaderPackState,
                new MinecraftFullscreenPassDevice(),
                new OpenGlPostCompositePassDevice()
        );
    }

    AdaptiveFullscreenPassDevice(
            ShaderPackState shaderPackState,
            FullscreenPassDevice minecraft,
            FullscreenPassDevice postComposite
    ) {
        this.shaderPackState = Objects.requireNonNull(shaderPackState, "shaderPackState");
        this.minecraft = Objects.requireNonNull(minecraft, "minecraft");
        this.postComposite = Objects.requireNonNull(postComposite, "postComposite");
    }

    @Override
    public void draw(CompiledRenderPass pass, RenderTarget output, PassBindings bindings) {
        current().draw(pass, output, bindings);
    }

    @Override
    public void copy(RenderTarget source, RenderTarget destination) {
        current().copy(source, destination);
    }

    @Override
    public void reset() {
        minecraft.reset();
        postComposite.reset();
    }

    @Override
    public void close() {
        RuntimeException failure = null;
        try {
            minecraft.close();
        } catch (RuntimeException exception) {
            failure = exception;
        }
        try {
            postComposite.close();
        } catch (RuntimeException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    private FullscreenPassDevice current() {
        return shaderPackState.active() ? postComposite : minecraft;
    }
}

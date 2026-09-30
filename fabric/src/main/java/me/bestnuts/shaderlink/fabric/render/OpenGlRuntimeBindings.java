package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlSampler;
import com.mojang.renderpearl.backend.opengl.GlTextureView;
import me.bestnuts.shaderlink.fabric.binding.TextureBinding;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

import java.util.List;
import java.util.Map;
import java.util.Objects;

final class OpenGlRuntimeBindings {

    private OpenGlRuntimeBindings() {
    }

    static void bindTextures(List<String> names, Map<String, TextureBinding> bindings) {
        List<String> samplerNames = List.copyOf(Objects.requireNonNull(names, "names"));
        Map<String, TextureBinding> textures = Objects.requireNonNull(bindings, "bindings");
        for (int unit = 0; unit < samplerNames.size(); unit++) {
            String name = samplerNames.get(unit);
            TextureBinding binding = textures.get(name);
            if (binding == null) {
                throw new IllegalStateException("Missing OpenGL texture binding: " + name);
            }
            if (!(binding.texture() instanceof GlTextureView texture)) {
                throw new IllegalStateException("Texture binding " + name + " is not backed by OpenGL");
            }
            if (!(binding.sampler() instanceof GlSampler sampler)) {
                throw new IllegalStateException("Sampler binding " + name + " is not backed by OpenGL");
            }
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture.glId());
            GL33.glBindSampler(unit, sampler.getId());
        }
    }

    static void bindUniformBlocks(List<String> names, Map<String, GpuBufferSlice> bindings) {
        List<String> blockNames = List.copyOf(Objects.requireNonNull(names, "names"));
        Map<String, GpuBufferSlice> uniformBlocks = Objects.requireNonNull(bindings, "bindings");
        for (int binding = 0; binding < blockNames.size(); binding++) {
            String name = blockNames.get(binding);
            GpuBufferSlice slice = uniformBlocks.get(name);
            if (slice == null) {
                throw new IllegalStateException("Missing OpenGL uniform block binding: " + name);
            }
            if (!(slice.buffer() instanceof GlBuffer buffer)) {
                throw new IllegalStateException("Uniform block " + name + " is not backed by OpenGL");
            }
            GL30.glBindBufferRange(
                    GL31.GL_UNIFORM_BUFFER,
                    binding,
                    buffer.handle(),
                    slice.offset(),
                    slice.length()
            );
        }
    }
}

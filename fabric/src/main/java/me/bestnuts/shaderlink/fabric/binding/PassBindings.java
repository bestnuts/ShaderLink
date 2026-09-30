package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;

import java.util.Map;
import java.util.Objects;

public record PassBindings(
        Map<String, GpuBufferSlice> uniformBlocks,
        Map<String, TextureBinding> textures
) {

    public PassBindings {
        uniformBlocks = Map.copyOf(Objects.requireNonNull(uniformBlocks, "uniformBlocks"));
        textures = Map.copyOf(Objects.requireNonNull(textures, "textures"));
    }
}

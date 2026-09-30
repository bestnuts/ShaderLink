package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import java.util.Objects;

public record TextureBinding(
        GpuTextureView texture,
        GpuSampler sampler
) {

    public TextureBinding {
        Objects.requireNonNull(texture, "texture");
        Objects.requireNonNull(sampler, "sampler");
    }
}

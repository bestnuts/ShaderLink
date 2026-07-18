package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;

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

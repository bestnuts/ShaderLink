package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.systems.RenderSystem;

import java.util.Objects;

final class MinecraftTextureBindingResolver {

    private final GpuSamplerProvider samplers;

    MinecraftTextureBindingResolver() {
        this(filterMode -> RenderSystem.getSamplerCache().getClampToEdge(filterMode));
    }

    MinecraftTextureBindingResolver(GpuSamplerProvider samplers) {
        this.samplers = Objects.requireNonNull(samplers, "samplers");
    }

    TextureBinding resolve(String name, RenderTarget colorInput, RenderTarget depthSource) {
        String samplerName = Objects.requireNonNull(name, "name");
        return switch (samplerName) {
            case "Sampler0" -> binding(
                    Objects.requireNonNull(colorInput, "colorInput").getColorTextureView(),
                    FilterMode.LINEAR,
                    "input color texture"
            );
            case "DepthSampler" -> depth(Objects.requireNonNull(depthSource, "depthSource"));
            default -> throw new UnsupportedSamplerException(samplerName);
        };
    }

    private TextureBinding depth(RenderTarget target) {
        GpuTextureView texture = target.getDepthTextureView();
        if (texture == null) {
            throw new MissingDepthTextureException();
        }
        return binding(texture, FilterMode.NEAREST, "input depth texture");
    }

    private TextureBinding binding(GpuTextureView texture, FilterMode filterMode, String name) {
        GpuTextureView textureView = Objects.requireNonNull(texture, name);
        GpuSampler sampler = samplers.clampToEdge(filterMode);
        return new TextureBinding(textureView, sampler);
    }
}

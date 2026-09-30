package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;

@FunctionalInterface
interface GpuSamplerProvider {

    GpuSampler clampToEdge(FilterMode filterMode);
}

package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;

@FunctionalInterface
interface GpuSamplerProvider {

    GpuSampler clampToEdge(FilterMode filterMode);
}

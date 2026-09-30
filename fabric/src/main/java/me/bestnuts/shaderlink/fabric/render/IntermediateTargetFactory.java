package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;

@FunctionalInterface
interface IntermediateTargetFactory {

    RenderTarget create(String label, int width, int height, GpuFormat format);
}

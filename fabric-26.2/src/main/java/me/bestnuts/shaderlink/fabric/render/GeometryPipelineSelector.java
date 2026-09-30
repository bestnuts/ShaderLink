package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import net.minecraft.client.renderer.rendertype.RenderType;

@FunctionalInterface
interface GeometryPipelineSelector {

    GeometryPipelineSelection select(
            MinecraftCompiledProgram program,
            CompiledRenderPass pass,
            RenderType original
    );
}

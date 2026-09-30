package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;

import java.util.Collection;

@FunctionalInterface
interface PipelineExecutor {

    void execute(Collection<? extends CompiledPipeline> pipelines, RenderTarget target);
}

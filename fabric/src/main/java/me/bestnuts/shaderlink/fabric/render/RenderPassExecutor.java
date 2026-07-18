package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;

import java.util.List;

@FunctionalInterface
interface RenderPassExecutor {

    void execute(List<ScheduledRenderPass> passes, RenderTarget target);
}

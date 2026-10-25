package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.fabric.shader.MinecraftShaderEnvironments;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.mixin.accessor.RenderSetupAccessor;
import me.bestnuts.shaderlink.fabric.mixin.accessor.RenderTypeAccessor;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import me.bestnuts.shaderlink.fabric.shader.MinecraftProgramVariant;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class TextPipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final GeometryRenderTypeFactory renderTypes = new GeometryRenderTypeFactory(
            "shaderlink_text_",
            TextPipelineRenderer::selectPipeline
    );
    private volatile List<ScheduledRenderPass> passes = List.of();

    public TextPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.TEXT);
    }

    public void submit(
            TextRenderable renderable,
            Font.DisplayMode displayMode,
            Matrix4fc pose,
            int lightCoords,
            Function<RenderType, VertexConsumer> consumerFactory
    ) {
        TextRenderable text = Objects.requireNonNull(renderable, "renderable");
        RenderType original = text.renderType(Objects.requireNonNull(displayMode, "displayMode"));
        for (ScheduledRenderPass scheduled : passes) {
            RenderType renderType = renderTypes.resolve(scheduled.pass(), original);
            if (renderType != null) {
                text.render(
                        Objects.requireNonNull(pose, "pose"),
                        Objects.requireNonNull(consumerFactory.apply(renderType), "vertex consumer"),
                        lightCoords,
                        false
                );
                RenderCompatibilityDiagnostics.instance().executed(RenderPassType.TEXT);
            } else {
                RenderCompatibilityDiagnostics.instance().skipped(
                        RenderPassType.TEXT,
                        "original render type does not provide required bindings"
                );
            }
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }

    private static GeometryPipelineSelection selectPipeline(
            MinecraftCompiledProgram program,
            CompiledRenderPass pass,
            RenderType original
    ) {
        MinecraftProgramVariant variant = variant(original);
        List<String> samplers = MinecraftShaderEnvironments.variantBindings(pass.prepared(), variant)
                .samplerNames()
                .stream()
                .filter(variant::usesSampler)
                .toList();
        return new GeometryPipelineSelection(program.pipeline(variant), samplers);
    }

    private static MinecraftProgramVariant variant(RenderType original) {
        RenderSetup setup = ((RenderTypeAccessor) original).shaderlink$state();
        com.mojang.blaze3d.pipeline.RenderPipeline pipeline =
                ((RenderSetupAccessor) (Object) setup).shaderlink$pipeline();

        if (pipeline == RenderPipelines.TEXT_BACKGROUND) {
            return MinecraftProgramVariant.WORLD_TEXT_BACKGROUND;
        }
        if (pipeline == RenderPipelines.TEXT_BACKGROUND_SEE_THROUGH) {
            return MinecraftProgramVariant.WORLD_TEXT_BACKGROUND_SEE_THROUGH;
        }
        if (pipeline == RenderPipelines.TEXT_GRAYSCALE
                || pipeline == RenderPipelines.TEXT_GRAYSCALE_POLYGON_OFFSET) {
            return MinecraftProgramVariant.WORLD_TEXT_GRAYSCALE;
        }
        if (pipeline == RenderPipelines.TEXT_GRAYSCALE_SEE_THROUGH) {
            return MinecraftProgramVariant.WORLD_TEXT_GRAYSCALE_SEE_THROUGH;
        }
        if (pipeline == RenderPipelines.TEXT_SEE_THROUGH) {
            return MinecraftProgramVariant.WORLD_TEXT_SEE_THROUGH;
        }
        return MinecraftProgramVariant.WORLD_TEXT;
    }
}

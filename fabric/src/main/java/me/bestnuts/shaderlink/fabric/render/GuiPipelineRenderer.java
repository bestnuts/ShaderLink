package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import me.bestnuts.shaderlink.fabric.shader.MinecraftProgramVariant;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class GuiPipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private volatile List<ScheduledRenderPass> guiPasses = List.of();
    private volatile List<ScheduledRenderPass> guiTexturedPasses = List.of();
    private volatile List<ScheduledRenderPass> textPasses = List.of();

    public GuiPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        guiPasses = scheduler.schedule(pipelines.pipelines(), RenderPassType.GUI);
        guiTexturedPasses = scheduler.schedule(pipelines.pipelines(), RenderPassType.GUI_TEXTURED);
        textPasses = scheduler.schedule(pipelines.pipelines(), RenderPassType.TEXT);
    }

    public void submit(
            GuiElementRenderState element,
            Consumer<GuiElementRenderState> submitter
    ) {
        if (guiPasses.isEmpty() && guiTexturedPasses.isEmpty() && textPasses.isEmpty()) {
            return;
        }

        GuiElementRenderState original = Objects.requireNonNull(element, "element");
        Consumer<GuiElementRenderState> submit = Objects.requireNonNull(submitter, "submitter");
        if (original instanceof GlyphRenderState) {
            submit(original, textPasses, textVariant(original), submit);
        } else if (isCoreGui(original)) {
            submit(original, guiPasses, MinecraftProgramVariant.DEFAULT, submit);
        } else if (isTexturedGui(original)) {
            submit(original, guiTexturedPasses, MinecraftProgramVariant.DEFAULT, submit);
        }
    }

    public void reset() {
        guiPasses = List.of();
        guiTexturedPasses = List.of();
        textPasses = List.of();
    }

    private MinecraftProgramVariant textVariant(GuiElementRenderState element) {
        if (element.pipeline() == RenderPipelines.GUI_TEXT_GRAYSCALE) {
            return MinecraftProgramVariant.GUI_TEXT_GRAYSCALE;
        }
        if (element.pipeline().getVertexFormatBinding(0) == DefaultVertexFormat.POSITION_COLOR) {
            return MinecraftProgramVariant.GUI_TEXT_BACKGROUND;
        }
        return MinecraftProgramVariant.GUI_TEXT;
    }

    private boolean isCoreGui(GuiElementRenderState element) {
        return !(element instanceof GlyphRenderState)
                && element.pipeline().getVertexFormatBinding(0) == DefaultVertexFormat.POSITION_COLOR;
    }

    private boolean isTexturedGui(GuiElementRenderState element) {
        return isTexturedGuiPipeline(element.pipeline());
    }

    static boolean isTexturedGuiPipeline(com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline) {
        return Objects.requireNonNull(pipeline, "pipeline") == RenderPipelines.GUI_TEXTURED;
    }

    private void submit(
            GuiElementRenderState element,
            List<ScheduledRenderPass> passes,
            MinecraftProgramVariant variant,
            Consumer<GuiElementRenderState> submitter
    ) {
        for (ScheduledRenderPass scheduled : passes) {
            submitter.accept(new ShaderLinkGuiElementRenderState(
                    element,
                    pipeline(scheduled.pass(), variant)
            ));
            RenderCompatibilityDiagnostics.instance().executed(
                    scheduled.pass().prepared().definition().type()
            );
        }
    }

    private com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline(
            CompiledRenderPass pass,
            MinecraftProgramVariant variant
    ) {
        if (!(pass.program() instanceof MinecraftCompiledProgram program)) {
            throw new IllegalArgumentException("UI pass was not compiled by MinecraftRenderBackend");
        }
        return program.pipeline(variant);
    }
}

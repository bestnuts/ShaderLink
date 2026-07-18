package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

public final class BlockPipelineRenderer {

    private static final Logger LOGGER = LoggerFactory.getLogger(BlockPipelineRenderer.class);

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final BlockPassDevice device;
    private final RenderPassExecutionPolicy executionPolicy;
    private final @Nullable BlockDepthPrepass depthPrepass;
    private volatile List<ScheduledRenderPass> passes = List.of();
    private @Nullable ChunkSectionsToRender sections;
    private boolean enabled = true;

    public BlockPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this(pipelines, new MinecraftBlockPassDevice(), RenderPassExecutionPolicy.allowAll(), null);
    }

    public BlockPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this(pipelines, new MinecraftBlockPassDevice(), executionPolicy, null);
    }

    public BlockPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy,
            BlockDepthPrepass depthPrepass
    ) {
        this(pipelines, new MinecraftBlockPassDevice(), executionPolicy, depthPrepass);
    }

    BlockPipelineRenderer(CompiledPipelineRegistry pipelines, BlockPassDevice device) {
        this(pipelines, device, RenderPassExecutionPolicy.allowAll(), null);
    }

    BlockPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            BlockPassDevice device,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this(pipelines, device, executionPolicy, null);
    }

    BlockPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            BlockPassDevice device,
            RenderPassExecutionPolicy executionPolicy,
            @Nullable BlockDepthPrepass depthPrepass
    ) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.device = Objects.requireNonNull(device, "device");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
        this.depthPrepass = depthPrepass;
    }

    public void refresh() {
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.BLOCK);
        enabled = true;
        sections = null;
    }

    public void capture(ChunkSectionsToRender chunkSections) {
        sections = Objects.requireNonNull(chunkSections, "chunkSections");
    }

    public void capture(ChunkSectionsToRender chunkSections, GpuBufferSlice projection) {
        capture(chunkSections);
        if (depthPrepass != null) {
            depthPrepass.capture(chunkSections, Objects.requireNonNull(projection, "projection"));
        }
    }

    public void renderOpaque() {
        render(ChunkSectionLayerGroup.OPAQUE);
    }

    public void prepareDepth(RenderTarget target) {
        if (depthPrepass != null) {
            depthPrepass.prepare(Objects.requireNonNull(target, "target"));
        }
    }

    public void renderTranslucent() {
        render(ChunkSectionLayerGroup.TRANSLUCENT);
    }

    private void render(ChunkSectionLayerGroup layerGroup) {
        ChunkSectionsToRender current = sections;
        if (!enabled) {
            return;
        }
        if (!executionPolicy.allows(RenderPassType.BLOCK)) {
            if (!passes.isEmpty()) {
                RenderCompatibilityDiagnostics.instance().skipped(
                        RenderPassType.BLOCK,
                        RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON
                );
            }
            return;
        }
        if (current == null) {
            if (!passes.isEmpty()) {
                RenderCompatibilityDiagnostics.instance().skipped(
                        RenderPassType.BLOCK,
                        "chunk section capture is unavailable"
                );
            }
            return;
        }

        try {
            for (ScheduledRenderPass pass : passes) {
                if (BlockLayerSelection.intersects(
                        pass.pass().prepared().definition().renderState(),
                        layerGroup
                )) {
                    device.draw(pass.pass(), current, layerGroup);
                    RenderCompatibilityDiagnostics.instance().executed(RenderPassType.BLOCK);
                }
            }
        } catch (RuntimeException exception) {
            enabled = false;
            RenderCompatibilityDiagnostics.instance().failed(RenderPassType.BLOCK, exception);
            LOGGER.error(
                    "ShaderLink block execution failed and was disabled until the next resource reload",
                    exception
            );
        }
    }

    public void endFrame() {
        sections = null;
        if (depthPrepass != null) {
            depthPrepass.endFrame();
        }
    }

    public void reset() {
        passes = List.of();
        sections = null;
        enabled = true;
        if (depthPrepass != null) {
            depthPrepass.reset();
        }
    }
}

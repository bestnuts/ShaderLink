package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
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
    private volatile List<ScheduledRenderPass> passes = List.of();
    private boolean enabled = true;

    public BlockPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this(pipelines, new MinecraftBlockPassDevice(), RenderPassExecutionPolicy.allowAll());
    }

    public BlockPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this(pipelines, new MinecraftBlockPassDevice(), executionPolicy);
    }

    BlockPipelineRenderer(CompiledPipelineRegistry pipelines, BlockPassDevice device) {
        this(pipelines, device, RenderPassExecutionPolicy.allowAll());
    }

    BlockPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            BlockPassDevice device,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.device = Objects.requireNonNull(device, "device");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
    }

    public void refresh() {
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.BLOCK);
        enabled = true;
    }

    public void renderGroup(
            ChunkSectionsToRender chunkSections,
            ChunkSectionLayerGroup layerGroup,
            RenderPass commands,
            GpuSampler sampler,
            GpuTextureView atlas
    ) {
        ChunkSectionsToRender current = Objects.requireNonNull(chunkSections, "chunkSections");
        ChunkSectionLayerGroup group = Objects.requireNonNull(layerGroup, "layerGroup");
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
        try {
            for (ScheduledRenderPass pass : passes) {
                if (BlockLayerSelection.intersects(
                        pass.pass().prepared().definition().renderState(),
                        group
                )) {
                    device.draw(pass.pass(), current, group, commands, sampler, atlas);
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

    public void reset() {
        passes = List.of();
        enabled = true;
    }
}

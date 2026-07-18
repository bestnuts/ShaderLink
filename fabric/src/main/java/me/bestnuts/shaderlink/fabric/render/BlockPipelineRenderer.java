package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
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
    private volatile List<ScheduledRenderPass> passes = List.of();
    private @Nullable ChunkSectionsToRender sections;
    private boolean enabled = true;

    public BlockPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this(pipelines, new MinecraftBlockPassDevice());
    }

    BlockPipelineRenderer(CompiledPipelineRegistry pipelines, BlockPassDevice device) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.device = Objects.requireNonNull(device, "device");
    }

    public void refresh() {
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.BLOCK);
        enabled = true;
        sections = null;
    }

    public void capture(ChunkSectionsToRender chunkSections) {
        sections = Objects.requireNonNull(chunkSections, "chunkSections");
    }

    public void renderOpaque() {
        render(ChunkSectionLayerGroup.OPAQUE);
    }

    public void renderTranslucent() {
        render(ChunkSectionLayerGroup.TRANSLUCENT);
    }

    private void render(ChunkSectionLayerGroup layerGroup) {
        ChunkSectionsToRender current = sections;
        if (!enabled || current == null) {
            return;
        }

        try {
            for (ScheduledRenderPass pass : passes) {
                if (BlockLayerSelection.intersects(
                        pass.pass().prepared().definition().renderState(),
                        layerGroup
                )) {
                    device.draw(pass.pass(), current, layerGroup);
                }
            }
        } catch (RuntimeException exception) {
            enabled = false;
            LOGGER.error(
                    "ShaderLink block execution failed and was disabled until the next resource reload",
                    exception
            );
        }
    }

    public void endFrame() {
        sections = null;
    }

    public void reset() {
        passes = List.of();
        sections = null;
        enabled = true;
    }
}

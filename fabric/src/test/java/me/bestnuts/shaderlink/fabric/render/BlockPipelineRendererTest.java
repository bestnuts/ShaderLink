package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pass;
import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pipeline;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockPipelineRendererTest {

    @Test
    void doesNotSubmitBlocksWhileAnExternalShaderPackIsActive() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        registry.replace(List.of(pipeline(
                "shaderlink:block",
                pass("block", RenderPassType.BLOCK, BlendMode.ALPHA, 0)
        )));
        RecordingDevice device = new RecordingDevice();
        BlockPipelineRenderer renderer = new BlockPipelineRenderer(
                registry,
                device,
                new RenderPassExecutionPolicy(() -> true)
        );

        renderer.refresh();
        renderer.renderGroup(sections(), ChunkSectionLayerGroup.OPAQUE, null);
        renderer.renderGroup(sections(), ChunkSectionLayerGroup.TRANSLUCENT, null);

        assertEquals(0, device.attempts);
    }

    @Test
    void rendersEachVanillaChunkLayerGroupImmediately() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        registry.replace(List.of(pipeline(
                "shaderlink:block",
                pass("block", RenderPassType.BLOCK, BlendMode.ALPHA, 0)
        )));
        RecordingDevice device = new RecordingDevice();
        BlockPipelineRenderer renderer = new BlockPipelineRenderer(registry, device);
        ChunkSectionsToRender sections = sections();

        renderer.refresh();
        renderer.renderGroup(sections, ChunkSectionLayerGroup.OPAQUE, null);
        renderer.renderGroup(sections, ChunkSectionLayerGroup.TRANSLUCENT, null);

        assertEquals(
                List.of("block:OPAQUE:true", "block:TRANSLUCENT:true"),
                device.draws
        );
    }

    @Test
    void disablesOnlyCurrentSnapshotAfterDrawFailure() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        registry.replace(List.of(pipeline(
                "shaderlink:block",
                pass("block", RenderPassType.BLOCK, BlendMode.ALPHA, 0)
        )));
        RecordingDevice device = new RecordingDevice();
        device.fail = true;
        BlockPipelineRenderer renderer = new BlockPipelineRenderer(registry, device);

        renderer.refresh();
        renderer.renderGroup(sections(), ChunkSectionLayerGroup.OPAQUE, null);
        renderer.renderGroup(sections(), ChunkSectionLayerGroup.OPAQUE, null);
        device.fail = false;
        renderer.refresh();
        renderer.renderGroup(sections(), ChunkSectionLayerGroup.OPAQUE, null);

        assertEquals(2, device.attempts);
    }

    private ChunkSectionsToRender sections() {
        return new ChunkSectionsToRender(
                null,
                new EnumMap<>(ChunkSectionLayer.class),
                0,
                new GpuBufferSlice[0]
        );
    }

    private static final class RecordingDevice implements BlockPassDevice {

        private final List<String> draws = new ArrayList<>();
        private int attempts;
        private boolean fail;

        @Override
        public void draw(
                CompiledRenderPass pass,
                ChunkSectionsToRender sections,
                ChunkSectionLayerGroup layerGroup,
                com.mojang.blaze3d.systems.RenderPass commands
        ) {
            attempts++;
            if (fail) {
                throw new IllegalStateException("draw failed");
            }
            draws.add(
                    pass.prepared().definition().name()
                            + ":" + layerGroup
                            + ":" + (sections != null)
            );
        }
    }
}

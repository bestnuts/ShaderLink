package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import org.junit.jupiter.api.Test;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.List;

import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pass;
import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pipeline;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderCompatibilityDiagnosticsTest {

    @Test
    void snapshotsScheduledObservedSkippedAndFailedPasses() {
        RenderCompatibilityDiagnostics diagnostics = RenderCompatibilityDiagnostics.instance();
        diagnostics.refresh(List.of(pipeline(
                "shaderlink:diagnostics",
                pass("fullscreen", RenderPassType.FULLSCREEN, BlendMode.OPAQUE, 0),
                pass("entity", RenderPassType.ENTITY, BlendMode.ALPHA, 0)
        )));
        diagnostics.executed(RenderPassType.FULLSCREEN);
        diagnostics.executedItem(ItemDisplayContext.GUI);
        diagnostics.skippedItem(ItemDisplayContext.GROUND, "active shader pack");
        diagnostics.skipped(RenderPassType.ENTITY, "missing geometry capture");
        diagnostics.failed(RenderPassType.BLOCK, new IllegalStateException("draw failed"));

        CompatibilitySnapshot snapshot = diagnostics.snapshot();

        assertEquals(1, snapshot.scheduledPasses().get(RenderPassType.FULLSCREEN));
        assertEquals(1, snapshot.scheduledPasses().get(RenderPassType.ENTITY));
        assertTrue(snapshot.observedExecutions().contains(RenderPassType.FULLSCREEN));
        assertTrue(snapshot.observedItemContexts().contains(ItemDisplayContext.GUI));
        assertTrue(snapshot.skippedItemContexts().contains(ItemDisplayContext.GROUND));
        assertEquals("missing geometry capture", snapshot.skippedPasses().get(RenderPassType.ENTITY));
        assertTrue(snapshot.failedPasses().get(RenderPassType.BLOCK).contains("draw failed"));
    }
}

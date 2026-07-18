package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;

import java.util.List;
import java.util.Objects;

final class ItemPostCompositeReplay {

    private final PostCompositeGeometryRenderer renderer;
    private final ItemQuadMeshCapture capture = new ItemQuadMeshCapture();
    private volatile List<CompiledRenderPass> passes = List.of();

    ItemPostCompositeReplay(PostCompositeGeometryRenderer renderer) {
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    void refresh(List<ScheduledRenderPass> scheduledPasses) {
        passes = List.copyOf(Objects.requireNonNull(scheduledPasses, "scheduledPasses")).stream()
                .map(ScheduledRenderPass::pass)
                .toList();
    }

    void capture(
            RenderType sourceType,
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance
    ) {
        if (!renderer.available()) {
            return;
        }
        try {
            renderer.add(capture.capture(
                    pose,
                    quad,
                    quadInstance,
                    sourceType,
                    passes
            ));
        } catch (RuntimeException exception) {
            renderer.disable("item", exception);
        }
    }

    void reset() {
        passes = List.of();
    }
}

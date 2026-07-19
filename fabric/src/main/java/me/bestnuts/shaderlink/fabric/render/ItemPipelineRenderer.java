package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

public final class ItemPipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final GeometryRenderTypeFactory renderTypes = new GeometryRenderTypeFactory("shaderlink_item_");
    private final RenderPassExecutionPolicy executionPolicy;
    private final @Nullable ItemPostCompositeReplay postCompositeReplay;
    private volatile List<ScheduledRenderPass> passes = List.of();

    public ItemPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this(pipelines, RenderPassExecutionPolicy.allowAll(), (ItemPostCompositeReplay) null);
    }

    public ItemPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this(pipelines, executionPolicy, (ItemPostCompositeReplay) null);
    }

    public ItemPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy,
            PostCompositeGeometryRenderer geometryRenderer
    ) {
        this(pipelines, executionPolicy, new ItemPostCompositeReplay(geometryRenderer));
    }

    private ItemPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy,
            @Nullable ItemPostCompositeReplay postCompositeReplay
    ) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
        this.postCompositeReplay = postCompositeReplay;
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ITEM);
        if (postCompositeReplay != null) {
            postCompositeReplay.refresh(passes);
        }
    }

    public void submit(
            ItemDisplayContext displayContext,
            RenderType originalType,
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance,
            Function<RenderType, VertexConsumer> consumerFactory
    ) {
        ItemDisplayContext context = Objects.requireNonNull(displayContext, "displayContext");
        if (!passes.isEmpty() && executionPolicy.replaysItemAfterComposite(context)) {
            requirePostCompositeReplay().capture(
                    context,
                    Objects.requireNonNull(originalType, "originalType"),
                    Objects.requireNonNull(pose, "pose"),
                    Objects.requireNonNull(quad, "quad"),
                    Objects.requireNonNull(quadInstance, "quadInstance")
            );
            RenderCompatibilityDiagnostics.instance().executedItem(context);
            return;
        }
        if (!executionPolicy.allowsItem(context)) {
            if (!passes.isEmpty()) {
                RenderCompatibilityDiagnostics.instance().skippedItem(
                        context,
                        RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON
                );
            }
            return;
        }

        for (ScheduledRenderPass scheduled : passes) {
            RenderType renderType = renderTypes.resolve(scheduled.pass(), originalType);
            if (renderType != null) {
                Objects.requireNonNull(consumerFactory.apply(renderType), "vertex consumer")
                        .putBakedQuad(
                                Objects.requireNonNull(pose, "pose"),
                                Objects.requireNonNull(quad, "quad"),
                                Objects.requireNonNull(quadInstance, "quadInstance")
                        );
                RenderCompatibilityDiagnostics.instance().executedItem(context);
            } else {
                RenderCompatibilityDiagnostics.instance().skippedItem(
                        context,
                        "original render type does not provide required bindings"
                );
            }
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
        if (postCompositeReplay != null) {
            postCompositeReplay.reset();
        }
    }

    private ItemPostCompositeReplay requirePostCompositeReplay() {
        if (postCompositeReplay == null) {
            throw new IllegalStateException("item post-composite replay is not configured");
        }
        return postCompositeReplay;
    }
}

package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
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
    private final ItemSelectorMatcher selector = new ItemSelectorMatcher();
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
        selector.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ITEM);
        if (postCompositeReplay != null) {
            postCompositeReplay.refresh(passes);
        }
    }

    public boolean submit(
            ItemDisplayContext displayContext,
            RenderType originalType,
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance,
            Function<RenderType, VertexConsumer> consumerFactory
    ) {
        ItemDisplayContext context = Objects.requireNonNull(displayContext, "displayContext");
        List<ScheduledRenderPass> matching = passes.stream()
                .filter(scheduled -> scheduled.pass().prepared().definition().itemSelectors().isEmpty()
                        || selector.matches(quad, pose, quadInstance, scheduled.pass().prepared().definition().itemSelectors()))
                .toList();
        boolean replaceOriginal = matching.stream()
                .anyMatch(scheduled -> scheduled.pass().prepared().definition().itemRenderMode() == ItemRenderMode.REPLACE);
        if (!matching.isEmpty() && executionPolicy.replaysItemAfterComposite(context)) {
            requirePostCompositeReplay().capture(
                    context,
                    Objects.requireNonNull(originalType, "originalType"),
                    Objects.requireNonNull(pose, "pose"),
                    Objects.requireNonNull(quad, "quad"),
                    Objects.requireNonNull(quadInstance, "quadInstance"),
                    matching.stream().map(ScheduledRenderPass::pass).toList()
            );
            RenderCompatibilityDiagnostics.instance().executedItem(context);
            return replaceOriginal;
        }
        if (!executionPolicy.allowsItem(context)) {
            if (!matching.isEmpty()) {
                RenderCompatibilityDiagnostics.instance().skippedItem(
                        context,
                        RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON
                );
            }
            return false;
        }

        boolean rendered = false;
        for (ScheduledRenderPass scheduled : matching) {
            RenderType renderType = renderTypes.resolve(scheduled.pass(), originalType);
            if (renderType != null) {
                Objects.requireNonNull(consumerFactory.apply(renderType), "vertex consumer")
                        .putBakedQuad(
                                Objects.requireNonNull(pose, "pose"),
                                Objects.requireNonNull(quad, "quad"),
                                Objects.requireNonNull(quadInstance, "quadInstance")
                        );
                RenderCompatibilityDiagnostics.instance().executedItem(context);
                rendered = true;
            } else {
                RenderCompatibilityDiagnostics.instance().skippedItem(
                        context,
                        "original render type does not provide required bindings"
                );
            }
        }
        return replaceOriginal && rendered;
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
        selector.clear();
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

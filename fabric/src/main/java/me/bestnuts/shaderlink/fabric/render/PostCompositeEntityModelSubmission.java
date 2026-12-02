package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

final class PostCompositeEntityModelSubmission implements EntityModelSubmission {

    private final EntityPostCompositeReplay replay;
    private final EntityPassSelection selection;
    private final boolean captureDepth;

    PostCompositeEntityModelSubmission(
            EntityPostCompositeReplay replay,
            List<ScheduledRenderPass> passes,
            boolean captureDepth
    ) {
        this.replay = Objects.requireNonNull(replay, "replay");
        this.selection = new EntityPassSelection(passes);
        this.captureDepth = captureDepth;
    }

    @Override
    public boolean replacesOriginal(PoseStack poseStack, int color) {
        return EntityPassSelection.replaces(selection.matching(poseStack, color));
    }

    @Override
    public <S> void submit(
            OrderedSubmitNodeCollector delegate,
            Model<? super S> model,
            S state,
            PoseStack poseStack,
            RenderType renderType,
            int light,
            int overlay,
            int color,
            @Nullable UvMapping uvMapping,
            int outlineColor
    ) {
        if (captureDepth) replay.captureDepth(model, state, poseStack, renderType, light, overlay, color, uvMapping);
        List<CompiledRenderPass> passes = selection.matching(poseStack, color).stream()
                .map(ScheduledRenderPass::pass)
                .toList();
        if (!passes.isEmpty()) replay.capture(model, state, poseStack, renderType, light, overlay, color, uvMapping, passes);
    }
}

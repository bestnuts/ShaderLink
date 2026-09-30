package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import java.util.List;
import java.util.Objects;

final class PostCompositeEntityModelSubmission implements EntityModelSubmission {

    private final EntityPostCompositeReplay replay;
    private final List<CompiledRenderPass> passes;
    private final boolean captureDepth;

    PostCompositeEntityModelSubmission(
            EntityPostCompositeReplay replay,
            List<ScheduledRenderPass> passes,
            boolean captureDepth
    ) {
        this.replay = Objects.requireNonNull(replay, "replay");
        this.passes = List.copyOf(Objects.requireNonNull(passes, "passes")).stream()
                .map(ScheduledRenderPass::pass)
                .toList();
        this.captureDepth = captureDepth;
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
            TextureAtlasSprite sprite,
            int outlineColor,
            ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        if (captureDepth) replay.captureDepth(model, state, poseStack, renderType, light, overlay, color, sprite, crumblingOverlay);
        if (!passes.isEmpty()) replay.capture(model, state, poseStack, renderType, light, overlay, color, sprite, crumblingOverlay, passes);
    }
}

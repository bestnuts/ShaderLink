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

final class ImmediateEntityModelSubmission implements EntityModelSubmission {

    private final List<ScheduledRenderPass> passes;
    private final GeometryRenderTypeFactory renderTypes;

    ImmediateEntityModelSubmission(
            List<ScheduledRenderPass> passes,
            GeometryRenderTypeFactory renderTypes
    ) {
        this.passes = List.copyOf(Objects.requireNonNull(passes, "passes"));
        this.renderTypes = Objects.requireNonNull(renderTypes, "renderTypes");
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
        for (ScheduledRenderPass scheduled : passes) {
            CompiledRenderPass pass = scheduled.pass();
            RenderType shaderLinkType = renderTypes.resolve(pass, renderType);
            if (shaderLinkType != null) {
                delegate.submitModel(
                        model,
                        state,
                        poseStack,
                        shaderLinkType,
                        light,
                        overlay,
                        color,
                        sprite,
                        outlineColor,
                        crumblingOverlay
                );
            }
        }
    }
}

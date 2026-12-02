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

final class ImmediateEntityModelSubmission implements EntityModelSubmission {

    private final EntityPassSelection selection;
    private final GeometryRenderTypeFactory renderTypes;

    ImmediateEntityModelSubmission(
            List<ScheduledRenderPass> passes,
            GeometryRenderTypeFactory renderTypes
    ) {
        this.selection = new EntityPassSelection(passes);
        this.renderTypes = Objects.requireNonNull(renderTypes, "renderTypes");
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
        for (ScheduledRenderPass scheduled : selection.matching(poseStack, color)) {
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
                        uvMapping,
                        outlineColor
                );
            }
        }
    }
}

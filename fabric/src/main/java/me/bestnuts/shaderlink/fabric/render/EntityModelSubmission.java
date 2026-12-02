package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.jspecify.annotations.Nullable;

interface EntityModelSubmission {

    /**
     * Whether a selected replace pass draws this model instead of Minecraft. Asked before the original
     * is submitted, so a pass that only adds to the model still draws after it.
     */
    boolean replacesOriginal(PoseStack poseStack, int color);

    <S> void submit(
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
    );
}

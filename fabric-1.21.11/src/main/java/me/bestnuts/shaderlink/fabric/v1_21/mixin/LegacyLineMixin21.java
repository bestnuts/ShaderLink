package me.bestnuts.shaderlink.fabric.v1_21.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.fabric.render.LegacyLineBridge21;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
abstract class LegacyLineMixin21 {

    @Unique private MultiBufferSource.BufferSource shaderlink$lineBuffers;
    @Unique private RenderType shaderlink$lineType;

    @Shadow private void renderHitOutline(
            com.mojang.blaze3d.vertex.PoseStack poseStack,
            VertexConsumer consumer,
            double cameraX,
            double cameraY,
            double cameraZ,
            BlockOutlineRenderState state,
            int color,
            float lineWidth
    ) {
        throw new AssertionError();
    }

    @Redirect(
            method = "renderBlockOutline",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
            )
    )
    private VertexConsumer shaderlink$captureLineType(MultiBufferSource.BufferSource buffers, RenderType renderType) {
        shaderlink$lineBuffers = buffers;
        shaderlink$lineType = renderType;
        return buffers.getBuffer(renderType);
    }

    @Redirect(
            method = "renderBlockOutline",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDLnet/minecraft/client/renderer/state/BlockOutlineRenderState;IF)V"
            )
    )
    private void shaderlink$renderLines(
            LevelRenderer renderer,
            com.mojang.blaze3d.vertex.PoseStack poseStack,
            VertexConsumer consumer,
            double cameraX,
            double cameraY,
            double cameraZ,
            BlockOutlineRenderState state,
            int color,
            float lineWidth
    ) {
        LegacyLineBridge21.render(
                shaderlink$lineBuffers,
                shaderlink$lineType,
                target -> renderHitOutline(poseStack, target, cameraX, cameraY, cameraZ, state, color, lineWidth)
        );
    }
}

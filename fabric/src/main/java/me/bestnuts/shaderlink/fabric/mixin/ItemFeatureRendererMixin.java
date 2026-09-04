package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkItemRenderBridge;
import me.bestnuts.shaderlink.fabric.mixin.accessor.RenderTypeFeatureRendererInvoker;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemFeatureRenderer.class)
abstract class ItemFeatureRendererMixin {

    @Redirect(
            method = "prepareMainSubmit",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBakedQuad(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/resources/model/geometry/BakedQuad;Lcom/mojang/blaze3d/vertex/QuadInstance;)V"
            )
    )
    private void shaderlink$submitItemGeometry(
            VertexConsumer original,
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance,
            ItemFeatureRenderer.Submit submit
    ) {
        RenderTypeFeatureRendererInvoker invoker = (RenderTypeFeatureRendererInvoker) this;
        boolean replaced = ShaderLinkItemRenderBridge.submit(
                submit.displayContext(),
                quad.materialInfo().itemRenderType(),
                pose,
                quad,
                quadInstance,
                invoker::shaderlink$getVertexBuilder
        );
        if (!replaced) invoker.shaderlink$getVertexBuilder(quad.materialInfo().itemRenderType()).putBakedQuad(pose, quad, quadInstance);
    }
}

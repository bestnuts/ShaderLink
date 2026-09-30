package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.render.ShaderLinkBlockRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkLineRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkRenderBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LevelRenderer.class, priority = 1100)
abstract class LevelRendererMixin {

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/joml/Matrix4fStack;popMatrix()Lorg/joml/Matrix4fStack;"
            )
    )
    private void shaderlink$captureWorldDepth(CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        ShaderLinkRenderBridge.captureGeometryDepth(minecraft.gameRenderer.mainRenderTarget());
    }

    @Redirect(
            method = "submitHitOutline",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitShapeOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/client/renderer/rendertype/RenderType;IFZ)V"
            )
    )
    private void shaderlink$submitLine(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            VoxelShape shape,
            RenderType renderType,
            int color,
            float lineWidth,
            boolean highPriority
    ) {
        ShaderLinkLineRenderBridge.submit(collector, poseStack, shape, renderType, color, lineWidth, highPriority);
    }

    @Inject(method = "prepareChunkRenders", at = @At("RETURN"))
    private void shaderlink$captureChunkDraws(
            Matrix4fc modelView,
            CallbackInfoReturnable<ChunkSectionsToRender> callback
    ) {
        ShaderLinkBlockRenderBridge.capture(
                callback.getReturnValue(),
                RenderSystem.getProjectionMatrixBuffer()
        );
    }
}

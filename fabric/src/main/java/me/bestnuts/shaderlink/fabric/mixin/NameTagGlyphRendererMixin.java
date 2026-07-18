package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.mixin.accessor.RenderTypeFeatureRendererInvoker;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkTextRenderBridge;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.feature.NameTagFeatureRenderer$GlyphRenderer")
abstract class NameTagGlyphRendererMixin {

    @Shadow
    @Final
    private NameTagFeatureRenderer this$0;

    @Shadow
    @Final
    private Matrix4f pose;

    @Shadow
    private int lightCoords;

    @Shadow
    private Font.DisplayMode displayMode;

    @Inject(method = "acceptRenderable", at = @At("TAIL"))
    private void shaderlink$submitTextGeometry(TextRenderable renderable, CallbackInfo callbackInfo) {
        RenderTypeFeatureRendererInvoker invoker = (RenderTypeFeatureRendererInvoker) this$0;
        ShaderLinkTextRenderBridge.submit(
                renderable,
                displayMode,
                pose,
                lightCoords,
                invoker::shaderlink$getVertexBuilder
        );
    }
}

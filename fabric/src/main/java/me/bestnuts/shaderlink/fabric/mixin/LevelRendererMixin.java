package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.render.ShaderLinkBlockRenderBridge;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {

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

package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkBlockRenderBridge;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkSectionsToRender.class)
abstract class ChunkSectionsToRenderMixin {

    @Inject(method = "renderGroup", at = @At("TAIL"))
    private void shaderlink$renderBlockPasses(
            ChunkSectionLayerGroup layerGroup,
            RenderPass commands,
            GpuSampler sampler,
            GpuTextureView atlas,
            boolean wireframe,
            CallbackInfo callbackInfo
    ) {
        if (!wireframe) {
            ShaderLinkBlockRenderBridge.renderGroup(
                    (ChunkSectionsToRender) (Object) this,
                    layerGroup,
                    commands,
                    sampler,
                    atlas
            );
        }
    }
}

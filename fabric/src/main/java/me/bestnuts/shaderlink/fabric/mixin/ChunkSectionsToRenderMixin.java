package me.bestnuts.shaderlink.fabric.mixin;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuSampler;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkBlockRenderBridge;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChunkSectionsToRender.class)
abstract class ChunkSectionsToRenderMixin {

    @Redirect(
            method = "renderGroup",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderPass;close()V",
                    ordinal = 0
            )
    )
    private void shaderlink$renderBlockPassesBeforeClose(
            RenderPass commands,
            ChunkSectionLayerGroup layerGroup,
            GpuSampler sampler
    ) {
        ShaderLinkBlockRenderBridge.renderGroup(
                (ChunkSectionsToRender) (Object) this,
                layerGroup,
                commands
        );
        commands.close();
    }
}

package me.bestnuts.shaderlink.fabric.v1_21.mixin;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuSampler;
import me.bestnuts.shaderlink.fabric.render.LegacyChunkBridge21;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChunkSectionsToRender.class)
abstract class LegacyChunkMixin21 {

    @Redirect(method = "renderGroup", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;close()V"))
    private void shaderlink$renderBlocks(RenderPass commands, ChunkSectionLayerGroup group, GpuSampler sampler) {
        LegacyChunkBridge21.render((ChunkSectionsToRender) (Object) this, group, sampler, commands);
        commands.close();
    }
}

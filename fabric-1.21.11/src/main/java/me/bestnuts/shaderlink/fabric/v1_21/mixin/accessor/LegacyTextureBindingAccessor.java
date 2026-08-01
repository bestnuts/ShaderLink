package me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor;

import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.Supplier;

@Mixin(targets = "net.minecraft.client.renderer.rendertype.RenderSetup$TextureBinding")
public interface LegacyTextureBindingAccessor {

    @Accessor("location")
    Identifier shaderlink$location();

    @Accessor("sampler")
    Supplier<GpuSampler> shaderlink$sampler();
}

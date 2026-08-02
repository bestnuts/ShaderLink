package me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SpriteContents.class)
public interface LegacySpriteContentsAccessor {

    @Accessor("originalImage")
    NativeImage shaderlink$image();
}

package me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor;

import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(RenderSetup.class)
public interface LegacyRenderSetupAccessor {

    @Accessor("textures")
    Map<String, Object> shaderlink$textures();

    @Accessor("useLightmap")
    boolean shaderlink$useLightmap();

    @Accessor("useOverlay")
    boolean shaderlink$useOverlay();

    @Accessor("affectsCrumbling")
    boolean shaderlink$affectsCrumbling();

    @Accessor("sortOnUpload")
    boolean shaderlink$sortOnUpload();

    @Accessor("layeringTransform")
    LayeringTransform shaderlink$layeringTransform();

    @Accessor("outputTarget")
    OutputTarget shaderlink$outputTarget();

    @Accessor("textureTransform")
    TextureTransform shaderlink$textureTransform();
}

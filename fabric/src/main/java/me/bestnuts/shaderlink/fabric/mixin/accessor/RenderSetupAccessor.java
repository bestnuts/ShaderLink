package me.bestnuts.shaderlink.fabric.mixin.accessor;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(RenderSetup.class)
public interface RenderSetupAccessor {

    @Accessor("pipeline")
    RenderPipeline shaderlink$pipeline();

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

    @Accessor("outlineProperty")
    RenderSetup.OutlineProperty shaderlink$outlineProperty();

    @Accessor("outlineTextureName")
    String shaderlink$outlineTextureName();

    @Accessor("forceSolidModelPhase")
    boolean shaderlink$forceSolidModelPhase();

    @Accessor("textureTransform")
    TextureTransform shaderlink$textureTransform();
}

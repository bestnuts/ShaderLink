package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

import java.util.Objects;

record ShaderLinkGuiElementRenderState(
        GuiElementRenderState delegate,
        RenderPipeline pipeline
) implements GuiElementRenderState {

    ShaderLinkGuiElementRenderState {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(pipeline, "pipeline");
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        delegate.buildVertices(Objects.requireNonNull(consumer, "consumer"));
    }

    @Override
    public TextureSetup textureSetup() {
        return delegate.textureSetup();
    }

    @Override
    public ScreenRectangle scissorArea() {
        return delegate.scissorArea();
    }

    @Override
    public ScreenRectangle bounds() {
        return delegate.bounds();
    }
}

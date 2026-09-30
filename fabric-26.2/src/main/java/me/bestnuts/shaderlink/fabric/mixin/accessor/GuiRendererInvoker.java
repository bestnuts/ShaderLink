package me.bestnuts.shaderlink.fabric.mixin.accessor;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiRenderer.class)
public interface GuiRendererInvoker {

    @Invoker("addElementToMesh")
    void shaderlink$addElementToMesh(GuiElementRenderState element);
}

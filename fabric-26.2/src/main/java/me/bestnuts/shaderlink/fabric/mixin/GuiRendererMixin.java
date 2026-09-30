package me.bestnuts.shaderlink.fabric.mixin;

import me.bestnuts.shaderlink.fabric.mixin.accessor.GuiRendererInvoker;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkGuiRenderBridge;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {

    @Inject(method = "addElementToMesh", at = @At("TAIL"))
    private void shaderlink$submitUiPasses(
            GuiElementRenderState element,
            CallbackInfo callbackInfo
    ) {
        GuiRendererInvoker invoker = (GuiRendererInvoker) this;
        ShaderLinkGuiRenderBridge.submit(element, invoker::shaderlink$addElementToMesh);
    }
}

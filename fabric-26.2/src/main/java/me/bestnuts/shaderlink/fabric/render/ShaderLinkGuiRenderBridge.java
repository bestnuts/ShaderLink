package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

public final class ShaderLinkGuiRenderBridge {

    private static volatile @Nullable GuiPipelineRenderer renderer;

    private ShaderLinkGuiRenderBridge() {
    }

    public static synchronized void install(GuiPipelineRenderer guiRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink GUI render bridge is already installed");
        }
        renderer = Objects.requireNonNull(guiRenderer, "guiRenderer");
    }

    public static void submit(
            GuiElementRenderState element,
            Consumer<GuiElementRenderState> submitter
    ) {
        GuiPipelineRenderer current = renderer;
        if (current != null && !(element instanceof ShaderLinkGuiElementRenderState)) {
            current.submit(element, submitter);
        }
    }

    public static synchronized void uninstall(GuiPipelineRenderer guiRenderer) {
        if (renderer == guiRenderer) {
            renderer = null;
        }
    }
}

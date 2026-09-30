package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;

public final class ShaderLinkTextRenderBridge {

    private static volatile @Nullable TextPipelineRenderer renderer;

    private ShaderLinkTextRenderBridge() {
    }

    public static synchronized void install(TextPipelineRenderer textRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink text render bridge is already installed");
        }
        renderer = Objects.requireNonNull(textRenderer, "textRenderer");
    }

    public static void submit(
            TextRenderable renderable,
            Font.DisplayMode displayMode,
            Matrix4fc pose,
            int lightCoords,
            Function<RenderType, VertexConsumer> consumerFactory
    ) {
        TextPipelineRenderer current = renderer;
        if (current != null) {
            current.submit(renderable, displayMode, pose, lightCoords, consumerFactory);
        }
    }

    public static synchronized void uninstall(TextPipelineRenderer textRenderer) {
        if (renderer == textRenderer) {
            renderer = null;
        }
    }
}

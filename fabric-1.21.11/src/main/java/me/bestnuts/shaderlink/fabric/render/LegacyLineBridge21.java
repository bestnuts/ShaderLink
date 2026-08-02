package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

public final class LegacyLineBridge21 {

    private static volatile @Nullable LegacyLinePipeline21 renderer;

    private LegacyLineBridge21() {
    }

    public static synchronized void install(LegacyLinePipeline21 value) {
        if (renderer != null) throw new IllegalStateException("Legacy line bridge is already installed");
        renderer = Objects.requireNonNull(value, "renderer");
    }

    public static void render(
            MultiBufferSource.BufferSource buffers,
            RenderType renderType,
            Consumer<VertexConsumer> draw
    ) {
        LegacyLinePipeline21 current = renderer;
        if (current == null) {
            draw.accept(buffers.getBuffer(renderType));
            return;
        }
        current.render(buffers, renderType, draw);
    }

    public static synchronized void uninstall(LegacyLinePipeline21 value) {
        if (renderer == value) renderer = null;
    }
}

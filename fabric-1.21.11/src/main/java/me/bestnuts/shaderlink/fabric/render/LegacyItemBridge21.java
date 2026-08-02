package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class LegacyItemBridge21 {

    private static volatile @Nullable LegacyItemPipeline21 renderer;

    private LegacyItemBridge21() {
    }

    public static synchronized void install(LegacyItemPipeline21 value) {
        if (renderer != null) throw new IllegalStateException("Legacy item bridge is already installed");
        renderer = Objects.requireNonNull(value, "renderer");
    }

    public static void render(SubmitNodeCollection submits, MultiBufferSource.BufferSource buffers) {
        LegacyItemPipeline21 current = renderer;
        if (current != null) current.render(submits, buffers);
    }

    public static void prepare(SubmitNodeCollection submits, MultiBufferSource.BufferSource buffers) {
        LegacyItemPipeline21 current = renderer;
        if (current != null) current.prepare(submits, buffers);
    }

    public static void beginFrame() {
        LegacyItemPipeline21 current = renderer;
        if (current != null) current.beginFrame();
    }

    public static void renderAfterComposite() {
        LegacyItemPipeline21 current = renderer;
        if (current != null) current.renderAfterComposite();
    }

    public static synchronized void uninstall(LegacyItemPipeline21 value) {
        if (renderer == value) renderer = null;
    }
}

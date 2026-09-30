package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.SubmitNodeCollector;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkEntityRenderBridge {

    private static volatile @Nullable EntityPipelineRenderer renderer;

    private ShaderLinkEntityRenderBridge() {
    }

    public static synchronized void install(EntityPipelineRenderer entityRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink entity render bridge is already installed");
        }
        renderer = Objects.requireNonNull(entityRenderer, "entityRenderer");
    }

    public static SubmitNodeCollector intercept(SubmitNodeCollector collector) {
        return intercept(collector, false);
    }

    public static SubmitNodeCollector intercept(SubmitNodeCollector collector, boolean captureAvatarDepth) {
        EntityPipelineRenderer current = renderer;
        return current == null ? collector : current.intercept(collector, captureAvatarDepth);
    }

    public static synchronized void uninstall(EntityPipelineRenderer entityRenderer) {
        if (renderer == entityRenderer) {
            renderer = null;
        }
    }
}

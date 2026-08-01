package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.SubmitNodeCollector;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class LegacyEntityBridge21 {

    private static volatile @Nullable LegacyEntityPipeline21 renderer;

    private LegacyEntityBridge21() {
    }

    public static synchronized void install(LegacyEntityPipeline21 value) {
        if (renderer != null) throw new IllegalStateException("Legacy entity bridge is already installed");
        renderer = Objects.requireNonNull(value, "renderer");
    }

    public static SubmitNodeCollector intercept(SubmitNodeCollector collector) {
        LegacyEntityPipeline21 current = renderer;
        return current == null ? collector : current.intercept(collector);
    }

    public static synchronized void uninstall(LegacyEntityPipeline21 value) {
        if (renderer == value) renderer = null;
    }
}

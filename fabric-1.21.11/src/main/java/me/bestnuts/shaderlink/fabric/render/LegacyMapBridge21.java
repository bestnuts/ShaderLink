package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class LegacyMapBridge21 {

    private static volatile @Nullable LegacyMapPipeline21 renderer;

    private LegacyMapBridge21() {
    }

    public static synchronized void install(LegacyMapPipeline21 value) {
        if (renderer != null) throw new IllegalStateException("Legacy map bridge is already installed");
        renderer = Objects.requireNonNull(value, "renderer");
    }

    public static void submit(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType renderType,
            SubmitNodeCollector.CustomGeometryRenderer geometry
    ) {
        LegacyMapPipeline21 current = renderer;
        if (current == null) {
            collector.submitCustomGeometry(poseStack, renderType, geometry);
            return;
        }
        current.submit(collector, poseStack, renderType, geometry);
    }

    public static void beginFrame() {
        LegacyMapPipeline21 current = renderer;
        if (current != null) current.beginFrame();
    }

    public static void renderAfterComposite() {
        LegacyMapPipeline21 current = renderer;
        if (current != null) current.renderAfterComposite();
    }

    public static synchronized void uninstall(LegacyMapPipeline21 value) {
        if (renderer == value) renderer = null;
    }
}

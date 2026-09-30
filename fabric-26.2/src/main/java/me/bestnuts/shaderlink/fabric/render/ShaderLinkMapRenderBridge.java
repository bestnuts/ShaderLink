package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkMapRenderBridge {

    private static volatile @Nullable MapPipelineRenderer renderer;

    private ShaderLinkMapRenderBridge() {
    }

    public static synchronized void install(MapPipelineRenderer value) {
        if (renderer != null) throw new IllegalStateException("ShaderLink map render bridge is already installed");
        renderer = Objects.requireNonNull(value, "renderer");
    }

    public static void submit(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType renderType,
            SubmitNodeCollector.CustomGeometryRenderer geometry
    ) {
        MapPipelineRenderer current = renderer;
        if (current == null) {
            collector.submitCustomGeometry(poseStack, renderType, geometry);
            return;
        }
        current.submit(collector, poseStack, renderType, geometry);
    }

    public static synchronized void uninstall(MapPipelineRenderer value) {
        if (renderer == value) renderer = null;
    }
}

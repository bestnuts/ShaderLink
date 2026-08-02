package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkLineRenderBridge {

    private static volatile @Nullable LinePipelineRenderer renderer;

    private ShaderLinkLineRenderBridge() {
    }

    public static synchronized void install(LinePipelineRenderer value) {
        if (renderer != null) throw new IllegalStateException("ShaderLink line render bridge is already installed");
        renderer = Objects.requireNonNull(value, "renderer");
    }

    public static void submit(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            VoxelShape shape,
            RenderType renderType,
            int color,
            float lineWidth,
            boolean highPriority
    ) {
        LinePipelineRenderer current = renderer;
        if (current == null) {
            collector.submitShapeOutline(poseStack, shape, renderType, color, lineWidth, highPriority);
            return;
        }
        current.submit(collector, poseStack, shape, renderType, color, lineWidth, highPriority);
    }

    public static synchronized void uninstall(LinePipelineRenderer value) {
        if (renderer == value) renderer = null;
    }
}

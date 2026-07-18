package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.item.ItemDisplayContext;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;

public final class ShaderLinkItemRenderBridge {

    private static volatile @Nullable ItemPipelineRenderer renderer;

    private ShaderLinkItemRenderBridge() {
    }

    public static synchronized void install(ItemPipelineRenderer itemRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink item render bridge is already installed");
        }
        renderer = Objects.requireNonNull(itemRenderer, "itemRenderer");
    }

    public static void submit(
            ItemDisplayContext displayContext,
            RenderType originalType,
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance,
            Function<RenderType, VertexConsumer> consumerFactory
    ) {
        ItemPipelineRenderer current = renderer;
        if (current != null) {
            current.submit(displayContext, originalType, pose, quad, quadInstance, consumerFactory);
        }
    }

    public static synchronized void uninstall(ItemPipelineRenderer itemRenderer) {
        if (renderer == itemRenderer) {
            renderer = null;
        }
    }
}

package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

public final class FabricLevelRenderAdapter {

    private FabricLevelRenderAdapter() {
    }

    public static void register() {
        LevelRenderEvents.START_MAIN.register(context -> render(
                WorldRenderStage.AFTER_SKY,
                context.gameRenderer().mainRenderTarget()
        ));
        LevelRenderEvents.AFTER_OPAQUE_TERRAIN.register(context -> {
            ShaderLinkBlockRenderBridge.prepareDepth(context.gameRenderer().mainRenderTarget());
            ShaderLinkBlockRenderBridge.renderOpaque();
            render(
                    WorldRenderStage.AFTER_OPAQUE_TERRAIN,
                    context.gameRenderer().mainRenderTarget()
            );
        });
        LevelRenderEvents.AFTER_TRANSLUCENT_TERRAIN.register(context -> {
            ShaderLinkBlockRenderBridge.renderTranslucent();
            render(
                    WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN,
                    context.gameRenderer().mainRenderTarget()
            );
        });
    }

    private static void render(
            WorldRenderStage worldStage,
            RenderTarget target
    ) {
        ShaderLinkRenderBridge.renderTerrain(worldStage, target);
    }
}

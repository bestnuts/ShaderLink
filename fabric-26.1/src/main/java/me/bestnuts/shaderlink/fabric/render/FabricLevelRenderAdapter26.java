package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;

public final class FabricLevelRenderAdapter26 {

    private FabricLevelRenderAdapter26() {
    }

    public static void register() {
        LevelRenderEvents.START_MAIN.register(context -> render(WorldRenderStage.AFTER_SKY));
        LevelRenderEvents.AFTER_OPAQUE_TERRAIN.register(context -> render(WorldRenderStage.AFTER_OPAQUE_TERRAIN));
        LevelRenderEvents.AFTER_TRANSLUCENT_TERRAIN.register(context -> render(WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN));
    }

    private static void render(WorldRenderStage stage) {
        ShaderLinkRenderBridge26.render(stage, Minecraft.getInstance().getMainRenderTarget());
    }
}

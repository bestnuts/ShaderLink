package me.bestnuts.shaderlink.api.pipeline;

import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.Set;

public enum RenderPassType {
    FULLSCREEN(RenderExecutionKind.POST_PROCESS),
    TERRAIN(
            RenderExecutionKind.WORLD_STAGE,
            WorldRenderStage.AFTER_OPAQUE_TERRAIN,
            WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN
    ),
    BLOCK(RenderExecutionKind.GEOMETRY),
    ENTITY(RenderExecutionKind.GEOMETRY),
    ITEM(RenderExecutionKind.GEOMETRY),
    PARTICLE(RenderExecutionKind.GEOMETRY),
    LINE(RenderExecutionKind.GEOMETRY),
    MAP(RenderExecutionKind.GEOMETRY),
    SKY(RenderExecutionKind.WORLD_STAGE, WorldRenderStage.AFTER_SKY),
    STARS(RenderExecutionKind.WORLD_STAGE, WorldRenderStage.AFTER_SKY),
    CLOUDS(RenderExecutionKind.WORLD_STAGE, WorldRenderStage.WORLD_END),
    GUI(RenderExecutionKind.UI),
    GUI_TEXTURED(RenderExecutionKind.UI),
    TEXT(RenderExecutionKind.UI);

    private final RenderExecutionKind executionKind;
    private final @Nullable WorldRenderStage defaultWorldStage;
    private final Set<WorldRenderStage> worldStages;

    RenderPassType(RenderExecutionKind executionKind, WorldRenderStage... worldStages) {
        this.executionKind = executionKind;
        this.worldStages = Set.of(worldStages);
        this.defaultWorldStage = worldStages.length == 0 ? null : worldStages[0];
    }

    public RenderExecutionKind executionKind() {
        return executionKind;
    }

    public Optional<WorldRenderStage> worldStage() {
        return Optional.ofNullable(defaultWorldStage);
    }

    public Set<WorldRenderStage> worldStages() {
        return worldStages;
    }

    public boolean supports(WorldRenderStage stage) {
        return worldStages.contains(stage);
    }
}

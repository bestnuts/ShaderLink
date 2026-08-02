package me.bestnuts.shaderlink.api.pipeline;

import me.bestnuts.shaderlink.api.shader.ShaderProgram;

import java.util.Optional;
import java.util.List;

public interface RenderPass {

    String name();

    RenderPassType type();

    Optional<WorldRenderStage> worldStage();

    ShaderProgram program();

    BlendMode blendMode();

    RenderState renderState();

    default List<ItemSelector> itemSelectors() {
        return List.of();
    }

    default ItemRenderMode itemRenderMode() {
        return ItemRenderMode.OVERLAY;
    }

    int priority();
}

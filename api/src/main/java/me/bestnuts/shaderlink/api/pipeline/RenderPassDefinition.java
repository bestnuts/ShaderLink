package me.bestnuts.shaderlink.api.pipeline;

import me.bestnuts.shaderlink.api.shader.ShaderProgram;

import java.util.Objects;
import java.util.Optional;
import java.util.List;

public record RenderPassDefinition(
        String name,
        RenderPassType type,
        Optional<WorldRenderStage> worldStage,
        ShaderProgram program,
        BlendMode blendMode,
        RenderState renderState,
        List<ItemSelector> itemSelectors,
        ItemRenderMode itemRenderMode,
        int priority
) implements RenderPass {

    public RenderPassDefinition(
            String name,
            RenderPassType type,
            ShaderProgram program,
            BlendMode blendMode,
            int priority
    ) {
        this(
                name,
                type,
                Objects.requireNonNull(type, "type").worldStage(),
                program,
                blendMode,
                RenderState.defaults(type),
                List.of(),
                ItemRenderMode.OVERLAY,
                priority
        );
    }

    public RenderPassDefinition(
            String name,
            RenderPassType type,
            Optional<WorldRenderStage> worldStage,
            ShaderProgram program,
            BlendMode blendMode,
            int priority
    ) {
        this(name, type, worldStage, program, blendMode, RenderState.defaults(type), List.of(), ItemRenderMode.OVERLAY, priority);
    }

    public RenderPassDefinition(
            String name,
            RenderPassType type,
            Optional<WorldRenderStage> worldStage,
            ShaderProgram program,
            BlendMode blendMode,
            RenderState renderState,
            int priority
    ) {
        this(name, type, worldStage, program, blendMode, renderState, List.of(), ItemRenderMode.OVERLAY, priority);
    }

    public RenderPassDefinition(
            String name,
            RenderPassType type,
            Optional<WorldRenderStage> worldStage,
            ShaderProgram program,
            BlendMode blendMode,
            RenderState renderState,
            List<ItemSelector> itemSelectors,
            int priority
    ) {
        this(name, type, worldStage, program, blendMode, renderState, itemSelectors, ItemRenderMode.OVERLAY, priority);
    }

    public RenderPassDefinition {
        name = requireName(name);
        Objects.requireNonNull(type, "type");
        worldStage = Objects.requireNonNull(worldStage, "worldStage");
        Objects.requireNonNull(program, "program");
        Objects.requireNonNull(blendMode, "blendMode");
        Objects.requireNonNull(renderState, "renderState");
        itemSelectors = List.copyOf(Objects.requireNonNull(itemSelectors, "itemSelectors"));
        Objects.requireNonNull(itemRenderMode, "itemRenderMode");
        validateStage(type, worldStage);
        validateBlockLayers(type, renderState);
        validateDepthState(type, renderState);
        if (type == RenderPassType.PARTICLE) {
            if (!itemSelectors.stream().allMatch(RenderPassDefinition::vertexColorOnly)) {
                throw new IllegalArgumentException("PARTICLE selectors only support vertex_color");
            }
        } else if (type == RenderPassType.ENTITY) {
            if (!itemSelectors.stream().allMatch(RenderPassDefinition::withoutTextureMarker)) {
                throw new IllegalArgumentException("ENTITY selectors do not support texture_marker");
            }
        } else if (type != RenderPassType.ITEM && !itemSelectors.isEmpty()) {
            throw new IllegalArgumentException("selectors are only supported for ITEM, ENTITY and PARTICLE");
        }
        if (type != RenderPassType.ITEM && type != RenderPassType.ENTITY && type != RenderPassType.PARTICLE
                && itemRenderMode != ItemRenderMode.OVERLAY) {
            throw new IllegalArgumentException("render mode is only supported for ITEM, ENTITY and PARTICLE");
        }
    }

    /**
     * Entity models are selected when they are submitted, before their vertices exist, so a selector
     * cannot read the texture under them.
     */
    private static boolean withoutTextureMarker(ItemSelector selector) {
        return switch (selector) {
            case ItemTextureMarker ignored -> false;
            case ItemSelectorGroup group -> group.selectors().stream().allMatch(RenderPassDefinition::withoutTextureMarker);
            default -> true;
        };
    }

    private static boolean vertexColorOnly(ItemSelector selector) {
        return switch (selector) {
            case ItemVertexColor ignored -> true;
            case ItemSelectorGroup group -> group.selectors().stream().allMatch(RenderPassDefinition::vertexColorOnly);
            default -> false;
        };
    }

    private static void validateDepthState(RenderPassType type, RenderState state) {
        if (type.executionKind() == RenderExecutionKind.GEOMETRY) {
            return;
        }
        if (state.depthTest() != DepthTest.ALWAYS || state.depthWrite()) {
            throw new IllegalArgumentException("depth state is only configurable for geometry render types");
        }
    }

    private static void validateBlockLayers(RenderPassType type, RenderState state) {
        if (type == RenderPassType.BLOCK && state.blockLayers().isEmpty()) {
            throw new IllegalArgumentException("blockLayers must not be empty for BLOCK");
        }
        if (type != RenderPassType.BLOCK && !state.blockLayers().isEmpty()) {
            throw new IllegalArgumentException("blockLayers are only supported for BLOCK");
        }
    }

    private static void validateStage(RenderPassType type, Optional<WorldRenderStage> stage) {
        if (type.executionKind() == RenderExecutionKind.WORLD_STAGE) {
            WorldRenderStage worldStage = stage.orElseThrow(
                    () -> new IllegalArgumentException("worldStage is required for " + type)
            );
            if (!type.supports(worldStage)) {
                throw new IllegalArgumentException(type + " does not support world stage " + worldStage);
            }
            return;
        }
        if (stage.isPresent()) {
            throw new IllegalArgumentException("worldStage is not supported for " + type);
        }
    }

    private static String requireName(String value) {
        String name = Objects.requireNonNull(value, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return name;
    }
}

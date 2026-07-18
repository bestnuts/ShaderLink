package me.bestnuts.shaderlink.api.pipeline;

import java.util.Objects;
import java.util.Set;

public record RenderState(
        DepthTest depthTest,
        boolean depthWrite,
        boolean cull,
        ColorWriteMask colorWrite,
        Set<BlockRenderLayer> blockLayers
) {

    public RenderState {
        Objects.requireNonNull(depthTest, "depthTest");
        Objects.requireNonNull(colorWrite, "colorWrite");
        blockLayers = Set.copyOf(Objects.requireNonNull(blockLayers, "blockLayers"));
    }

    public static RenderState defaults(RenderPassType type) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        if (passType == RenderPassType.BLOCK) {
            return new RenderState(
                    DepthTest.GREATER_EQUAL,
                    false,
                    false,
                    ColorWriteMask.RGBA,
                    Set.of(BlockRenderLayer.values())
            );
        }
        if (passType.executionKind() == RenderExecutionKind.GEOMETRY) {
            return new RenderState(DepthTest.GREATER_EQUAL, false, false, ColorWriteMask.RGBA, Set.of());
        }
        ColorWriteMask colorWrite = passType.executionKind() == RenderExecutionKind.WORLD_STAGE
                ? ColorWriteMask.RGB
                : ColorWriteMask.RGBA;
        return new RenderState(DepthTest.ALWAYS, false, false, colorWrite, Set.of());
    }
}

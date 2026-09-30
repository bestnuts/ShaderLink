package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import me.bestnuts.shaderlink.api.pipeline.RenderExecutionKind;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;

import java.util.Objects;

final class MinecraftDepthStencilStateFactory {

    DepthStencilState geometry(RenderPassType type, DepthTest depthTest, boolean depthWrite) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        if (passType.executionKind() != RenderExecutionKind.GEOMETRY) {
            throw new IllegalArgumentException(passType + " is not a geometry render type");
        }
        return uiGeometry(depthTest, depthWrite);
    }

    DepthStencilState uiGeometry(DepthTest depthTest, boolean depthWrite) {
        return new DepthStencilState(compare(Objects.requireNonNull(depthTest, "depthTest")), depthWrite);
    }

    private CompareOp compare(DepthTest depthTest) {
        return switch (depthTest) {
            case ALWAYS -> CompareOp.ALWAYS_PASS;
            case LESS -> CompareOp.LESS_THAN;
            case LESS_EQUAL -> CompareOp.LESS_THAN_OR_EQUAL;
            case EQUAL -> CompareOp.EQUAL;
            case NOT_EQUAL -> CompareOp.NOT_EQUAL;
            case GREATER_EQUAL -> CompareOp.GREATER_THAN_OR_EQUAL;
            case GREATER -> CompareOp.GREATER_THAN;
            case NEVER -> CompareOp.NEVER_PASS;
        };
    }
}

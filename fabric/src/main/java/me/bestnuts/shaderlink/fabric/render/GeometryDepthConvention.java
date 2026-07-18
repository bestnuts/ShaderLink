package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.DepthTest;

import java.util.Objects;

public enum GeometryDepthConvention {
    REVERSED,
    STANDARD;

    DepthTest adapt(DepthTest depthTest) {
        DepthTest test = Objects.requireNonNull(depthTest, "depthTest");
        if (this == REVERSED) {
            return test;
        }
        return switch (test) {
            case LESS -> DepthTest.GREATER;
            case LESS_EQUAL -> DepthTest.GREATER_EQUAL;
            case GREATER_EQUAL -> DepthTest.LESS_EQUAL;
            case GREATER -> DepthTest.LESS;
            default -> test;
        };
    }

    double farDepthRange() {
        return this == STANDARD ? 0.9999 : 1.0;
    }

}

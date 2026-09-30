package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.DepthTest;

import java.util.Objects;

public enum GeometryDepthConvention {
    REVERSED(0.0, 1.0),
    STANDARD(0.0, 1.0);

    private final double rangeNear;
    private final double rangeFar;

    GeometryDepthConvention(double rangeNear, double rangeFar) {
        this.rangeNear = rangeNear;
        this.rangeFar = rangeFar;
    }

    /**
     * The host supplies the projection along with the depth buffer, so clip depth already matches the
     * buffer and the range stays identity. Only the comparison is adapted.
     */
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

    double rangeNear() {
        return rangeNear;
    }

    double rangeFar() {
        return rangeFar;
    }

}

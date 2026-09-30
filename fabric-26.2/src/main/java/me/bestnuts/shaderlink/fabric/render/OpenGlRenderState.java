package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.ColorWriteMask;
import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import me.bestnuts.shaderlink.api.pipeline.RenderState;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.Objects;

final class OpenGlRenderState {

    private OpenGlRenderState() {
    }

    static void configureFullscreen(BlendMode blendMode, ColorWriteMask colorWrite) {
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        configureBlend(blendMode);
        configureColorWrite(colorWrite);
    }

    static void configureGeometry(
            BlendMode blendMode,
            RenderState renderState,
            GeometryDepthConvention depthConvention,
            boolean depthBias
    ) {
        RenderState state = Objects.requireNonNull(renderState, "renderState");
        GeometryDepthConvention convention = Objects.requireNonNull(depthConvention, "depthConvention");
        DepthTest depthTest = convention.adapt(state.depthTest());
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthRange(convention.rangeNear(), convention.rangeFar());
        GL11.glDepthFunc(depthFunction(depthTest));
        GL11.glDepthMask(state.depthWrite());
        configureDepthBias(depthTest, depthBias);
        setEnabled(GL11.GL_CULL_FACE, state.cull());
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        configureBlend(blendMode);
        configureColorWrite(state.colorWrite());
    }

    private static void configureDepthBias(DepthTest depthTest, boolean enabled) {
        if (!enabled) {
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            return;
        }
        switch (depthTest) {
            case GREATER, GREATER_EQUAL -> {
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glPolygonOffset(1.0f, 16.0f);
            }
            case LESS, LESS_EQUAL -> {
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glPolygonOffset(-1.0f, -16.0f);
            }
            default -> GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        }
    }

    private static int depthFunction(DepthTest depthTest) {
        return switch (Objects.requireNonNull(depthTest, "depthTest")) {
            case ALWAYS -> GL11.GL_ALWAYS;
            case LESS -> GL11.GL_LESS;
            case LESS_EQUAL -> GL11.GL_LEQUAL;
            case EQUAL -> GL11.GL_EQUAL;
            case NOT_EQUAL -> GL11.GL_NOTEQUAL;
            case GREATER_EQUAL -> GL11.GL_GEQUAL;
            case GREATER -> GL11.GL_GREATER;
            case NEVER -> GL11.GL_NEVER;
        };
    }

    private static void configureBlend(BlendMode mode) {
        BlendMode blendMode = Objects.requireNonNull(mode, "mode");
        if (blendMode == BlendMode.OPAQUE) {
            GL11.glDisable(GL11.GL_BLEND);
            return;
        }
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendEquation(GL14.GL_FUNC_ADD);
        switch (blendMode) {
            case ALPHA -> GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            case ADD -> GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            case MULTIPLY -> GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_ZERO);
            case SCREEN -> GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_COLOR);
            case OPAQUE -> throw new IllegalStateException("Opaque blend mode was already handled");
        }
    }

    private static void configureColorWrite(ColorWriteMask mask) {
        switch (Objects.requireNonNull(mask, "mask")) {
            case NONE -> GL11.glColorMask(false, false, false, false);
            case RGB -> GL11.glColorMask(true, true, true, false);
            case RGBA -> GL11.glColorMask(true, true, true, true);
        }
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }
}

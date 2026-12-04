package me.bestnuts.shaderlink.fabric.render;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

final class OpenGlStateSnapshot {

    private final int program;
    private final int vertexArray;
    private final int drawFramebuffer;
    private final int readFramebuffer;
    private final int[] viewport;
    private final boolean blend;
    private final int blendSourceRgb;
    private final int blendDestinationRgb;
    private final int blendSourceAlpha;
    private final int blendDestinationAlpha;
    private final int blendEquationRgb;
    private final int blendEquationAlpha;
    private final boolean depthTest;
    private final int depthFunction;
    private final boolean depthMask;
    private final double[] depthRange;
    private final boolean polygonOffsetFill;
    private final float polygonOffsetFactor;
    private final float polygonOffsetUnits;
    private final boolean cull;
    private final boolean scissor;
    private final boolean[] colorMask;
    private final int activeTexture;
    private final int uniformBuffer;
    private final int arrayBuffer;
    private final List<TextureUnitState> textureUnits;
    private final List<UniformBufferState> uniformBuffers;

    private OpenGlStateSnapshot(
            int program,
            int vertexArray,
            int drawFramebuffer,
            int readFramebuffer,
            int[] viewport,
            boolean blend,
            int blendSourceRgb,
            int blendDestinationRgb,
            int blendSourceAlpha,
            int blendDestinationAlpha,
            int blendEquationRgb,
            int blendEquationAlpha,
            boolean depthTest,
            int depthFunction,
            boolean depthMask,
            double[] depthRange,
            boolean polygonOffsetFill,
            float polygonOffsetFactor,
            float polygonOffsetUnits,
            boolean cull,
            boolean scissor,
            boolean[] colorMask,
            int activeTexture,
            int uniformBuffer,
            int arrayBuffer,
            List<TextureUnitState> textureUnits,
            List<UniformBufferState> uniformBuffers
    ) {
        this.program = program;
        this.vertexArray = vertexArray;
        this.drawFramebuffer = drawFramebuffer;
        this.readFramebuffer = readFramebuffer;
        this.viewport = viewport;
        this.blend = blend;
        this.blendSourceRgb = blendSourceRgb;
        this.blendDestinationRgb = blendDestinationRgb;
        this.blendSourceAlpha = blendSourceAlpha;
        this.blendDestinationAlpha = blendDestinationAlpha;
        this.blendEquationRgb = blendEquationRgb;
        this.blendEquationAlpha = blendEquationAlpha;
        this.depthTest = depthTest;
        this.depthFunction = depthFunction;
        this.depthMask = depthMask;
        this.depthRange = depthRange;
        this.polygonOffsetFill = polygonOffsetFill;
        this.polygonOffsetFactor = polygonOffsetFactor;
        this.polygonOffsetUnits = polygonOffsetUnits;
        this.cull = cull;
        this.scissor = scissor;
        this.colorMask = colorMask;
        this.activeTexture = activeTexture;
        this.uniformBuffer = uniformBuffer;
        this.arrayBuffer = arrayBuffer;
        this.textureUnits = textureUnits;
        this.uniformBuffers = uniformBuffers;
    }

    static OpenGlStateSnapshot capture(int textureUnitCount, int uniformBufferCount) {
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        List<TextureUnitState> textureUnits = captureTextures(textureUnitCount, activeTexture);
        List<UniformBufferState> uniformBuffers = captureUniformBuffers(uniformBufferCount);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer viewport = stack.mallocInt(4);
            ByteBuffer colorMask = stack.malloc(4);
            DoubleBuffer depthRange = stack.mallocDouble(2);
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, colorMask);
            GL11.glGetDoublev(GL11.GL_DEPTH_RANGE, depthRange);
            return new OpenGlStateSnapshot(
                    GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM),
                    GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING),
                    GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING),
                    GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),
                    new int[]{viewport.get(0), viewport.get(1), viewport.get(2), viewport.get(3)},
                    GL11.glIsEnabled(GL11.GL_BLEND),
                    GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),
                    GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),
                    GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),
                    GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA),
                    GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB),
                    GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA),
                    GL11.glIsEnabled(GL11.GL_DEPTH_TEST),
                    GL11.glGetInteger(GL11.GL_DEPTH_FUNC),
                    GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK),
                    new double[]{depthRange.get(0), depthRange.get(1)},
                    GL11.glIsEnabled(GL11.GL_POLYGON_OFFSET_FILL),
                    GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_FACTOR),
                    GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_UNITS),
                    GL11.glIsEnabled(GL11.GL_CULL_FACE),
                    GL11.glIsEnabled(GL11.GL_SCISSOR_TEST),
                    new boolean[]{
                            colorMask.get(0) != 0,
                            colorMask.get(1) != 0,
                            colorMask.get(2) != 0,
                            colorMask.get(3) != 0
                    },
                    activeTexture,
                    GL11.glGetInteger(GL31.GL_UNIFORM_BUFFER_BINDING),
                    GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING),
                    textureUnits,
                    uniformBuffers
            );
        }
    }

    void restore() {
        restoreTextures();
        restoreUniformBuffers();
        GL20.glUseProgram(program);
        GL30.glBindVertexArray(vertexArray);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, arrayBuffer);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
        GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        setEnabled(GL11.GL_BLEND, blend);
        GL14.glBlendFuncSeparate(
                blendSourceRgb,
                blendDestinationRgb,
                blendSourceAlpha,
                blendDestinationAlpha
        );
        GL20.glBlendEquationSeparate(blendEquationRgb, blendEquationAlpha);
        setEnabled(GL11.GL_DEPTH_TEST, depthTest);
        GL11.glDepthFunc(depthFunction);
        GL11.glDepthMask(depthMask);
        GL11.glDepthRange(depthRange[0], depthRange[1]);
        setEnabled(GL11.GL_POLYGON_OFFSET_FILL, polygonOffsetFill);
        GL11.glPolygonOffset(polygonOffsetFactor, polygonOffsetUnits);
        setEnabled(GL11.GL_CULL_FACE, cull);
        setEnabled(GL11.GL_SCISSOR_TEST, scissor);
        GL11.glColorMask(colorMask[0], colorMask[1], colorMask[2], colorMask[3]);
        GL13.glActiveTexture(activeTexture);
    }

    private static List<TextureUnitState> captureTextures(int count, int activeTexture) {
        List<TextureUnitState> states = new ArrayList<>(count);
        for (int unit = 0; unit < count; unit++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            // SAMPLER_BINDING is state of the active texture unit, not an indexed binding. Some drivers
            // accept the indexed query, but AMD and Intel follow the specification and reject it.
            states.add(new TextureUnitState(
                    unit,
                    GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D),
                    GL11.glGetInteger(GL33.GL_SAMPLER_BINDING)
            ));
        }
        GL13.glActiveTexture(activeTexture);
        return List.copyOf(states);
    }

    private static List<UniformBufferState> captureUniformBuffers(int count) {
        List<UniformBufferState> states = new ArrayList<>(count);
        for (int binding = 0; binding < count; binding++) {
            states.add(new UniformBufferState(
                    binding,
                    GL30.glGetIntegeri(GL31.GL_UNIFORM_BUFFER_BINDING, binding),
                    GL32.glGetInteger64i(GL31.GL_UNIFORM_BUFFER_START, binding),
                    GL32.glGetInteger64i(GL31.GL_UNIFORM_BUFFER_SIZE, binding)
            ));
        }
        return List.copyOf(states);
    }

    private void restoreTextures() {
        for (TextureUnitState state : textureUnits) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + state.unit());
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, state.texture());
            GL33.glBindSampler(state.unit(), state.sampler());
        }
    }

    private void restoreUniformBuffers() {
        for (UniformBufferState state : uniformBuffers) {
            if (state.buffer() == 0) {
                GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, state.binding(), 0);
            } else if (state.size() > 0) {
                GL30.glBindBufferRange(
                        GL31.GL_UNIFORM_BUFFER,
                        state.binding(),
                        state.buffer(),
                        state.offset(),
                        state.size()
                );
            } else {
                GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, state.binding(), state.buffer());
            }
        }
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, uniformBuffer);
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    private record TextureUnitState(int unit, int texture, int sampler) {
    }

    private record UniformBufferState(int binding, int buffer, long offset, long size) {
    }
}

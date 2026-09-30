package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import org.jspecify.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class MinecraftUniformBufferResolver implements UniformBufferResolver {

    private static final Method MODEL_VIEW = modelViewMethod();
    private static final Method WRITE_TRANSFORM = writeTransformMethod();

    @Override
    public @Nullable GpuBufferSlice resolve(String name) {
        return switch (name) {
            case "Globals" -> slice(RenderSystem.getGlobalSettingsUniform());
            case "Projection" -> RenderSystem.getProjectionMatrixBuffer();
            case "Fog" -> RenderSystem.getShaderFog();
            case "Lighting" -> RenderSystem.getShaderLights();
            case "DynamicTransforms" -> dynamicTransform();
            default -> null;
        };
    }

    private @Nullable GpuBufferSlice slice(@Nullable GpuBuffer buffer) {
        return buffer == null ? null : buffer.slice();
    }

    private static Method modelViewMethod() {
        for (String name : new String[]{"getModelViewMatrixCopy", "getModelViewMatrix"}) {
            try {
                return RenderSystem.class.getMethod(name);
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new IllegalStateException("Minecraft model-view matrix is unavailable");
    }

    private static Matrix4f modelViewMatrix() {
        try {
            return new Matrix4f((Matrix4fc) MODEL_VIEW.invoke(null));
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unable to read Minecraft model-view matrix", exception);
        }
    }

    private static Method writeTransformMethod() {
        try {
            Class<?> dynamicUniforms = RenderSystem.class.getMethod("getDynamicUniforms").getReturnType();
            return java.util.Arrays.stream(dynamicUniforms.getMethods())
                    .filter(method -> method.getName().equals("writeTransform"))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Minecraft dynamic transform uniform is unavailable"));
        } catch (NoSuchMethodException exception) {
            throw new IllegalStateException("Minecraft dynamic uniforms are unavailable", exception);
        }
    }

    private static GpuBufferSlice dynamicTransform() {
        Matrix4f modelView = modelViewMatrix();
        Object[] arguments = WRITE_TRANSFORM.getParameterCount() == 1
                ? new Object[]{modelView}
                : new Object[]{modelView, new Vector4f(1.0F), new Vector3f(), new Matrix4f()};
        try {
            return (GpuBufferSlice) WRITE_TRANSFORM.invoke(RenderSystem.getDynamicUniforms(), arguments);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unable to write Minecraft dynamic transform", exception);
        }
    }
}

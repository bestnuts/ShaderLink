package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public final class MinecraftUniformBufferResolver21 implements UniformBufferResolver {

    @Override
    public @Nullable GpuBufferSlice resolve(String name) {
        return switch (name) {
            case "Globals" -> slice(RenderSystem.getGlobalSettingsUniform());
            case "Projection" -> RenderSystem.getProjectionMatrixBuffer();
            case "Fog" -> RenderSystem.getShaderFog();
            case "Lighting" -> RenderSystem.getShaderLights();
            case "DynamicTransforms" -> RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
            default -> null;
        };
    }

    private @Nullable GpuBufferSlice slice(@Nullable GpuBuffer buffer) {
        return buffer == null ? null : buffer.slice();
    }
}

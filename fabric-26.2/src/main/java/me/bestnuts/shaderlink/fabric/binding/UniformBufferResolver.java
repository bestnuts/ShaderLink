package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface UniformBufferResolver {

    @Nullable GpuBufferSlice resolve(String name);
}

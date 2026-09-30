package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface UniformBufferResolver {

    @Nullable GpuBufferSlice resolve(String name);
}

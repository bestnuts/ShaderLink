package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBuffer;

import java.nio.ByteBuffer;
import java.util.Objects;

record UniformBufferUpload(
        GpuBuffer buffer,
        ByteBuffer data
) {

    UniformBufferUpload {
        Objects.requireNonNull(buffer, "buffer");
        data = Objects.requireNonNull(data, "data").asReadOnlyBuffer();
    }
}

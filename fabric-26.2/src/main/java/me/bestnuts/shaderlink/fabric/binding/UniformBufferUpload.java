package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.buffers.GpuBuffer;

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
